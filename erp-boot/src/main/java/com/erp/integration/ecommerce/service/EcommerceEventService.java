package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.integration.ecommerce.client.EcommerceIntegrationException;
import com.erp.integration.ecommerce.client.EcommerceOrderClient;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceEventVO;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderEvent;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalEvent;
import com.erp.integration.ecommerce.mapper.SalesExternalEventMapper;
import com.erp.vo.SaleReturnPullResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 电商 MQ 事件处理：按 event_id 幂等登记，回调电商取全量报文后复用既有落单链路。
 * 同步结果 MANUAL/WAITING_MAPPING/RETRY 由既有重试与人工流程接管，事件本身不再重投。
 */
@Slf4j
@Service
public class EcommerceEventService {

    private final EcommerceIntegrationProperties properties;
    private final SalesExternalEventMapper eventMapper;
    private final EcommerceOrderClient orderClient;
    private final EcommerceIntegrationService integrationService;
    private final SaleReturnIntegrationService saleReturnIntegrationService;
    private final ObjectMapper objectMapper;

    public EcommerceEventService(EcommerceIntegrationProperties properties,
                                 SalesExternalEventMapper eventMapper,
                                 EcommerceOrderClient orderClient,
                                 EcommerceIntegrationService integrationService,
                                 SaleReturnIntegrationService saleReturnIntegrationService,
                                 ObjectMapper objectMapper) {
        this.properties = properties;
        this.eventMapper = eventMapper;
        this.orderClient = orderClient;
        this.integrationService = integrationService;
        this.saleReturnIntegrationService = saleReturnIntegrationService;
        this.objectMapper = objectMapper;
    }

    /** 消费者入口。技术异常向外抛，由容器重试，耗尽后进入死信队列。 */
    public void handleMessage(String payload) {
        EcommerceOrderEvent event = parse(payload);
        SalesExternalEvent record = register(event, payload);
        if (record == null) {
            return;
        }
        if ("ORDER_REFUNDED".equalsIgnoreCase(event.getEventType())) {
            handleRefund(event, record);
            return;
        }
        EcommerceOrder order = orderClient.fetchOrder(event.getOrderNo());
        EcommerceSyncResult result = integrationService.processOrder(order);
        finish(record.getId(), result);
    }

    /** 死信队列入口：只登记失败并告警，不再抛异常，避免死信循环。 */
    public void markDeadLetter(String payload) {
        try {
            EcommerceOrderEvent event = parse(payload);
            SalesExternalEvent existing = findByEventId(event.getEventId());
            if (existing != null) {
                eventMapper.updateProcessResult(existing.getId(), "FAILED",
                        "消息重试耗尽进入死信队列", LocalDateTime.now());
            }
            log.error("电商订单事件进入死信队列：eventId={}，orderNo={}", event.getEventId(), event.getOrderNo());
        } catch (Exception e) {
            log.error("无法解析的电商死信消息：{}", e.getClass().getSimpleName());
        }
    }

    public PageResult<EcommerceEventVO> page(String processStatus, String sourceOrderNo,
                                             int pageNum, int pageSize) {
        int num = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = eventMapper.countPage(processStatus, sourceOrderNo);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<EcommerceEventVO> records = eventMapper.selectPage(processStatus, sourceOrderNo,
                (num - 1) * size, size);
        return PageResult.of(total, records);
    }

    public SalesExternalEvent detail(Long id) {
        SalesExternalEvent record = eventMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "事件记录不存在");
        }
        return record;
    }

    /** 人工重试：重新拉取该订单最新报文并走既有同步链路。 */
    public EcommerceSyncResult retry(Long id) {
        SalesExternalEvent record = detail(id);
        EcommerceOrder order;
        try {
            order = orderClient.fetchOrder(record.getSourceOrderNo());
        } catch (EcommerceIntegrationException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, e.getMessage());
        }
        EcommerceSyncResult result = integrationService.processOrder(order);
        finish(record.getId(), result);
        return result;
    }

    private SalesExternalEvent register(EcommerceOrderEvent event, String payload) {
        SalesExternalEvent record = new SalesExternalEvent();
        record.setSourceSystem(event.getSourceSystem() == null
                ? properties.getSourceSystem() : event.getSourceSystem());
        record.setEventId(event.getEventId());
        record.setEventType(event.getEventType());
        record.setSourceOrderNo(event.getOrderNo());
        record.setOrderStatus(event.getOrderStatus());
        record.setProcessStatus("RECEIVED");
        record.setRetryCount(0);
        record.setRawPayload(payload);
        record.setOccurredAt(event.getOccurredAt());
        LocalDateTime now = LocalDateTime.now();
        record.setCreateTime(now);
        record.setUpdateTime(now);
        try {
            eventMapper.insert(record);
            return record;
        } catch (DuplicateKeyException e) {
            SalesExternalEvent existing = findByEventId(event.getEventId());
            // 容器重试与消费者崩溃后的 broker 重投都会遇到已登记的 RECEIVED 记录，
            // 此时必须继续处理；若直接当成重复消息 ack，会把技术异常吞掉并永远停在 RECEIVED。
            if (existing != null && "RECEIVED".equals(existing.getProcessStatus())) {
                return existing;
            }
            log.info("重复电商事件已忽略：eventId={}，orderNo={}", event.getEventId(), event.getOrderNo());
            return null;
        }
    }

    /**
     * 退款事件仅作为拉取售后数据的信号：按订单拉取退款售后单并生成退货草稿。
     * 业务失败登记 MANUAL；网关/服务端异常继续抛出，交给容器重试。
     */
    private void handleRefund(EcommerceOrderEvent event, SalesExternalEvent record) {
        SaleReturnPullResultVO result;
        try {
            result = saleReturnIntegrationService.pull(event.getOrderNo());
        } catch (BusinessException e) {
            if (e.getStatus() == HttpStatus.BAD_GATEWAY
                    || e.getStatus() == HttpStatus.INTERNAL_SERVER_ERROR) {
                throw e;
            }
            eventMapper.updateProcessResult(record.getId(), "MANUAL",
                    ExternalOrderSyncService.truncateError(e.getMessage()), LocalDateTime.now());
            return;
        }
        String processStatus = result.getFailed() > 0 ? "MANUAL" : "PROCESSED";
        String error = result.getFailed() > 0
                ? ExternalOrderSyncService.truncateError(String.join("; ", result.getMessages()))
                : null;
        eventMapper.updateProcessResult(record.getId(), processStatus, error, LocalDateTime.now());
    }

    private void finish(Long id, EcommerceSyncResult result) {        String processStatus = switch (result.getSyncStatus()) {
            case EcommerceSyncStatus.SUCCESS -> "PROCESSED";
            case EcommerceSyncStatus.IGNORED -> "IGNORED";
            default -> "MANUAL";
        };
        String error = "PROCESSED".equals(processStatus) || "IGNORED".equals(processStatus)
                ? null : ExternalOrderSyncService.truncateError(result.getMessage());
        eventMapper.updateProcessResult(id, processStatus, error, LocalDateTime.now());
    }

    private SalesExternalEvent findByEventId(String eventId) {
        return eventMapper.selectByEventId(properties.getSourceSystem(), eventId);
    }

    private EcommerceOrderEvent parse(String payload) {
        EcommerceOrderEvent event;
        try {
            event = objectMapper.readValue(payload, EcommerceOrderEvent.class);
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "电商事件报文解析失败");
        }
        if (event == null || event.getEventId() == null || event.getEventId().isBlank()
                || event.getOrderNo() == null || event.getOrderNo().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "电商事件缺少eventId或orderNo");
        }
        return event;
    }
}

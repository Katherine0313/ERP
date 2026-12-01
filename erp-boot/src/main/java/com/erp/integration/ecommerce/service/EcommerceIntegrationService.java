package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.integration.ecommerce.client.EcommerceIntegrationException;
import com.erp.integration.ecommerce.client.EcommerceOrderClient;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderChangesPage;
import com.erp.integration.ecommerce.dto.EcommercePullResult;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.entity.SalesSyncCursor;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class EcommerceIntegrationService {

    private final EcommerceIntegrationProperties properties;
    private final EcommerceOrderClient orderClient;
    private final ExternalOrderSyncService syncService;
    private final ExternalOrderFailureService failureService;
    private final EcommerceOrderPayloadCodec payloadCodec;
    private final EcommerceCursorService cursorService;
    private final SalesExternalOrderMapper externalOrderMapper;
    private final AtomicBoolean pulling = new AtomicBoolean(false);

    public EcommerceIntegrationService(EcommerceIntegrationProperties properties,
                                       EcommerceOrderClient orderClient,
                                       ExternalOrderSyncService syncService,
                                       ExternalOrderFailureService failureService,
                                       EcommerceOrderPayloadCodec payloadCodec,
                                       EcommerceCursorService cursorService,
                                       SalesExternalOrderMapper externalOrderMapper) {
        this.properties = properties;
        this.orderClient = orderClient;
        this.syncService = syncService;
        this.failureService = failureService;
        this.payloadCodec = payloadCodec;
        this.cursorService = cursorService;
        this.externalOrderMapper = externalOrderMapper;
    }

    public EcommercePullResult pull() {
        if (!pulling.compareAndSet(false, true)) {
            return EcommercePullResult.skipped();
        }
        try {
            return pullLocked();
        } catch (EcommerceIntegrationException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, e.getMessage());
        } finally {
            pulling.set(false);
        }
    }

    public EcommerceSyncResult syncByOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "外部订单号不能为空");
        }
        EcommerceOrder order;
        try {
            order = orderClient.fetchOrder(orderNo.trim());
        } catch (EcommerceIntegrationException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, e.getMessage());
        }
        return processOrder(order);
    }

    public EcommerceSyncResult retry(Long recordId) {
        SalesExternalOrder record = externalOrderMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "同步记录不存在");
        }
        EcommerceOrder order;
        if (record.getRawPayload() != null && !record.getRawPayload().isBlank()) {
            order = payloadCodec.deserialize(record.getRawPayload());
        } else {
            try {
                order = orderClient.fetchOrder(record.getSourceOrderNo());
            } catch (EcommerceIntegrationException e) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, e.getMessage());
            }
        }
        return processOrder(order);
    }

    public void ignore(Long recordId) {
        SalesExternalOrder record = externalOrderMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "同步记录不存在");
        }
        if (EcommerceSyncStatus.SUCCESS.equals(record.getSyncStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "已成功同步的记录不能忽略");
        }
        String status = record.getSyncStatus();
        if (!EcommerceSyncStatus.WAITING_MAPPING.equals(status)
                && !EcommerceSyncStatus.RETRY.equals(status)
                && !EcommerceSyncStatus.MANUAL.equals(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "当前状态不允许忽略");
        }
        externalOrderMapper.updateLastAction(recordId, EcommerceSyncStatus.IGNORED,
                EcommerceSyncAction.IGNORED, "人工忽略", LocalDateTime.now());
    }

    public void scheduledSync() {
        if (!properties.isEnabled() || !pulling.compareAndSet(false, true)) {
            return;
        }
        try {
            try {
                pullLocked();
            } catch (Exception e) {
                log.warn("定时拉取电商订单失败：{}", e.getClass().getSimpleName());
            }
            retryFailedOrders();
        } finally {
            pulling.set(false);
        }
    }

    private EcommercePullResult pullLocked() {
        EcommercePullResult result = new EcommercePullResult();
        SalesSyncCursor cursor = cursorService.getOrCreate();
        LocalDateTime updatedAfter = cursor.getCursorUpdatedAt();
        long afterId = cursor.getCursorId() == null ? 0L : cursor.getCursorId();
        int pageSize = Math.max(1, Math.min(properties.getPageSize(), 100));

        while (true) {
            EcommerceOrderChangesPage page = orderClient.fetchChanges(updatedAfter, afterId, pageSize);
            List<EcommerceOrder> orders = page.getList() == null ? List.of() : page.getList();
            if (orders.isEmpty()) {
                if (Boolean.TRUE.equals(page.getHasMore())) {
                    log.warn("电商增量接口返回空批且hasMore=true，本轮停止以避免死循环");
                }
                break;
            }
            LocalDateTime nextUpdatedAt = page.getNextUpdatedAt();
            Long nextId = page.getNextId();
            if (!isProgress(nextUpdatedAt, nextId, updatedAfter, afterId)) {
                throw new EcommerceIntegrationException("电商增量接口游标未推进");
            }

            for (EcommerceOrder order : orders) {
                EcommerceSyncResult syncResult = processOrder(order);
                result.setProcessedCount(result.getProcessedCount() + 1);
                accumulate(result, syncResult);
            }
            cursorService.advance(nextUpdatedAt, nextId);
            updatedAfter = nextUpdatedAt;
            afterId = nextId;
            if (!Boolean.TRUE.equals(page.getHasMore())) {
                break;
            }
        }
        result.setMessage("本轮增量拉取完成");
        return result;
    }

    /** 供 API 拉取与 MQ 事件共用的统一处理入口。 */
    public EcommerceSyncResult processOrder(EcommerceOrder order) {
        validateOrderIdentity(order);
        String rawPayload = payloadCodec.serialize(order);
        String payloadHash = payloadCodec.hash(rawPayload);
        String bizHash = payloadCodec.businessHash(order);
        try {
            return syncService.sync(order, rawPayload, payloadHash, bizHash);
        } catch (ExternalOrderBusinessException e) {
            return failureService.recordFailure(order, rawPayload, payloadHash, bizHash,
                    e.getSyncStatus(), ExternalOrderSyncService.truncateError(e.getMessage()));
        } catch (Exception e) {
            return failureService.recordFailure(order, rawPayload, payloadHash, bizHash,
                    EcommerceSyncStatus.RETRY, ExternalOrderFailureService.technicalError(e));
        }
    }

    private void retryFailedOrders() {
        int limit = Math.max(1, Math.min(properties.getPageSize(), 100));
        List<SalesExternalOrder> retries = externalOrderMapper.selectDueRetries(
                properties.getSourceSystem(), LocalDateTime.now(), limit);
        for (SalesExternalOrder record : retries) {
            try {
                EcommerceOrder order;
                try {
                    order = payloadCodec.deserialize(record.getRawPayload());
                } catch (EcommerceIntegrationException e) {
                    order = retryMetadata(record);
                    failureService.recordFailure(order, record.getRawPayload(), record.getPayloadHash(),
                            record.getBizHash(), EcommerceSyncStatus.MANUAL, "重试报文解析失败");
                    continue;
                }
                processOrder(order);
            } catch (Exception e) {
                log.warn("重试电商订单失败，sourceOrderNo={}，类型={}",
                        record.getSourceOrderNo(), e.getClass().getSimpleName());
            }
        }
    }

    private EcommerceOrder retryMetadata(SalesExternalOrder record) {
        EcommerceOrder order = new EcommerceOrder();
        order.setId(record.getSourceOrderId() == null ? null : Long.valueOf(record.getSourceOrderId()));
        order.setOrderNo(record.getSourceOrderNo());
        order.setOrderStatus(record.getSourceStatus());
        order.setUpdatedAt(record.getSourceUpdatedAt());
        return order;
    }

    private void validateOrderIdentity(EcommerceOrder order) {
        if (order == null || order.getOrderNo() == null || order.getOrderNo().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "外部订单号不能为空");
        }
        if (order.getOrderNo().trim().length() > 64) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "外部订单号不能超过64个字符");
        }
    }

    private boolean isProgress(LocalDateTime nextUpdatedAt, Long nextId,
                               LocalDateTime updatedAfter, long afterId) {
        if (nextUpdatedAt == null || nextId == null) {
            return false;
        }
        int timeCompare = nextUpdatedAt.compareTo(updatedAfter);
        return timeCompare > 0 || (timeCompare == 0 && nextId > afterId);
    }

    private void accumulate(EcommercePullResult pullResult, EcommerceSyncResult syncResult) {
        switch (syncResult.getSyncStatus()) {
            case EcommerceSyncStatus.SUCCESS -> pullResult.setSuccessCount(pullResult.getSuccessCount() + 1);
            case EcommerceSyncStatus.IGNORED -> pullResult.setIgnoredCount(pullResult.getIgnoredCount() + 1);
            default -> pullResult.setFailureCount(pullResult.getFailureCount() + 1);
        }
    }
}

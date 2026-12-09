package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.SaleReturnItemDTO;
import com.erp.entity.SaleReturn;
import com.erp.integration.ecommerce.client.EcommerceAfterSaleClient;
import com.erp.integration.ecommerce.client.EcommerceIntegrationException;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceAfterSale;
import com.erp.integration.ecommerce.dto.EcommerceAfterSaleItem;
import com.erp.integration.ecommerce.dto.EcommerceAfterSalePage;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import com.erp.mapper.SaleOrderItemMapper;
import com.erp.mapper.SaleReturnMapper;
import com.erp.service.SaleReturnService;
import com.erp.vo.SaleOrderItemVO;
import com.erp.vo.SaleReturnPullResultVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 按电商订单拉取售后单，生成 ERP 退货草稿。 */
@Slf4j
@Service
public class SaleReturnIntegrationService {

    private static final String SOURCE_TYPE = "ECOMMERCE";

    @Resource
    private EcommerceAfterSaleClient afterSaleClient;
    @Resource
    private EcommerceIntegrationProperties properties;
    @Resource
    private SalesExternalOrderMapper externalOrderMapper;
    @Resource
    private SaleOrderItemMapper saleOrderItemMapper;
    @Resource
    private SaleReturnMapper saleReturnMapper;
    @Resource
    private SaleReturnService saleReturnService;

    /**
     * 拉取指定电商订单的全部退款售后单，幂等生成退货草稿。
     * 单条售后失败不中断其他售后单，结果通过返回值返回。
     */
    public SaleReturnPullResultVO pull(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "电商订单号不能为空");
        }
        String sourceSystem = properties.getSourceSystem();
        Long erpOrderId = resolveErpOrderId(sourceSystem, orderNo.trim());

        SaleReturnPullResultVO result = new SaleReturnPullResultVO();
        result.setOrderNo(orderNo.trim());

        EcommerceAfterSalePage page;
        try {
            page = afterSaleClient.fetchByOrderNo(orderNo.trim());
        } catch (EcommerceIntegrationException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, e.getMessage());
        }
        if (page == null || page.getRecords() == null || page.getRecords().isEmpty()) {
            return result;
        }

        Map<Long, Long> externalItemToErpItem = loadItemMapping(erpOrderId);
        for (EcommerceAfterSale afterSale : page.getRecords()) {
            if (afterSale == null || afterSale.getAfterSaleNo() == null
                    || afterSale.getAfterSaleNo().isBlank()) {
                result.setFailed(result.getFailed() + 1);
                result.getMessages().add("售后单缺少售后单号，已跳过");
                continue;
            }
            String afterSaleNo = afterSale.getAfterSaleNo().trim();
            SaleReturn existing = saleReturnMapper.selectBySourceRefundNo(SOURCE_TYPE, afterSaleNo);
            if (existing != null) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            try {
                EcommerceAfterSale detail = afterSale;
                if (detail.getItems() == null || detail.getItems().isEmpty()) {
                    detail = afterSaleClient.fetchDetail(afterSaleNo);
                }
                createDraft(erpOrderId, detail, externalItemToErpItem);
                result.setCreated(result.getCreated() + 1);
            } catch (DuplicateKeyException e) {
                result.setSkipped(result.getSkipped() + 1);
            } catch (EcommerceIntegrationException e) {
                result.setFailed(result.getFailed() + 1);
                result.getMessages().add(afterSaleNo + "：" + e.getMessage());
            } catch (BusinessException e) {
                result.setFailed(result.getFailed() + 1);
                result.getMessages().add(afterSaleNo + "：" + e.getMessage());
            } catch (Exception e) {
                log.error("电商售后转退货草稿失败：afterSaleNo={}", afterSaleNo, e);
                result.setFailed(result.getFailed() + 1);
                result.getMessages().add(afterSaleNo + "：系统异常，请查看日志");
            }
        }
        return result;
    }

    private Long resolveErpOrderId(String sourceSystem, String orderNo) {
        List<SalesExternalOrder> rows = externalOrderMapper
                .selectBySourceOrderNos(sourceSystem, List.of(orderNo));
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该电商订单尚未生成 ERP 销售订单");
        }
        Long erpOrderId = rows.get(0).getErpOrderId();
        if (erpOrderId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该电商订单尚未生成 ERP 销售订单");
        }
        return erpOrderId;
    }

    private Map<Long, Long> loadItemMapping(Long erpOrderId) {
        Map<Long, Long> mapping = new HashMap<>();
        for (SaleOrderItemVO item : saleOrderItemMapper.selectByOrderId(erpOrderId)) {
            if (item.getExternalItemId() != null) {
                mapping.put(item.getExternalItemId(), item.getId());
            }
        }
        return mapping;
    }

    private void createDraft(Long erpOrderId, EcommerceAfterSale afterSale,
                             Map<Long, Long> externalItemToErpItem) {
        if (afterSale.getItems() == null || afterSale.getItems().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "售后单没有明细");
        }
        List<SaleReturnItemDTO> items = new ArrayList<>(afterSale.getItems().size());
        for (EcommerceAfterSaleItem item : afterSale.getItems()) {
            if (item == null || item.getOrderItemId() == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "售后明细缺少订单明细ID");
            }
            Long sourceItemId = externalItemToErpItem.get(item.getOrderItemId());
            if (sourceItemId == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        "电商订单明细未映射到 ERP：" + item.getOrderItemId());
            }
            if (item.getQuantity() == null || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "售后明细退货数量必须大于0");
            }
            if (item.getQuantity().stripTrailingZeros().scale() > 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "售后明细退货数量必须为整数");
            }
            SaleReturnItemDTO dto = new SaleReturnItemDTO();
            dto.setSourceItemId(sourceItemId);
            dto.setQty(item.getQuantity().longValueExact());
            dto.setRefundAmount(item.getRefundAmount() == null
                    ? BigDecimal.ZERO : item.getRefundAmount());
            items.add(dto);
        }
        // 电商售后主表 refund_amount 存在未回填（为 0）的历史数据，此时用明细退款合计作为售后单退款金额
        BigDecimal refundAmount = afterSale.getRefundAmount();
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            BigDecimal itemSum = BigDecimal.ZERO;
            for (SaleReturnItemDTO dto : items) {
                itemSum = itemSum.add(dto.getRefundAmount() == null
                        ? BigDecimal.ZERO : dto.getRefundAmount());
            }
            if (itemSum.compareTo(BigDecimal.ZERO) > 0) {
                refundAmount = itemSum;
            }
        }
        if (refundAmount == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "售后单缺少退款金额");
        }
        LocalDate bizDate = afterSale.getRefundedAt() == null
                ? LocalDate.now() : afterSale.getRefundedAt().toLocalDate();
        saleReturnService.createEcommerceDraft(erpOrderId, afterSale.getAfterSaleNo(),
                afterSale.getRefundNo(), refundAmount, bizDate, items);
    }
}

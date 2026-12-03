package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.SaleOrderFeeDTO;
import com.erp.dto.SaleOrderItemDTO;
import com.erp.dto.SaleOrderSaveDTO;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.SaleOrder;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderItem;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalEntityMap;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.mapper.CustomerChannelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.integration.ecommerce.mapper.SalesExternalEntityMapMapper;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.service.CustomerService;
import com.erp.service.SaleOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class ExternalOrderSyncService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");
    /** 当前单租户运行，恒为0 */
    private static final Long TENANT_ID = 0L;
    /** 电商渠道固定值，不细分平台 */
    private static final String CHANNEL_ECOMMERCE = "ECOMMERCE";

    private static final String ERP_STATUS_DRAFT = "0";
    private static final String ERP_STATUS_AUDITED = "1";
    private static final String ERP_STATUS_VOID = "2";
    private static final String ERP_EXECUTE_NONE = "0";

    private final EcommerceIntegrationProperties properties;
    private final SalesExternalOrderMapper externalOrderMapper;
    private final SalesExternalEntityMapMapper entityMapMapper;
    private final ProductSkuMapper productSkuMapper;
    private final ProductMapper productMapper;
    private final SaleOrderService saleOrderService;
    private final SaleOrderMapper saleOrderMapper;
    private final CustomerChannelMapper customerChannelMapper;
    private final CustomerService customerService;

    public ExternalOrderSyncService(EcommerceIntegrationProperties properties,
                                    SalesExternalOrderMapper externalOrderMapper,
                                    SalesExternalEntityMapMapper entityMapMapper,
                                    ProductSkuMapper productSkuMapper,
                                    ProductMapper productMapper,
                                    SaleOrderService saleOrderService,
                                    SaleOrderMapper saleOrderMapper,
                                    CustomerChannelMapper customerChannelMapper,
                                    CustomerService customerService) {
        this.properties = properties;
        this.externalOrderMapper = externalOrderMapper;
        this.entityMapMapper = entityMapMapper;
        this.productSkuMapper = productSkuMapper;
        this.productMapper = productMapper;
        this.saleOrderService = saleOrderService;
        this.saleOrderMapper = saleOrderMapper;
        this.customerChannelMapper = customerChannelMapper;
        this.customerService = customerService;
    }

    @Transactional
    public EcommerceSyncResult sync(EcommerceOrder order, String rawPayload, String payloadHash, String bizHash) {
        String orderNo = requireOrderNo(order);
        LocalDateTime now = LocalDateTime.now();
        SalesExternalOrder snapshot = snapshot(order, rawPayload, payloadHash, bizHash, now);

        SalesExternalOrder current = externalOrderMapper.selectBySourceOrderNoForUpdate(
                properties.getSourceSystem(), orderNo);
        String previousBizHash = null;
        if (current == null) {
            externalOrderMapper.upsertSnapshot(snapshot);
            current = externalOrderMapper.selectBySourceOrderNoForUpdate(properties.getSourceSystem(), orderNo);
        } else {
            previousBizHash = current.getBizHash();
            snapshot.setId(current.getId());
            externalOrderMapper.updateSnapshot(snapshot);
        }
        if (current == null) {
            throw new IllegalStateException("外部订单登记失败");
        }

        if (EcommerceSyncStatus.SUCCESS.equals(current.getSyncStatus())) {
            if (previousBizHash == null) {
                externalOrderMapper.updateLastAction(current.getId(), EcommerceSyncStatus.SUCCESS,
                        EcommerceSyncAction.INITIALIZED, null, now);
                return EcommerceSyncResult.of(orderNo, EcommerceSyncStatus.SUCCESS,
                        current.getErpOrderId(), "已成功同步，业务哈希已初始化");
            }
            if (bizHash == null || bizHash.equals(previousBizHash)) {
                return EcommerceSyncResult.of(orderNo, EcommerceSyncStatus.SUCCESS,
                        current.getErpOrderId(), "已成功同步，业务无变化");
            }
            return handleSuccessChange(order, current, now);
        }
        if (current.getErpOrderId() != null) {
            return finishWithoutCreate(current, EcommerceSyncStatus.MANUAL,
                    "外部订单已绑定ERP订单，状态或登记异常需人工核查");
        }

        Integer sourceStatus = order.getOrderStatus();
        boolean paid = order.getPayAt() != null;
        if (sourceStatus != null && sourceStatus == 1) {
            return finishWithoutCreate(current, EcommerceSyncStatus.IGNORED, null);
        }
        if (sourceStatus != null && sourceStatus == 6 && !paid) {
            return finishWithoutCreate(current, EcommerceSyncStatus.IGNORED, null);
        }
        if (sourceStatus != null && sourceStatus == 7 && !paid) {
            return finishWithoutCreate(current, EcommerceSyncStatus.MANUAL,
                    "电商订单已退款且缺少支付时间，转人工处理");
        }
        if (sourceStatus == null || (sourceStatus != 3 && sourceStatus != 4 && sourceStatus != 5
                && sourceStatus != 6 && sourceStatus != 7)) {
            return finishWithoutCreate(current, EcommerceSyncStatus.MANUAL,
                    "不支持的电商订单状态：" + sourceStatus);
        }

        validateSupported(order);
        SaleOrderSaveDTO dto = buildSaleOrder(order);
        Long erpOrderId;
        try {
            erpOrderId = saleOrderService.create(dto);
        } catch (BusinessException e) {
            throw ExternalOrderBusinessException.manual(e.getMessage());
        }
        if (erpOrderId == null) {
            throw new IllegalStateException("ERP销售订单创建后未返回ID");
        }

        SaleOrder erpOrder = saleOrderMapper.selectById(erpOrderId);
        if (erpOrder == null) {
            throw new IllegalStateException("ERP销售订单创建后查询失败");
        }
        verifyAmounts(order, erpOrder);

        if (properties.isAutoAudit()) {
            try {
                saleOrderService.audit(erpOrderId);
            } catch (BusinessException e) {
                throw ExternalOrderBusinessException.manual(e.getMessage());
            }
        }
        if (externalOrderMapper.markSuccess(current.getId(), erpOrderId, LocalDateTime.now()) == 0) {
            throw new IllegalStateException("外部订单成功状态回写失败");
        }
        return EcommerceSyncResult.of(orderNo, EcommerceSyncStatus.SUCCESS, erpOrderId, null);
    }

    private EcommerceSyncResult handleSuccessChange(EcommerceOrder order, SalesExternalOrder current,
                                                   LocalDateTime now) {
        Integer sourceStatus = order.getOrderStatus();
        if (sourceStatus == null) {
            return markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "电商订单状态为空", now);
        }
        boolean paid = order.getPayAt() != null;
        return switch (sourceStatus) {
            case 6 -> paid
                    ? keepPaidOrder(current, now, "电商订单已取消（已支付），保留ERP订单用于退货冲减")
                    : handleCancel(current, now);
            case 7 -> paid
                    ? keepPaidOrder(current, now, "电商订单已退款（已支付），保留ERP订单用于退货冲减")
                    : markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                            "电商订单已退款且缺少支付时间，转人工处理", now);
            case 3, 4, 5 -> handleContentChange(order, current, now);
            default -> markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "不支持的电商订单状态：" + sourceStatus, now);
        };
    }

    private EcommerceSyncResult handleCancel(SalesExternalOrder current, LocalDateTime now) {
        SaleOrder erpOrder = findErpOrder(current);
        if (erpOrder == null) {
            return markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "ERP订单不存在，无法自动作废", now);
        }
        if (ERP_STATUS_VOID.equals(erpOrder.getStatus())) {
            return markAction(current, EcommerceSyncStatus.SUCCESS, EcommerceSyncAction.VOID_SKIPPED,
                    "ERP订单已作废", now);
        }
        boolean canVoid = ERP_STATUS_DRAFT.equals(erpOrder.getStatus())
                || (ERP_STATUS_AUDITED.equals(erpOrder.getStatus())
                && (erpOrder.getExecuteStatus() == null || ERP_EXECUTE_NONE.equals(erpOrder.getExecuteStatus())));
        if (!canVoid) {
            return markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "ERP订单已执行，不能自动作废", now);
        }
        try {
            saleOrderService.voidBill(erpOrder.getId());
        } catch (BusinessException e) {
            throw ExternalOrderBusinessException.manual("ERP订单自动作废失败：" + e.getMessage());
        }
        return markAction(current, EcommerceSyncStatus.SUCCESS, EcommerceSyncAction.VOIDED,
                "ERP订单已自动作废", now);
    }

    private EcommerceSyncResult handleContentChange(EcommerceOrder order, SalesExternalOrder current,
                                                    LocalDateTime now) {
        SaleOrder erpOrder = findErpOrder(current);
        if (erpOrder == null) {
            return markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "ERP订单不存在，无法自动更新", now);
        }
        if (!ERP_STATUS_DRAFT.equals(erpOrder.getStatus())) {
            return markAction(current, EcommerceSyncStatus.MANUAL, EcommerceSyncAction.MANUAL,
                    "ERP订单已审核或作废，内容变化需人工处理", now);
        }
        try {
            validateSupported(order);
            SaleOrderSaveDTO dto = buildSaleOrder(order);
            try {
                saleOrderService.update(erpOrder.getId(), dto);
            } catch (BusinessException e) {
                throw ExternalOrderBusinessException.manual("ERP订单更新失败：" + e.getMessage());
            }
            SaleOrder updated = saleOrderMapper.selectById(erpOrder.getId());
            if (updated == null) {
                throw new IllegalStateException("ERP订单更新后查询失败");
            }
            verifyAmounts(order, updated);
            if (properties.isAutoAudit()) {
                try {
                    saleOrderService.audit(erpOrder.getId());
                } catch (BusinessException e) {
                    throw ExternalOrderBusinessException.manual(e.getMessage());
                }
            }
        } catch (ExternalOrderBusinessException e) {
            throw ExternalOrderBusinessException.manual("订单内容变更处理失败：" + e.getMessage());
        }
        return markAction(current, EcommerceSyncStatus.SUCCESS, EcommerceSyncAction.UPDATED,
                "ERP订单已按最新内容更新", now);
    }

    private SaleOrder findErpOrder(SalesExternalOrder current) {
        if (current.getErpOrderId() == null) {
            return null;
        }
        return saleOrderMapper.selectById(current.getErpOrderId());
    }

    private EcommerceSyncResult markAction(SalesExternalOrder current, String status, String action,
                                           String message, LocalDateTime now) {
        externalOrderMapper.updateLastAction(current.getId(), status, action,
                truncateError(message), now);
        return EcommerceSyncResult.of(current.getSourceOrderNo(), status, current.getErpOrderId(), message);
    }

    /**
     * 已支付订单在电商侧取消/退款后，ERP 订单不再自动作废，保留为已审核用于退货冲减。
     */
    private EcommerceSyncResult keepPaidOrder(SalesExternalOrder current, LocalDateTime now, String message) {
        return markAction(current, EcommerceSyncStatus.SUCCESS, null, message, now);
    }

    private SaleOrderSaveDTO buildSaleOrder(EcommerceOrder order) {
        if (properties.getSalerId() == null) {
            throw ExternalOrderBusinessException.manual("未配置电商订单同步销售员");
        }
        BigDecimal taxRate = properties.getDefaultTaxRate();
        if (taxRate == null || taxRate.compareTo(BigDecimal.ZERO) < 0 || taxRate.compareTo(HUNDRED) > 0) {
            throw ExternalOrderBusinessException.manual("电商订单默认税率必须在0到100之间");
        }

        SaleOrderSaveDTO dto = new SaleOrderSaveDTO();
        dto.setCustomerId(resolveCustomerId(order));
        dto.setSalerId(properties.getSalerId());
        dto.setBizDate(order.getPayAt().toLocalDate());
        dto.setPayType("1");
        dto.setReceivedAmount(order.getPayAmount());
        dto.setDepositAmount(BigDecimal.ZERO);
        dto.setDiscountAmount(order.getDiscountAmount());
        dto.setChannel(CHANNEL_ECOMMERCE);
        dto.setChannelOrderNo(order.getOrderNo());
        dto.setRemark(buildRemark(order));

        List<SaleOrderItemDTO> items = new ArrayList<>(order.getItems().size());
        for (EcommerceOrderItem sourceItem : order.getItems()) {
            items.add(buildItem(sourceItem, taxRate));
        }
        dto.setItems(items);
        dto.setFees(buildFees(order));
        return dto;
    }

    /** 电商保险费按明细聚合为 ERP 费用行；优惠仍走 discountAmount，不重复建费用。 */
    static List<SaleOrderFeeDTO> buildFees(EcommerceOrder order) {
        BigDecimal insuranceTotal = BigDecimal.ZERO;
        if (order.getItems() != null) {
            for (EcommerceOrderItem item : order.getItems()) {
                if (item.getInsuranceFee() != null) {
                    insuranceTotal = insuranceTotal.add(item.getInsuranceFee().multiply(item.getQuantity()));
                }
            }
        }
        List<SaleOrderFeeDTO> fees = new ArrayList<>(1);
        if (insuranceTotal.compareTo(BigDecimal.ZERO) > 0) {
            SaleOrderFeeDTO fee = new SaleOrderFeeDTO();
            fee.setFeeType("INSURANCE");
            fee.setAmount(insuranceTotal);
            fee.setSource("ECOMMERCE");
            fees.add(fee);
        }
        return fees;
    }

    private Long resolveCustomerId(EcommerceOrder order) {
        if (order.getUserId() != null) {
            String account = String.valueOf(order.getUserId());
            // 优先用客户渠道账号绑定，其次兼容旧的实体映射表
            Long bound = customerChannelMapper.selectCustomerIdByAccount(
                    TENANT_ID, CHANNEL_ECOMMERCE, account);
            if (bound != null) {
                return bound;
            }
            SalesExternalEntityMap mapping = entityMapMapper.selectEnabled(
                    properties.getSourceSystem(), "CUSTOMER", account);
            if (mapping != null) {
                return mapping.getErpId();
            }
            // 不认识就自动建档，避免所有未映射买家并成同一个客户
            return customerService.findOrCreateChannelCustomer(
                    CHANNEL_ECOMMERCE, account, order.getConsignee());
        }
        if (properties.getDefaultCustomerId() != null) {
            return properties.getDefaultCustomerId();
        }
        throw ExternalOrderBusinessException.waitingMapping("电商用户未映射且未配置默认客户");
    }

    private SaleOrderItemDTO buildItem(EcommerceOrderItem sourceItem, BigDecimal taxRate) {
        Product product;
        Long skuId = null;
        String skuCode = trimToNull(sourceItem.getSkuCode());
        if (skuCode != null) {
            SalesExternalEntityMap mapping = entityMapMapper.selectEnabled(
                    properties.getSourceSystem(), "SKU", skuCode);
            ProductSku sku;
            if (mapping != null) {
                sku = productSkuMapper.selectById(mapping.getErpId());
            } else {
                List<ProductSku> matches = productSkuMapper.selectBySkuCode(skuCode);
                if (matches == null || matches.size() != 1) {
                    throw ExternalOrderBusinessException.waitingMapping("SKU编码未唯一匹配：" + skuCode);
                }
                sku = matches.get(0);
            }
            if (sku == null) {
                throw ExternalOrderBusinessException.waitingMapping("SKU映射无效：" + skuCode);
            }
            skuId = sku.getId();
            product = productMapper.selectById(sku.getProductId());
        } else {
            if (sourceItem.getProductId() == null) {
                throw ExternalOrderBusinessException.waitingMapping("无SKU编码且外部商品ID为空");
            }
            SalesExternalEntityMap mapping = entityMapMapper.selectEnabled(properties.getSourceSystem(),
                    "PRODUCT", String.valueOf(sourceItem.getProductId()));
            if (mapping == null) {
                throw ExternalOrderBusinessException.waitingMapping("外部商品未映射");
            }
            product = productMapper.selectById(mapping.getErpId());
        }
        if (product == null || product.getUnitId() == null) {
            throw ExternalOrderBusinessException.waitingMapping("ERP商品或默认单位不存在");
        }

        SaleOrderItemDTO dto = new SaleOrderItemDTO();
        dto.setProductId(product.getId());
        dto.setSkuId(skuId);
        dto.setExternalItemId(sourceItem.getId());
        dto.setUnitId(product.getUnitId());
        dto.setQty(sourceItem.getQuantity());
        dto.setTaxRate(taxRate);
        dto.setPrice(EcommerceOrderAmounts.toUntaxedPrice(effectiveOriginalPrice(sourceItem), taxRate));
        return dto;
    }

    /**
     * 电商历史订单存在 original_price 为空、但 sales_price 有值的情况。
     * 原价缺失时回退用成交价建单，金额一致性仍由 verifyAmounts 兜底。
     */
    private BigDecimal effectiveOriginalPrice(EcommerceOrderItem item) {
        if (item.getOriginalPrice() != null && item.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0) {
            return item.getOriginalPrice();
        }
        return item.getSalesPrice();
    }

    private void validateSupported(EcommerceOrder order) {
        if (order.getPayAt() == null) {
            throw ExternalOrderBusinessException.manual("已支付状态订单缺少支付时间");
        }
        requirePositive(order.getPayAmount(), "支付金额");
        if (order.getDiscountAmount() == null || order.getDiscountAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw ExternalOrderBusinessException.manual("优惠金额不能为空或负数");
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw ExternalOrderBusinessException.manual("电商订单明细不能为空");
        }
        for (EcommerceOrderItem item : order.getItems()) {
            if (item == null) {
                throw ExternalOrderBusinessException.manual("电商订单存在空明细");
            }
            requirePositive(effectiveOriginalPrice(item), "商品原价(或成交价)");
            requirePositive(item.getQuantity(), "商品数量");
            BigDecimal insuranceFee = item.getInsuranceFee();
            if (insuranceFee != null && insuranceFee.compareTo(BigDecimal.ZERO) < 0) {
                throw ExternalOrderBusinessException.manual("商品保险费不能为负数");
            }
        }
    }

    private void verifyAmounts(EcommerceOrder sourceOrder, SaleOrder erpOrder) {
        // 第三阶段起应收 = 商品价税合计 + 保险费 − 优惠 = 电商实付，直接比对实付。
        if (erpOrder.getFinalAmount() == null
                || erpOrder.getFinalAmount().subtract(sourceOrder.getPayAmount()).abs()
                        .compareTo(AMOUNT_TOLERANCE) > 0) {
            throw ExternalOrderBusinessException.manual("电商实付与ERP应收金额不一致");
        }
        if (erpOrder.getDebtAmount() == null || erpOrder.getDebtAmount().compareTo(BigDecimal.ZERO) != 0) {
            throw ExternalOrderBusinessException.manual("ERP销售订单欠款不为0");
        }
    }

    private EcommerceSyncResult finishWithoutCreate(SalesExternalOrder current, String status, String message) {
        String action = EcommerceSyncStatus.MANUAL.equals(status)
                ? EcommerceSyncAction.MANUAL
                : (EcommerceSyncStatus.IGNORED.equals(status) ? EcommerceSyncAction.IGNORED : null);
        externalOrderMapper.updateLastAction(current.getId(), status, action,
                truncateError(message), LocalDateTime.now());
        return EcommerceSyncResult.of(current.getSourceOrderNo(), status, null, message);
    }

    private SalesExternalOrder snapshot(EcommerceOrder order, String rawPayload,
                                        String payloadHash, String bizHash, LocalDateTime now) {
        SalesExternalOrder externalOrder = new SalesExternalOrder();
        externalOrder.setSourceSystem(properties.getSourceSystem());
        externalOrder.setSourceOrderId(order.getId() == null ? null : String.valueOf(order.getId()));
        externalOrder.setSourceOrderNo(requireOrderNo(order));
        externalOrder.setSourceStatus(order.getOrderStatus());
        externalOrder.setSourceUpdatedAt(order.getUpdatedAt());
        externalOrder.setPayloadHash(payloadHash);
        externalOrder.setBizHash(bizHash);
        externalOrder.setRawPayload(rawPayload);
        externalOrder.setCreateTime(now);
        externalOrder.setUpdateTime(now);
        return externalOrder;
    }

    private String requireOrderNo(EcommerceOrder order) {
        if (order == null || trimToNull(order.getOrderNo()) == null) {
            throw new IllegalArgumentException("外部订单号不能为空");
        }
        return order.getOrderNo().trim();
    }

    private String buildRemark(EcommerceOrder order) {
        String remark = "电商订单：" + order.getOrderNo().trim();
        String sourceRemark = trimToNull(order.getRemark());
        if (sourceRemark != null) {
            remark += "；" + sourceRemark;
        }
        String afterSale = collectAfterSaleStatus(order.getItems());
        if (afterSale != null) {
            remark += "；含售后：" + afterSale;
        }
        return remark.length() <= 500 ? remark : remark.substring(0, 500);
    }

    private String collectAfterSaleStatus(List<EcommerceOrderItem> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        LinkedHashSet<String> statuses = new LinkedHashSet<>();
        for (EcommerceOrderItem item : items) {
            if (item == null) {
                continue;
            }
            String status = trimToNull(item.getAfterSaleStatus());
            if (status != null && !"none".equalsIgnoreCase(status)) {
                statuses.add(status);
            }
        }
        return statuses.isEmpty() ? null : String.join("/", statuses);
    }

    private void requirePositive(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw ExternalOrderBusinessException.manual(fieldName + "不能为空且必须大于0");
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    static String truncateError(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}

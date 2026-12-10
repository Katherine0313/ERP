package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseItemDTO;
import com.erp.dto.PurchaseOrderSaveDTO;
import com.erp.dto.RequisitionToOrderDTO;
import com.erp.entity.Product;
import com.erp.entity.ProductPrice;
import com.erp.entity.ProductSku;
import com.erp.entity.PurchaseOrder;
import com.erp.entity.PurchaseOrderItem;
import com.erp.entity.PurchaseRequisition;
import com.erp.entity.PurchaseRequisitionItem;
import com.erp.entity.Supplier;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductPriceMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.PurchaseInMapper;
import com.erp.mapper.PurchaseOrderItemMapper;
import com.erp.helper.BillAuditPolicy;
import com.erp.mapper.PurchaseOrderMapper;
import com.erp.service.PurchaseNumberService;
import com.erp.service.PurchaseOrderService;
import com.erp.service.SupplierService;
import com.erp.vo.PurchasePriceVO;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final Set<String> STATUSES = Set.of("0", "1", "2");
    private static final Set<String> SOURCE_TYPES = Set.of("MANUAL", "REQUISITION");
    private static final String BIZ_TYPE = "purchase_order";
    private static final String PREFIX = "CGDD";

    @Resource
    private PurchaseOrderMapper orderMapper;
    @Resource
    private PurchaseOrderItemMapper orderItemMapper;
    @Resource
    private PurchaseInMapper purchaseInMapper;
    @Resource
    private SupplierService supplierService;
    @Resource
    private PurchaseNumberService purchaseNumberService;
    @Resource
    private PurchaseSkuResolver skuResolver;
    @Resource
    private ProductPriceMapper productPriceMapper;
    @Resource
    private ProductMapper productMapper;
    @Resource
    private ProductSkuMapper productSkuMapper;

    @Override
    public PageResult<PurchaseOrder> page(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = normalize(query);
        long total = orderMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<PurchaseOrder> records = orderMapper.selectPage(
                q, (q.getPageNum() - 1) * q.getPageSize(), q.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public PurchaseOrder detail(Long id) {
        PurchaseOrder order = getExisting(id);
        order.setItems(orderItemMapper.selectByOrderId(id));
        return order;
    }

    @Resource
    private BillAuditPolicy billAuditPolicy;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PurchaseOrderSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            PurchaseOrder existing = orderMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        Supplier supplier = supplierService.getEnabled(dto.getSupplierId());
        LocalDateTime now = LocalDateTime.now();
        String sourceType = normalizeSourceType(dto.getSourceType());
        List<PurchaseOrderItem> items = buildItems(dto.getItems(), supplier.getTaxRate(), now);
        PurchaseOrder order = newOrder(supplier, dto.getBizDate(), dto.getExpectDate(),
                dto.getDiscountAmount(), dto.getRemark(), requestId, sourceType,
                dto.getSourceId(), trimToNull(dto.getSourceNo()), items, now);
        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                PurchaseOrder existing = orderMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }
        insertItems(order.getId(), items);
        // 单据强制审核关闭时，保存后立即审核
        if (!billAuditPolicy.isForceAudit()) {
            audit(order.getId());
        }
        return order.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PurchaseOrderSaveDTO dto) {
        PurchaseOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购订单可以修改");
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        Supplier supplier = supplierService.getEnabled(dto.getSupplierId());
        LocalDateTime now = LocalDateTime.now();
        List<PurchaseOrderItem> items = buildItems(dto.getItems(), supplier.getTaxRate(), now);
        PurchaseOrder order = newOrder(supplier, dto.getBizDate(), dto.getExpectDate(),
                dto.getDiscountAmount(), dto.getRemark(), null,
                normalizeSourceType(dto.getSourceType() == null ? existing.getSourceType() : dto.getSourceType()),
                dto.getSourceId() == null ? existing.getSourceId() : dto.getSourceId(),
                trimToNull(dto.getSourceNo() == null ? existing.getSourceNo() : dto.getSourceNo()),
                items, now);
        order.setId(id);
        order.setOrderNo(existing.getOrderNo());
        if (orderMapper.update(order) == 0) {
            throw conflict("采购订单状态已变更，请刷新后重试");
        }
        orderItemMapper.physicalDeleteByOrderId(id);
        insertItems(id, items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PurchaseOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus()) && !"2".equals(existing.getStatus())) {
            throw badRequest("只有草稿或已作废采购订单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (orderMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购订单状态已变更，请刷新后重试");
        }
        orderItemMapper.physicalDeleteByOrderId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        PurchaseOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购订单可以审核");
        }
        LocalDateTime now = LocalDateTime.now();
        if (orderMapper.audit(id, currentUserId(), now, currentUserId(), now) == 0) {
            throw conflict("采购订单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        PurchaseOrder existing = getExisting(id);
        if (!"1".equals(existing.getStatus())) {
            throw badRequest("只有已审核采购订单可以反审核");
        }
        if (!"0".equals(existing.getExecuteStatus())
                || purchaseInMapper.countAuditedByOrder(id) > 0) {
            throw badRequest("采购订单已入库，请先反审核采购入库单");
        }
        if (orderMapper.unaudit(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购订单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        PurchaseOrder existing = getExisting(id);
        if ("2".equals(existing.getStatus())) {
            throw badRequest("采购订单已作废");
        }
        if ("1".equals(existing.getStatus())
                && (!"0".equals(existing.getExecuteStatus())
                    || purchaseInMapper.countAuditedByOrder(id) > 0)) {
            throw badRequest("采购订单已入库，不能作废");
        }
        if (orderMapper.voidBill(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购订单状态已变更，请刷新后重试");
        }
    }

    @Override
    public List<PurchaseOrder> open(Long supplierId) {
        return orderMapper.selectOpen(supplierId);
    }

    @Override
    public List<PurchaseOrderItem> availableItems(Long orderId) {
        PurchaseOrder order = getExisting(orderId);
        if (!"1".equals(order.getStatus())) {
            throw badRequest("只有已审核采购订单可以入库");
        }
        List<PurchaseOrderItem> items = orderItemMapper.selectByOrderId(orderId);
        List<PurchaseOrderItem> available = new ArrayList<>();
        for (PurchaseOrderItem item : items) {
            long remaining = zeroIfNull(item.getBaseQty()) - zeroIfNull(item.getReceiveQty());
            if (remaining > 0) {
                item.setRemainingQty(remaining);
                available.add(item);
            }
        }
        return available;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromRequisition(PurchaseRequisition requisition,
                                      List<PurchaseRequisitionItem> requisitionItems,
                                      RequisitionToOrderDTO dto) {
        Supplier supplier = supplierService.getEnabled(dto.getSupplierId());
        LocalDateTime now = LocalDateTime.now();
        List<PurchaseOrderItem> items = new ArrayList<>(requisitionItems.size());
        int lineNo = 1;
        for (PurchaseRequisitionItem source : requisitionItems) {
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setLineNo(lineNo++);
            item.setProductId(source.getProductId());
            item.setSkuId(source.getSkuId());
            item.setSkuCode(source.getSkuCode());
            item.setBarCode(source.getBarCode());
            item.setProductName(source.getProductName());
            item.setSpecText(source.getSpecText());
            item.setUnitId(source.getUnitId());
            item.setUnitName(source.getUnitName());
            item.setRatio(source.getRatio());
            item.setQty(source.getQty());
            item.setBaseQty(source.getBaseQty());
            BigDecimal price = scale6(zeroIfNull(source.getSuggestPrice()));
            BigDecimal taxRate = zeroIfNull(supplier.getTaxRate());
            item.setPrice(price);
            item.setAmount(scale6(BigDecimal.valueOf(zeroIfNull(source.getQty())).multiply(price)));
            item.setTaxRate(taxRate);
            item.setIncludeTax("0");
            item.setTaxAmount(calcTax(item.getAmount(), taxRate));
            item.setTaxTotalAmount(scale6(item.getAmount().add(item.getTaxAmount())));
            item.setSourceItemId(source.getId());
            item.setRemark(source.getRemark());
            item.setCreateTime(now);
            items.add(item);
        }
        PurchaseOrder order = newOrder(supplier, dto.getBizDate(), dto.getExpectDate(), ZERO,
                dto.getRemark(), null, "REQUISITION", requisition.getId(), requisition.getRequisitionNo(),
                items, now);
        orderMapper.insert(order);
        insertItems(order.getId(), items);
        return order.getId();
    }

    @Override
    public PurchasePriceVO price(Long supplierId, Long skuId, Long unitId) {
        if (skuId == null) {
            throw badRequest("商品不能为空");
        }
        Long effectiveUnitId = unitId == null ? 0L : unitId;
        PurchasePriceVO vo = new PurchasePriceVO();
        vo.setSkuId(skuId);
        vo.setUnitId(effectiveUnitId);
        ProductPrice productPrice = supplierId == null ? null
                : productPriceMapper.selectPurchasePrice(skuId, effectiveUnitId, supplierId);
        if (productPrice != null) {
            vo.setPrice(scale6(zeroIfNull(productPrice.getPrice())));
            vo.setTaxRate(productPrice.getTaxRate());
            vo.setIncludeTax(productPrice.getIncludeTax() == null ? "0" : productPrice.getIncludeTax());
            vo.setPriceType(productPrice.getPriceType());
            return vo;
        }
        ProductSku sku = productSkuMapper.selectById(skuId);
        if (sku == null) {
            throw badRequest("SKU 不存在或已删除");
        }
        Product product = productMapper.selectById(sku.getProductId());
        vo.setPrice(product == null ? ZERO : scale6(zeroIfNull(product.getCostPrice())));
        vo.setTaxRate(ZERO);
        vo.setIncludeTax("0");
        vo.setPriceType("COST");
        return vo;
    }

    private PurchaseOrder newOrder(Supplier supplier, LocalDateTime bizDate, LocalDateTime expectDate,
                                   BigDecimal discountAmount, String remark, String clientRequestId,
                                   String sourceType, Long sourceId, String sourceNo,
                                   List<PurchaseOrderItem> items, LocalDateTime now) {
        BigDecimal totalAmount = ZERO;
        BigDecimal taxAmount = ZERO;
        BigDecimal totalTaxAmount = ZERO;
        long totalQty = 0L;
        for (PurchaseOrderItem item : items) {
            totalAmount = totalAmount.add(item.getAmount());
            taxAmount = taxAmount.add(item.getTaxAmount());
            totalTaxAmount = totalTaxAmount.add(item.getTaxTotalAmount());
            totalQty += zeroIfNull(item.getBaseQty());
        }
        totalAmount = scale6(totalAmount);
        taxAmount = scale6(taxAmount);
        totalTaxAmount = scale6(totalTaxAmount);
        BigDecimal discount = scale6(discountAmount == null ? ZERO : discountAmount);
        if (discount.signum() < 0) {
            throw badRequest("优惠金额不能为负");
        }
        if (discount.compareTo(totalTaxAmount) > 0) {
            throw badRequest("优惠金额不能大于价税合计");
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNo(purchaseNumberService.next(BIZ_TYPE, PREFIX, now));
        order.setSupplierId(supplier.getId());
        order.setSupplierName(supplier.getName());
        order.setBizDate(bizDate);
        order.setExpectDate(expectDate);
        order.setStatus("0");
        order.setExecuteStatus("0");
        order.setTotalQty(totalQty);
        order.setTotalAmount(totalAmount);
        order.setTaxAmount(taxAmount);
        order.setTotalTaxAmount(totalTaxAmount);
        order.setDiscountAmount(discount);
        order.setFinalAmount(scale6(totalTaxAmount.subtract(discount)));
        order.setSourceType(sourceType);
        order.setSourceId(sourceId);
        order.setSourceNo(sourceNo);
        order.setRemark(trimToNull(remark));
        order.setClientRequestId(clientRequestId);
        order.setCreatedBy(currentUserId());
        order.setUpdatedBy(currentUserId());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        return order;
    }

    private void insertItems(Long orderId, List<PurchaseOrderItem> items) {
        for (PurchaseOrderItem item : items) {
            item.setOrderId(orderId);
        }
        orderItemMapper.batchInsert(items);
    }

    private List<PurchaseOrderItem> buildItems(List<PurchaseItemDTO> dtos,
                                               BigDecimal defaultTaxRate, LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        BigDecimal defaultRate = defaultTaxRate == null ? ZERO : defaultTaxRate;
        List<PurchaseOrderItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (PurchaseItemDTO dto : dtos) {
            PurchaseSkuResolver.SkuSnapshot sku = skuResolver.resolve(dto.getSkuId(), dto.getUnitId());
            BigDecimal rawPrice = dto.getPrice() == null ? ZERO : scale6(dto.getPrice());
            if (rawPrice.signum() < 0) {
                throw badRequest(sku.productName() + " 单价不能为负");
            }
            BigDecimal taxRate = dto.getTaxRate() == null ? defaultRate : dto.getTaxRate();
            if (taxRate.signum() < 0 || taxRate.compareTo(HUNDRED) > 0) {
                throw badRequest(sku.productName() + " 税率必须在 0 到 100 之间");
            }
            String includeTax = "1".equals(dto.getIncludeTax()) ? "1" : "0";
            BigDecimal price = "1".equals(includeTax)
                    ? rawPrice.divide(BigDecimal.ONE.add(taxRate.divide(HUNDRED, 8, RoundingMode.HALF_UP)),
                            6, RoundingMode.HALF_UP)
                    : rawPrice;

            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setLineNo(lineNo++);
            item.setProductId(sku.productId());
            item.setSkuId(sku.skuId());
            item.setSkuCode(sku.skuCode());
            item.setBarCode(sku.barCode());
            item.setProductName(sku.productName());
            item.setSpecText(sku.specText());
            item.setUnitId(sku.unitId());
            item.setUnitName(sku.unitName());
            item.setRatio(sku.ratio());
            item.setQty(dto.getQty());
            item.setBaseQty(BigDecimal.valueOf(dto.getQty())
                    .multiply(BigDecimal.valueOf(sku.ratio())).longValueExact());
            item.setPrice(price);
            item.setAmount(scale6(BigDecimal.valueOf(dto.getQty()).multiply(price)));
            item.setTaxRate(taxRate);
            item.setIncludeTax(includeTax);
            item.setTaxAmount(calcTax(item.getAmount(), taxRate));
            item.setTaxTotalAmount(scale6(item.getAmount().add(item.getTaxAmount())));
            item.setReceiveQty(0L);
            item.setSourceItemId(dto.getSourceItemId());
            item.setRemark(trimToNull(dto.getRemark()));
            item.setCreateTime(now);
            items.add(item);
        }
        return items;
    }

    private BigDecimal calcTax(BigDecimal amount, BigDecimal taxRate) {
        if (amount == null || taxRate == null || taxRate.signum() == 0) {
            return ZERO;
        }
        return scale6(amount.multiply(taxRate).divide(HUNDRED, 8, RoundingMode.HALF_UP));
    }

    private String normalizeSourceType(String sourceType) {
        String value = trimToNull(sourceType);
        if (value == null) {
            return "MANUAL";
        }
        String upper = value.toUpperCase();
        if (!SOURCE_TYPES.contains(upper)) {
            throw badRequest("来源类型只能是 MANUAL / REQUISITION");
        }
        return upper;
    }

    private PurchaseOrder getExisting(Long id) {
        if (id == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "采购订单不存在");
        }
        PurchaseOrder existing = orderMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "采购订单不存在");
        }
        return existing;
    }

    private PurchaseBillQueryDTO normalize(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = query == null ? new PurchaseBillQueryDTO() : query;
        q.setKeyword(trimToNull(q.getKeyword()));
        if (q.getStatus() != null && !q.getStatus().isBlank()) {
            String status = q.getStatus().trim();
            if (!STATUSES.contains(status)) {
                throw badRequest("单据状态只能是 0/1/2");
            }
            q.setStatus(status);
        } else {
            q.setStatus(null);
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw badRequest("开始日期不能晚于结束日期");
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1
                ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        return q;
    }

    private long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private BigDecimal scale6(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Long currentUserId() {
        return AdminContext.getAdminId();
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }
}

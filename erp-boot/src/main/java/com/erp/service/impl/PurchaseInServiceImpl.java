package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseInSaveDTO;
import com.erp.dto.PurchaseItemDTO;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.PurchaseIn;
import com.erp.entity.PurchaseInItem;
import com.erp.entity.PurchaseOrder;
import com.erp.entity.PurchaseOrderItem;
import com.erp.entity.Supplier;
import com.erp.mapper.PurchaseInItemMapper;
import com.erp.helper.BillAuditPolicy;
import com.erp.mapper.PurchaseInMapper;
import com.erp.mapper.PurchaseOrderItemMapper;
import com.erp.mapper.PurchaseOrderMapper;
import com.erp.mapper.PurchaseReturnItemMapper;
import com.erp.mapper.PurchaseReturnMapper;
import com.erp.service.DepotService;
import com.erp.service.PurchaseInService;
import com.erp.service.PurchaseNumberService;
import com.erp.service.StockService;
import com.erp.service.SupplierService;
import com.erp.vo.StockChangeResult;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseInServiceImpl implements PurchaseInService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final Set<String> STATUSES = Set.of("0", "1", "2");
    private static final String BIZ_TYPE = "purchase_in";
    private static final String PREFIX = "CGRK";

    @Resource
    private PurchaseInMapper inMapper;
    @Resource
    private PurchaseInItemMapper inItemMapper;
    @Resource
    private PurchaseOrderMapper orderMapper;
    @Resource
    private PurchaseOrderItemMapper orderItemMapper;
    @Resource
    private PurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private PurchaseReturnItemMapper purchaseReturnItemMapper;
    @Resource
    private SupplierService supplierService;
    @Resource
    private DepotService depotService;
    @Resource
    private PurchaseNumberService purchaseNumberService;
    @Resource
    private PurchaseSkuResolver skuResolver;
    @Resource
    private StockService stockService;

    @Override
    public PageResult<PurchaseIn> page(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = normalize(query);
        long total = inMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<PurchaseIn> records = inMapper.selectPage(
                q, (q.getPageNum() - 1) * q.getPageSize(), q.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public PurchaseIn detail(Long id) {
        PurchaseIn purchaseIn = getExisting(id);
        purchaseIn.setItems(inItemMapper.selectByInId(id));
        return purchaseIn;
    }

    @Resource
    private BillAuditPolicy billAuditPolicy;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PurchaseInSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            PurchaseIn existing = inMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Header header = resolveHeader(dto);
        List<PurchaseInItem> items = buildItems(dto.getItems(), header, now);

        PurchaseIn purchaseIn = newHeader(dto.getBizDate(), header, dto.getDiscountAmount(),
                dto.getRemark(), requestId, items, now);
        try {
            inMapper.insert(purchaseIn);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                PurchaseIn existing = inMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }
        insertItems(purchaseIn.getId(), items);
        // 单据强制审核关闭时，保存后立即审核
        if (!billAuditPolicy.isForceAudit()) {
            audit(purchaseIn.getId());
        }
        return purchaseIn.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PurchaseInSaveDTO dto) {
        PurchaseIn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购入库单可以修改");
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Header header = resolveHeader(dto);
        List<PurchaseInItem> items = buildItems(dto.getItems(), header, now);

        PurchaseIn purchaseIn = newHeader(dto.getBizDate(), header, dto.getDiscountAmount(),
                dto.getRemark(), null, items, now);
        purchaseIn.setId(id);
        purchaseIn.setInNo(existing.getInNo());
        if (inMapper.update(purchaseIn) == 0) {
            throw conflict("采购入库单状态已变更，请刷新后重试");
        }
        inItemMapper.physicalDeleteByInId(id);
        insertItems(id, items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PurchaseIn existing = getExisting(id);
        if (!"0".equals(existing.getStatus()) && !"2".equals(existing.getStatus())) {
            throw badRequest("只有草稿或已作废采购入库单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (inMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购入库单状态已变更，请刷新后重试");
        }
        inItemMapper.physicalDeleteByInId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        PurchaseIn bill = inMapper.selectByIdForUpdate(id);
        if (bill == null) {
            throw notFound();
        }
        if (!"0".equals(bill.getStatus())) {
            throw badRequest("只有草稿采购入库单可以审核");
        }
        List<PurchaseInItem> items = inItemMapper.selectByInId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        Long operator = currentUserId();

        // 先占用订单剩余可入库量，超量直接失败
        if (bill.getOrderId() != null) {
            for (PurchaseInItem item : items) {
                if (item.getOrderItemId() == null
                        || orderItemMapper.increaseReceiveQty(item.getOrderItemId(),
                            zeroIfNull(item.getBaseQty())) == 0) {
                    throw badRequest(item.getProductName() + " 入库数量超过采购订单剩余数量");
                }
            }
        }

        List<PurchaseInItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(PurchaseInItem::getSkuId));
        for (PurchaseInItem item : sorted) {
            StockChangeCmd cmd = buildStockCmd(bill, item, depotId, "PURCHASE_IN", now, operator);
            cmd.setCostAmount(scale6(item.getAmount()));
            StockChangeResult result = stockService.increase(cmd);
            inItemMapper.updateCost(item.getId(), scale4(result.getCostPrice()),
                    scale6(result.getCostAmount()));
        }

        if (inMapper.audit(id, operator, now, operator, now) == 0) {
            throw conflict("采购入库单状态已变更，请刷新后重试");
        }
        if (bill.getOrderId() != null) {
            recomputeExecuteStatus(bill.getOrderId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        PurchaseIn bill = inMapper.selectByIdForUpdate(id);
        if (bill == null || !"1".equals(bill.getStatus())) {
            throw badRequest("只有已审核采购入库单可以反审核");
        }
        if (purchaseReturnMapper.countAuditedByIn(id) > 0) {
            throw badRequest("存在已审核的采购退货单，请先反审核退货单");
        }
        List<PurchaseInItem> items = inItemMapper.selectByInId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        Long operator = currentUserId();

        List<PurchaseInItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(PurchaseInItem::getSkuId));
        for (PurchaseInItem item : sorted) {
            StockChangeCmd cmd = buildStockCmd(bill, item, depotId, "PURCHASE_IN_REVERSE", now, operator);
            cmd.setBaseQty(zeroIfNull(item.getBaseQty()));
            cmd.setCostPrice(item.getCostPrice());
            cmd.setCostAmount(scale6(zeroIfNull(item.getCostAmount())));
            cmd.setShortageMessage("库存不足，无法反审核");
            stockService.decrease(cmd);
        }

        if (inMapper.unaudit(id, operator, now) == 0) {
            throw conflict("采购入库单状态已变更，请刷新后重试");
        }
        if (bill.getOrderId() != null) {
            for (PurchaseInItem item : items) {
                if (item.getOrderItemId() != null
                        && orderItemMapper.decreaseReceiveQty(item.getOrderItemId(),
                            zeroIfNull(item.getBaseQty())) == 0) {
                    throw conflict("采购订单已入库数量异常，无法反审核");
                }
            }
            recomputeExecuteStatus(bill.getOrderId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        PurchaseIn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购入库单可以作废");
        }
        if (inMapper.voidBill(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购入库单状态已变更，请刷新后重试");
        }
    }

    @Override
    public List<PurchaseInItem> availableItems(Long inId) {
        PurchaseIn purchaseIn = getExisting(inId);
        if (!"1".equals(purchaseIn.getStatus())) {
            throw badRequest("只有已审核采购入库单可以退货");
        }
        List<PurchaseInItem> items = inItemMapper.selectByInId(inId);
        List<PurchaseInItem> available = new ArrayList<>();
        for (PurchaseInItem item : items) {
            Long returned = purchaseReturnItemMapper.selectReturnedQtyByInItem(item.getId());
            long remaining = zeroIfNull(item.getBaseQty()) - zeroIfNull(returned);
            if (remaining > 0) {
                item.setRemainingQty(remaining);
                available.add(item);
            }
        }
        return available;
    }

    private Header resolveHeader(PurchaseInSaveDTO dto) {
        PurchaseOrder order = null;
        if (dto.getOrderId() != null) {
            order = orderMapper.selectById(dto.getOrderId());
            if (order == null) {
                throw badRequest("来源采购订单不存在");
            }
            if (!"1".equals(order.getStatus())) {
                throw badRequest("来源采购订单未审核，不能入库");
            }
            if (dto.getSupplierId() != null && !dto.getSupplierId().equals(order.getSupplierId())) {
                throw badRequest("供应商与来源采购订单不一致");
            }
        }
        Supplier supplier = null;
        Long supplierId = order == null ? dto.getSupplierId() : order.getSupplierId();
        if (supplierId != null) {
            supplier = supplierService.getEnabled(supplierId);
        }
        return new Header(order, supplier, dto.getDepotId());
    }

    private PurchaseIn newHeader(LocalDateTime bizDate, Header header, BigDecimal discountAmount,
                                 String remark, String requestId,
                                 List<PurchaseInItem> items, LocalDateTime now) {
        BigDecimal totalAmount = ZERO;
        BigDecimal taxAmount = ZERO;
        BigDecimal totalTaxAmount = ZERO;
        long totalQty = 0L;
        for (PurchaseInItem item : items) {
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

        PurchaseIn purchaseIn = new PurchaseIn();
        purchaseIn.setInNo(purchaseNumberService.next(BIZ_TYPE, PREFIX, now));
        if (header.order != null) {
            purchaseIn.setOrderId(header.order.getId());
            purchaseIn.setOrderNo(header.order.getOrderNo());
            purchaseIn.setSupplierId(header.order.getSupplierId());
            purchaseIn.setSupplierName(header.order.getSupplierName());
            purchaseIn.setSourceType("ORDER");
        } else {
            purchaseIn.setSourceType("MANUAL");
            if (header.supplier != null) {
                purchaseIn.setSupplierId(header.supplier.getId());
                purchaseIn.setSupplierName(header.supplier.getName());
            }
        }
        purchaseIn.setBizDate(bizDate);
        purchaseIn.setDepotId(depotService.resolveDepotId(header.depotId));
        purchaseIn.setStatus("0");
        purchaseIn.setTotalQty(totalQty);
        purchaseIn.setTotalAmount(totalAmount);
        purchaseIn.setTaxAmount(taxAmount);
        purchaseIn.setTotalTaxAmount(totalTaxAmount);
        purchaseIn.setDiscountAmount(discount);
        purchaseIn.setFinalAmount(scale6(totalTaxAmount.subtract(discount)));
        purchaseIn.setRemark(trimToNull(remark));
        purchaseIn.setClientRequestId(requestId);
        purchaseIn.setCreatedBy(currentUserId());
        purchaseIn.setUpdatedBy(currentUserId());
        purchaseIn.setCreateTime(now);
        purchaseIn.setUpdateTime(now);
        return purchaseIn;
    }

    private List<PurchaseInItem> buildItems(List<PurchaseItemDTO> dtos, Header header, LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        Map<Long, PurchaseOrderItem> orderItems = new HashMap<>();
        if (header.order != null) {
            for (PurchaseOrderItem orderItem : orderItemMapper.selectByOrderId(header.order.getId())) {
                orderItems.put(orderItem.getId(), orderItem);
            }
        }
        BigDecimal defaultRate = header.supplier == null || header.supplier.getTaxRate() == null
                ? ZERO : header.supplier.getTaxRate();

        List<PurchaseInItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (PurchaseItemDTO dto : dtos) {
            PurchaseSkuResolver.SkuSnapshot sku = skuResolver.resolve(dto.getSkuId(), dto.getUnitId());
            PurchaseOrderItem orderItem = null;
            if (header.order != null) {
                orderItem = orderItems.get(dto.getSourceItemId());
                if (orderItem == null) {
                    throw badRequest(sku.productName() + " 不是来源采购订单的明细");
                }
                if (!orderItem.getSkuId().equals(sku.skuId())) {
                    throw badRequest(sku.productName() + " 与采购订单明细商品不一致");
                }
            }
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

            PurchaseInItem item = new PurchaseInItem();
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
            item.setCostAmount(ZERO);
            item.setOrderItemId(orderItem == null ? null : orderItem.getId());
            item.setRemark(trimToNull(dto.getRemark()));
            item.setCreateTime(now);
            items.add(item);
        }
        return items;
    }

    private StockChangeCmd buildStockCmd(PurchaseIn bill, PurchaseInItem item, Long depotId,
                                         String bizType, LocalDateTime now, Long operator) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setBizType(bizType);
        cmd.setDepotId(depotId);
        cmd.setProductId(item.getProductId());
        cmd.setSkuId(item.getSkuId());
        cmd.setProductName(item.getProductName());
        cmd.setBaseQty(item.getBaseQty());
        cmd.setUnitPrice(item.getPrice());
        cmd.setAmount(item.getAmount());
        cmd.setBizId(bill.getId());
        cmd.setBizNo(bill.getInNo());
        cmd.setBizTime(bill.getBizDate());
        cmd.setRemark(item.getRemark() == null ? bill.getRemark() : item.getRemark());
        cmd.setNow(now);
        cmd.setOperator(operator);
        return cmd;
    }

    private void recomputeExecuteStatus(Long orderId) {
        Long total = orderItemMapper.sumBaseQtyByOrder(orderId);
        Long received = orderItemMapper.sumReceiveQtyByOrder(orderId);
        long totalQty = zeroIfNull(total);
        long receivedQty = zeroIfNull(received);
        String executeStatus;
        if (receivedQty <= 0) {
            executeStatus = "0";
        } else if (receivedQty >= totalQty) {
            executeStatus = "2";
        } else {
            executeStatus = "1";
        }
        orderMapper.updateExecuteStatus(orderId, executeStatus, currentUserId(), LocalDateTime.now());
    }

    private void insertItems(Long inId, List<PurchaseInItem> items) {
        for (PurchaseInItem item : items) {
            item.setInId(inId);
        }
        inItemMapper.batchInsert(items);
    }

    private PurchaseIn getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        PurchaseIn existing = inMapper.selectById(id);
        if (existing == null) {
            throw notFound();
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

    private BigDecimal calcTax(BigDecimal amount, BigDecimal taxRate) {
        if (amount == null || taxRate == null || taxRate.signum() == 0) {
            return ZERO;
        }
        return scale6(amount.multiply(taxRate).divide(HUNDRED, 8, RoundingMode.HALF_UP));
    }

    private long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private BigDecimal scale4(BigDecimal value) {
        return value == null ? ZERO : value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal scale6(BigDecimal value) {
        return value == null ? ZERO : value.setScale(6, RoundingMode.HALF_UP);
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

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "采购入库单不存在");
    }

    /** 表头解析结果：来源订单与供应商二选一。 */
    private static final class Header {
        private final PurchaseOrder order;
        private final Supplier supplier;
        private final Long depotId;

        private Header(PurchaseOrder order, Supplier supplier, Long depotId) {
            this.order = order;
            this.supplier = supplier;
            this.depotId = depotId;
        }
    }
}

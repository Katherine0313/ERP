package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseItemDTO;
import com.erp.dto.PurchaseReturnSaveDTO;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.PurchaseIn;
import com.erp.entity.PurchaseInItem;
import com.erp.entity.PurchaseReturn;
import com.erp.entity.PurchaseReturnItem;
import com.erp.entity.Supplier;
import com.erp.mapper.PurchaseInItemMapper;
import com.erp.mapper.PurchaseInMapper;
import com.erp.mapper.PurchaseReturnItemMapper;
import com.erp.helper.BillAuditPolicy;
import com.erp.mapper.PurchaseReturnMapper;
import com.erp.service.DepotService;
import com.erp.service.PurchaseNumberService;
import com.erp.service.PurchaseReturnService;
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
public class PurchaseReturnServiceImpl implements PurchaseReturnService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final Set<String> STATUSES = Set.of("0", "1", "2");
    private static final String BIZ_TYPE = "purchase_return";
    private static final String PREFIX = "CGTH";

    @Resource
    private PurchaseReturnMapper returnMapper;
    @Resource
    private PurchaseReturnItemMapper returnItemMapper;
    @Resource
    private PurchaseInMapper inMapper;
    @Resource
    private PurchaseInItemMapper inItemMapper;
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
    public PageResult<PurchaseReturn> page(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = normalize(query);
        long total = returnMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<PurchaseReturn> records = returnMapper.selectPage(
                q, (q.getPageNum() - 1) * q.getPageSize(), q.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public PurchaseReturn detail(Long id) {
        PurchaseReturn purchaseReturn = getExisting(id);
        purchaseReturn.setItems(returnItemMapper.selectByReturnId(id));
        return purchaseReturn;
    }

    @Resource
    private BillAuditPolicy billAuditPolicy;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PurchaseReturnSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            PurchaseReturn existing = returnMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Header header = resolveHeader(dto);
        List<PurchaseReturnItem> items = buildItems(dto.getItems(), header, now);

        PurchaseReturn purchaseReturn = newHeader(dto.getBizDate(), header, dto.getDiscountAmount(),
                dto.getRemark(), requestId, items, now);
        try {
            returnMapper.insert(purchaseReturn);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                PurchaseReturn existing = returnMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }
        insertItems(purchaseReturn.getId(), items);
        // 单据强制审核关闭时，保存后立即审核
        if (!billAuditPolicy.isForceAudit()) {
            audit(purchaseReturn.getId());
        }
        return purchaseReturn.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PurchaseReturnSaveDTO dto) {
        PurchaseReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购退货单可以修改");
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Header header = resolveHeader(dto);
        List<PurchaseReturnItem> items = buildItems(dto.getItems(), header, now);

        PurchaseReturn purchaseReturn = newHeader(dto.getBizDate(), header, dto.getDiscountAmount(),
                dto.getRemark(), null, items, now);
        purchaseReturn.setId(id);
        purchaseReturn.setReturnNo(existing.getReturnNo());
        if (returnMapper.update(purchaseReturn) == 0) {
            throw conflict("采购退货单状态已变更，请刷新后重试");
        }
        returnItemMapper.physicalDeleteByReturnId(id);
        insertItems(id, items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PurchaseReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus()) && !"2".equals(existing.getStatus())) {
            throw badRequest("只有草稿或已作废采购退货单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (returnMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购退货单状态已变更，请刷新后重试");
        }
        returnItemMapper.physicalDeleteByReturnId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        PurchaseReturn bill = returnMapper.selectByIdForUpdate(id);
        if (bill == null) {
            throw notFound();
        }
        if (!"0".equals(bill.getStatus())) {
            throw badRequest("只有草稿采购退货单可以审核");
        }
        List<PurchaseReturnItem> items = returnItemMapper.selectByReturnId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        Long operator = currentUserId();

        // 先校验可退数量，避免部分行已出库后才失败
        for (PurchaseReturnItem item : items) {
            if (item.getInItemId() == null) {
                continue;
            }
            PurchaseInItem inItem = inItemMapper.selectById(item.getInItemId());
            if (inItem == null) {
                throw badRequest(item.getProductName() + " 原入库明细不存在");
            }
            Long returned = returnItemMapper.selectReturnedQtyByInItem(item.getInItemId());
            if (zeroIfNull(returned) + zeroIfNull(item.getBaseQty()) > zeroIfNull(inItem.getBaseQty())) {
                throw badRequest(item.getProductName() + " 退货数量超过原入库数量");
            }
        }

        List<PurchaseReturnItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(PurchaseReturnItem::getSkuId));
        for (PurchaseReturnItem item : sorted) {
            StockChangeCmd cmd = buildStockCmd(bill, item, depotId, "PURCHASE_RETURN", now, operator);
            cmd.setBaseQty(zeroIfNull(item.getBaseQty()));
            applySourceCost(cmd, item);
            cmd.setShortageMessage("库存不足，无法退货");
            StockChangeResult result = stockService.decrease(cmd);
            returnItemMapper.updateCost(item.getId(), scale4(result.getCostPrice()),
                    scale6(result.getCostAmount()));
        }

        if (returnMapper.audit(id, operator, now, operator, now) == 0) {
            throw conflict("采购退货单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        PurchaseReturn bill = returnMapper.selectByIdForUpdate(id);
        if (bill == null || !"1".equals(bill.getStatus())) {
            throw badRequest("只有已审核采购退货单可以反审核");
        }
        List<PurchaseReturnItem> items = returnItemMapper.selectByReturnId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        Long operator = currentUserId();

        List<PurchaseReturnItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(PurchaseReturnItem::getSkuId));
        for (PurchaseReturnItem item : sorted) {
            StockChangeCmd cmd = buildStockCmd(bill, item, depotId, "PURCHASE_RETURN_REVERSE", now, operator);
            cmd.setBaseQty(zeroIfNull(item.getBaseQty()));
            cmd.setCostPrice(item.getCostPrice());
            cmd.setCostAmount(scale6(zeroIfNull(item.getCostAmount())));
            stockService.increase(cmd);
        }

        if (returnMapper.unaudit(id, operator, now) == 0) {
            throw conflict("采购退货单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        PurchaseReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿采购退货单可以作废");
        }
        if (returnMapper.voidBill(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("采购退货单状态已变更，请刷新后重试");
        }
    }

    private Header resolveHeader(PurchaseReturnSaveDTO dto) {
        PurchaseIn sourceIn = null;
        if (dto.getInId() != null) {
            sourceIn = inMapper.selectById(dto.getInId());
            if (sourceIn == null) {
                throw badRequest("原采购入库单不存在");
            }
            if (!"1".equals(sourceIn.getStatus())) {
                throw badRequest("原采购入库单未审核，不能退货");
            }
            if (dto.getDepotId() != null && dto.getDepotId() != 0
                    && !dto.getDepotId().equals(sourceIn.getDepotId())) {
                throw badRequest("退货仓必须与原入库仓一致");
            }
        }
        Supplier supplier = null;
        Long supplierId = sourceIn == null ? dto.getSupplierId() : sourceIn.getSupplierId();
        if (supplierId != null) {
            supplier = supplierService.getEnabled(supplierId);
        }
        Long depotId = sourceIn == null ? dto.getDepotId() : sourceIn.getDepotId();
        return new Header(sourceIn, supplier, depotId);
    }

    private PurchaseReturn newHeader(LocalDateTime bizDate, Header header, BigDecimal discountAmount,
                                     String remark, String requestId,
                                     List<PurchaseReturnItem> items, LocalDateTime now) {
        BigDecimal totalAmount = ZERO;
        BigDecimal taxAmount = ZERO;
        BigDecimal totalTaxAmount = ZERO;
        long totalQty = 0L;
        for (PurchaseReturnItem item : items) {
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

        PurchaseReturn purchaseReturn = new PurchaseReturn();
        purchaseReturn.setReturnNo(purchaseNumberService.next(BIZ_TYPE, PREFIX, now));
        if (header.sourceIn != null) {
            purchaseReturn.setInId(header.sourceIn.getId());
            purchaseReturn.setInNo(header.sourceIn.getInNo());
            purchaseReturn.setSupplierId(header.sourceIn.getSupplierId());
            purchaseReturn.setSupplierName(header.sourceIn.getSupplierName());
            purchaseReturn.setSourceType("IN");
        } else {
            purchaseReturn.setSourceType("MANUAL");
            if (header.supplier != null) {
                purchaseReturn.setSupplierId(header.supplier.getId());
                purchaseReturn.setSupplierName(header.supplier.getName());
            }
        }
        purchaseReturn.setBizDate(bizDate);
        purchaseReturn.setDepotId(depotService.resolveDepotId(header.depotId));
        purchaseReturn.setStatus("0");
        purchaseReturn.setTotalQty(totalQty);
        purchaseReturn.setTotalAmount(totalAmount);
        purchaseReturn.setTaxAmount(taxAmount);
        purchaseReturn.setTotalTaxAmount(totalTaxAmount);
        purchaseReturn.setDiscountAmount(discount);
        purchaseReturn.setFinalAmount(scale6(totalTaxAmount.subtract(discount)));
        purchaseReturn.setRemark(trimToNull(remark));
        purchaseReturn.setClientRequestId(requestId);
        purchaseReturn.setCreatedBy(currentUserId());
        purchaseReturn.setUpdatedBy(currentUserId());
        purchaseReturn.setCreateTime(now);
        purchaseReturn.setUpdateTime(now);
        return purchaseReturn;
    }

    private List<PurchaseReturnItem> buildItems(List<PurchaseItemDTO> dtos, Header header,
                                                LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        Map<Long, PurchaseInItem> inItems = new HashMap<>();
        if (header.sourceIn != null) {
            for (PurchaseInItem inItem : inItemMapper.selectByInId(header.sourceIn.getId())) {
                inItems.put(inItem.getId(), inItem);
            }
        }
        BigDecimal defaultRate = header.supplier == null || header.supplier.getTaxRate() == null
                ? ZERO : header.supplier.getTaxRate();

        List<PurchaseReturnItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (PurchaseItemDTO dto : dtos) {
            PurchaseSkuResolver.SkuSnapshot sku = skuResolver.resolve(dto.getSkuId(), dto.getUnitId());
            PurchaseInItem inItem = null;
            if (header.sourceIn != null) {
                inItem = inItems.get(dto.getSourceItemId());
                if (inItem == null) {
                    throw badRequest(sku.productName() + " 不是原采购入库单的明细");
                }
                if (!inItem.getSkuId().equals(sku.skuId())) {
                    throw badRequest(sku.productName() + " 与原入库明细商品不一致");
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

            PurchaseReturnItem item = new PurchaseReturnItem();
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
            item.setInItemId(inItem == null ? null : inItem.getId());
            item.setRemark(trimToNull(dto.getRemark()));
            item.setCreateTime(now);
            items.add(item);
        }
        return items;
    }

    private StockChangeCmd buildStockCmd(PurchaseReturn bill, PurchaseReturnItem item, Long depotId,
                                         String bizType, LocalDateTime now, Long operator) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setBizType(bizType);
        cmd.setDepotId(depotId);
        cmd.setProductId(item.getProductId());
        cmd.setSkuId(item.getSkuId());
        cmd.setProductName(item.getProductName());
        cmd.setUnitPrice(item.getPrice());
        cmd.setAmount(item.getAmount());
        cmd.setBizId(bill.getId());
        cmd.setBizNo(bill.getReturnNo());
        cmd.setBizTime(bill.getBizDate());
        cmd.setRemark(item.getRemark() == null ? bill.getRemark() : item.getRemark());
        cmd.setNow(now);
        cmd.setOperator(operator);
        return cmd;
    }

    /** 按原入库成本结转；无原单时交给 StockService 用当前均价 */
    private void applySourceCost(StockChangeCmd cmd, PurchaseReturnItem item) {
        if (item.getInItemId() == null) {
            return;
        }
        PurchaseInItem inItem = inItemMapper.selectById(item.getInItemId());
        if (inItem == null || inItem.getCostAmount() == null
                || zeroIfNull(inItem.getBaseQty()) <= 0) {
            return;
        }
        BigDecimal costAmount = scale6(inItem.getCostAmount()
                .multiply(BigDecimal.valueOf(zeroIfNull(item.getBaseQty())))
                .divide(BigDecimal.valueOf(zeroIfNull(inItem.getBaseQty())), 8, RoundingMode.HALF_UP));
        cmd.setCostPrice(inItem.getCostPrice());
        cmd.setCostAmount(costAmount);
    }

    private void insertItems(Long returnId, List<PurchaseReturnItem> items) {
        for (PurchaseReturnItem item : items) {
            item.setReturnId(returnId);
        }
        returnItemMapper.batchInsert(items);
    }

    private PurchaseReturn getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        PurchaseReturn existing = returnMapper.selectById(id);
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
        return new BusinessException(HttpStatus.NOT_FOUND, "采购退货单不存在");
    }

    /** 表头解析结果：来源入库单与供应商二选一。 */
    private static final class Header {
        private final PurchaseIn sourceIn;
        private final Supplier supplier;
        private final Long depotId;

        private Header(PurchaseIn sourceIn, Supplier supplier, Long depotId) {
            this.sourceIn = sourceIn;
            this.supplier = supplier;
            this.depotId = depotId;
        }
    }
}

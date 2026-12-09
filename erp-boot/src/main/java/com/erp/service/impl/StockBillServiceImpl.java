package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.StockBillItemDTO;
import com.erp.dto.StockBillQueryDTO;
import com.erp.dto.StockBillSaveDTO;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.ProductUnit;
import com.erp.entity.SaleOrder;
import com.erp.entity.StockBill;
import com.erp.entity.StockBillItem;
import com.erp.entity.RetailStock;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuAttributeRelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.ProductSkuUnitMapper;
import com.erp.mapper.ProductUnitMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.mapper.StockBillItemMapper;
import com.erp.mapper.StockBillMapper;
import com.erp.mapper.StockMapper;
import com.erp.service.DepotService;
import com.erp.service.StockBillService;
import com.erp.service.StockService;
import com.erp.vo.DepotVO;
import com.erp.vo.ProductSkuAttributeVO;
import com.erp.vo.ProductSkuUnitVO;
import com.erp.vo.StockBillDetailVO;
import com.erp.vo.StockBillItemVO;
import com.erp.vo.StockBillListVO;
import com.erp.vo.StockChangeResult;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** 库存单据实现：入库、出库、调拨、盘点、销售出库统一走 StockService。 */
@Service
public class StockBillServiceImpl implements StockBillService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final String TYPE_PURCHASE_IN = "PURCHASE_IN";
    private static final String TYPE_OTHER_IN = "OTHER_IN";
    private static final String TYPE_OTHER_OUT = "OTHER_OUT";
    private static final String TYPE_TRANSFER = "TRANSFER";
    private static final String TYPE_CHECK = "CHECK";
    private static final String TYPE_SALES_OUT = "SALES_OUT";
    private static final String SOURCE_SALES_ORDER = "SALES_ORDER";
    private static final Set<String> ALLOWED_TYPES = Set.of(
            TYPE_PURCHASE_IN, TYPE_OTHER_IN, TYPE_OTHER_OUT,
            TYPE_TRANSFER, TYPE_CHECK, TYPE_SALES_OUT);
    private static final Set<String> INBOUND_TYPES = Set.of(TYPE_PURCHASE_IN, TYPE_OTHER_IN);
    private static final Set<String> STATUSES = Set.of("0", "1", "2");

    private static final String SEQ_STOCK_IN = "STOCK_IN";
    private static final String SEQ_STOCK_OUT = "STOCK_OUT";
    private static final String SEQ_STOCK_TRANSFER = "STOCK_TRANSFER";
    private static final String SEQ_STOCK_CHECK = "STOCK_CHECK";
    private static final String PREFIX_IN = "RK";
    private static final String PREFIX_OUT = "CK";
    private static final String PREFIX_TRANSFER = "DB";
    private static final String PREFIX_CHECK = "PD";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Resource
    private StockBillMapper stockBillMapper;
    @Resource
    private StockBillItemMapper stockBillItemMapper;
    @Resource
    private StockService stockService;
    @Resource
    private DepotService depotService;
    @Resource
    private ProductMapper productMapper;
    @Resource
    private ProductSkuMapper productSkuMapper;
    @Resource
    private ProductSkuUnitMapper productSkuUnitMapper;
    @Resource
    private ProductUnitMapper productUnitMapper;
    @Resource
    private ProductSkuAttributeRelMapper productSkuAttributeRelMapper;
    @Resource
    private StockMapper stockMapper;
    @Resource
    private SaleOrderMapper saleOrderMapper;

    @Override
    public PageResult<StockBillListVO> page(StockBillQueryDTO query) {
        StockBillQueryDTO q = query == null ? new StockBillQueryDTO() : query;
        q.setBillType(normalizeType(q.getBillType()));
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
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

        long total = stockBillMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<StockBillListVO> records = stockBillMapper.selectPage(
                q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public StockBillDetailVO detail(Long id) {
        StockBill bill = getExisting(id);
        StockBillDetailVO vo = new StockBillDetailVO();
        vo.setId(bill.getId());
        vo.setBillNo(bill.getBillNo());
        vo.setBillType(bill.getBillType());
        vo.setBizDate(bill.getBizDate());
        vo.setDepotId(bill.getDepotId());
        vo.setDepotName(depotNameOrNull(bill.getDepotId()));
        vo.setToDepotId(bill.getToDepotId());
        if (bill.getToDepotId() != null) {
            vo.setToDepotName(depotNameOrNull(bill.getToDepotId()));
        }
        vo.setPartnerName(bill.getPartnerName());
        vo.setTotalQty(bill.getTotalQty());
        vo.setTotalAmount(bill.getTotalAmount());
        vo.setTotalCostAmount(bill.getTotalCostAmount());
        vo.setStatus(bill.getStatus());
        vo.setAuditBy(bill.getAuditBy());
        vo.setAuditTime(bill.getAuditTime());
        vo.setSourceType(bill.getSourceType());
        vo.setSourceId(bill.getSourceId());
        vo.setSourceNo(bill.getSourceNo());
        vo.setRemark(bill.getRemark());
        vo.setClientRequestId(bill.getClientRequestId());
        vo.setCreateTime(bill.getCreateTime());
        vo.setItems(stockBillItemMapper.selectByBillId(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(StockBillSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            StockBill existing = stockBillMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        String billType = normalizeType(dto.getBillType());
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        Long depotId = depotService.resolveDepotId(dto.getDepotId());
        Long toDepotId = resolveToDepotId(billType, dto.getToDepotId(), depotId);
        validateSalesOutSource(billType, dto.getSourceType(), dto.getSourceId());
        LocalDateTime now = LocalDateTime.now();
        List<StockBillItem> items = buildItems(dto.getItems(), billType, depotId, now);

        StockBill bill = new StockBill();
        bill.setBillNo(nextBillNo(billType, now));
        bill.setBillType(billType);
        bill.setBizDate(dto.getBizDate());
        bill.setDepotId(depotId);
        bill.setToDepotId(toDepotId);
        bill.setSourceType(trimToNull(dto.getSourceType()));
        bill.setSourceId(dto.getSourceId());
        bill.setSourceNo(trimToNull(dto.getSourceNo()));
        bill.setPartnerName(trimToNull(dto.getPartnerName()));
        bill.setTotalQty(sumBaseQty(items));
        bill.setTotalAmount(sumAmount(items));
        bill.setTotalCostAmount(ZERO);
        bill.setStatus("0");
        bill.setRemark(trimToNull(dto.getRemark()));
        bill.setClientRequestId(requestId);
        bill.setCreatedBy(currentUserId());
        bill.setUpdatedBy(currentUserId());
        bill.setCreateTime(now);
        bill.setUpdateTime(now);

        try {
            stockBillMapper.insert(bill);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                StockBill existing = stockBillMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }

        for (StockBillItem item : items) {
            item.setBillId(bill.getId());
        }
        stockBillItemMapper.batchInsert(items);
        return bill.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StockBillSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        StockBill existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿单据可以修改");
        }
        String billType = normalizeType(dto.getBillType());
        if (!billType.equals(existing.getBillType())) {
            throw badRequest("单据类型不能修改");
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        Long depotId = dto.getDepotId() == null
                ? existing.getDepotId() : depotService.resolveDepotId(dto.getDepotId());
        Long toDepotId = resolveToDepotId(billType,
                dto.getToDepotId() == null ? existing.getToDepotId() : dto.getToDepotId(), depotId);
        validateSalesOutSource(billType,
                dto.getSourceType() == null ? existing.getSourceType() : dto.getSourceType(),
                dto.getSourceId() == null ? existing.getSourceId() : dto.getSourceId());
        LocalDateTime now = LocalDateTime.now();
        List<StockBillItem> items = buildItems(dto.getItems(), billType, depotId, now);

        StockBill bill = new StockBill();
        bill.setId(id);
        bill.setBillType(billType);
        bill.setBizDate(dto.getBizDate());
        bill.setDepotId(depotId);
        bill.setToDepotId(toDepotId);
        bill.setSourceType(trimToNull(dto.getSourceType() == null
                ? existing.getSourceType() : dto.getSourceType()));
        bill.setSourceId(dto.getSourceId() == null ? existing.getSourceId() : dto.getSourceId());
        bill.setSourceNo(trimToNull(dto.getSourceNo() == null
                ? existing.getSourceNo() : dto.getSourceNo()));
        bill.setPartnerName(trimToNull(dto.getPartnerName()));
        bill.setTotalQty(sumBaseQty(items));
        bill.setTotalAmount(sumAmount(items));
        bill.setRemark(trimToNull(dto.getRemark()));
        bill.setUpdatedBy(currentUserId());
        bill.setUpdateTime(now);

        if (stockBillMapper.update(bill) == 0) {
            throw conflict("单据已审核或已作废，请刷新后重试");
        }
        stockBillItemMapper.physicalDeleteByBillId(id);
        for (StockBillItem item : items) {
            item.setBillId(id);
        }
        stockBillItemMapper.batchInsert(items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        StockBill existing = getExisting(id);
        if (!"0".equals(existing.getStatus()) && !"2".equals(existing.getStatus())) {
            throw badRequest("只有草稿或已作废单据可以删除");
        }
        LocalDateTime now = LocalDateTime.now();
        String token = UUID.randomUUID().toString().replace("-", "");
        if (stockBillMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        stockBillItemMapper.physicalDeleteByBillId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        StockBill bill = stockBillMapper.selectByIdForUpdate(id);
        if (bill == null) {
            throw notFound();
        }
        if (!"0".equals(bill.getStatus())) {
            throw badRequest("只有草稿单据可以审核");
        }
        List<StockBillItem> items = stockBillItemMapper.selectEntitiesByBillId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();

        // 按 skuId 升序处理，避免多行单据并发审核时交叉等待
        List<StockBillItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(StockBillItem::getSkuId));

        BigDecimal totalCost;
        switch (bill.getBillType()) {
            case TYPE_TRANSFER -> totalCost = auditTransfer(bill, sorted, now);
            case TYPE_CHECK -> totalCost = auditCheck(bill, sorted, depotId, now);
            case TYPE_SALES_OUT -> totalCost = auditSalesOut(bill, sorted, depotId, now);
            case TYPE_OTHER_OUT -> totalCost = auditOutbound(bill, sorted, depotId, now);
            default -> totalCost = auditInbound(bill, sorted, depotId, now);
        }

        if (stockBillMapper.audit(id, scale6(totalCost), currentUserId(), now,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        if (TYPE_SALES_OUT.equals(bill.getBillType())) {
            recomputeOutStatus(bill.getSourceId());
        }
    }

    private BigDecimal auditInbound(StockBill bill, List<StockBillItem> items,
                                    Long depotId, LocalDateTime now) {
        BigDecimal totalCost = ZERO;
        for (StockBillItem item : items) {
            StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, bill.getBillType(), now);
            cmd.setCostAmount(scale6(item.getAmount()));
            StockChangeResult result = stockService.increase(cmd);
            totalCost = fillAndSum(result, item);
        }
        return totalCost;
    }

    private BigDecimal auditOutbound(StockBill bill, List<StockBillItem> items,
                                     Long depotId, LocalDateTime now) {
        return auditSalesOut(bill, items, depotId, TYPE_OTHER_OUT, now);
    }

    private BigDecimal auditSalesOut(StockBill bill, List<StockBillItem> items,
                                     Long depotId, LocalDateTime now) {
        return auditSalesOut(bill, items, depotId, TYPE_SALES_OUT, now);
    }

    private BigDecimal auditSalesOut(StockBill bill, List<StockBillItem> items,
                                     Long depotId, String bizType, LocalDateTime now) {
        BigDecimal totalCost = ZERO;
        for (StockBillItem item : items) {
            StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, bizType, now);
            cmd.setShortageMessage("库存不足，无法审核");
            StockChangeResult result = stockService.decrease(cmd);
            totalCost = totalCost.add(fillAndSum(result, item));
        }
        return totalCost;
    }

    private BigDecimal auditTransfer(StockBill bill, List<StockBillItem> items,
                                     LocalDateTime now) {
        Long fromDepot = depotService.resolveDepotId(bill.getDepotId());
        Long toDepot = resolveToDepotId(TYPE_TRANSFER, bill.getToDepotId(), fromDepot);
        BigDecimal totalCost = ZERO;
        for (StockBillItem item : items) {
            StockChangeCmd outCmd = buildChangeCmd(bill, item, fromDepot, "TRANSFER_OUT", now);
            outCmd.setShortageMessage("库存不足，无法审核");
            StockChangeResult outResult = stockService.decrease(outCmd);

            StockChangeCmd inCmd = buildChangeCmd(bill, item, toDepot, "TRANSFER_IN", now);
            inCmd.setCostAmount(outResult.getCostAmount());
            inCmd.setCostPrice(outResult.getCostPrice());
            stockService.increase(inCmd);

            totalCost = totalCost.add(fillAndSum(outResult, item));
        }
        return totalCost;
    }

    private BigDecimal auditCheck(StockBill bill, List<StockBillItem> items,
                                  Long depotId, LocalDateTime now) {
        BigDecimal totalCost = ZERO;
        for (StockBillItem item : items) {
            if (item.getActualQty() == null) {
                continue;
            }
            RetailStock current = stockMapper.selectByDepotAndSku(depotId, item.getSkuId());
            long currentQty = current == null ? 0L : zeroIfNull(current.getQty());
            BigDecimal avgCost = current == null ? ZERO : zeroIfNull(current.getAvgCost());
            long diff = zeroIfNull(item.getBaseQty()) - currentQty;
            BigDecimal costPrice = scale4(avgCost);
            BigDecimal signedCost = ZERO;

            if (diff > 0) {
                if (avgCost.signum() == 0) {
                    Product product = productMapper.selectById(item.getProductId());
                    costPrice = scale4(product == null || product.getCostPrice() == null
                            ? ZERO : product.getCostPrice());
                }
                StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, "CHECK", now);
                cmd.setBaseQty(diff);
                cmd.setUnitPrice(costPrice);
                if (costPrice.signum() == 0) {
                    cmd.setRemark("盘盈按 0 成本入账，均价为 0");
                }
                StockChangeResult result = stockService.increase(cmd);
                signedCost = scale6(result.getCostAmount());
            } else if (diff < 0) {
                StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, "CHECK", now);
                cmd.setBaseQty(-diff);
                cmd.setCostAmount(scale6(BigDecimal.valueOf(-diff).multiply(avgCost)));
                cmd.setShortageMessage("库存不足，无法审核");
                StockChangeResult result = stockService.decrease(cmd);
                signedCost = scale6(result.getCostAmount()).negate();
            }
            stockBillItemMapper.updateCheckResult(item.getId(), diff, costPrice, signedCost);
            totalCost = totalCost.add(signedCost);
        }
        return totalCost;
    }

    private BigDecimal fillAndSum(StockChangeResult result, StockBillItem item) {
        BigDecimal costAmount = scale6(result.getCostAmount());
        stockBillItemMapper.updateCost(item.getId(), scale4(result.getCostPrice()), costAmount);
        return costAmount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        StockBill bill = stockBillMapper.selectByIdForUpdate(id);
        if (bill == null || !"1".equals(bill.getStatus())) {
            throw badRequest("只有已审核单据可以反审核");
        }
        List<StockBillItem> items = stockBillItemMapper.selectEntitiesByBillId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        Long depotId = depotService.resolveDepotId(bill.getDepotId());
        LocalDateTime now = LocalDateTime.now();

        List<StockBillItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(StockBillItem::getSkuId));

        switch (bill.getBillType()) {
            case TYPE_TRANSFER -> unauditTransfer(bill, sorted, now);
            case TYPE_CHECK -> unauditCheck(bill, sorted, depotId, now);
            case TYPE_SALES_OUT -> unauditSalesOut(bill, sorted, depotId,
                    "SALES_OUT_REVERSE", now);
            case TYPE_OTHER_OUT -> unauditSalesOut(bill, sorted, depotId,
                    "OTHER_OUT_REVERSE", now);
            default -> unauditInbound(bill, sorted, depotId, now);
        }

        if (stockBillMapper.unaudit(id, currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        if (TYPE_SALES_OUT.equals(bill.getBillType())) {
            recomputeOutStatus(bill.getSourceId());
        }
    }

    private void unauditInbound(StockBill bill, List<StockBillItem> items,
                                Long depotId, LocalDateTime now) {
        for (StockBillItem item : items) {
            StockChangeCmd cmd = buildChangeCmd(bill, item, depotId,
                    TYPE_PURCHASE_IN.equals(bill.getBillType())
                            ? "PURCHASE_IN_REVERSE" : "OTHER_IN_REVERSE", now);
            reverseCost(cmd, item);
            cmd.setShortageMessage("库存不足，无法反审核");
            stockService.decrease(cmd);
        }
    }

    private void unauditSalesOut(StockBill bill, List<StockBillItem> items,
                                 Long depotId, String bizType, LocalDateTime now) {
        for (StockBillItem item : items) {
            StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, bizType, now);
            reverseCost(cmd, item);
            stockService.increase(cmd);
        }
    }

    private void unauditTransfer(StockBill bill, List<StockBillItem> items,
                                 LocalDateTime now) {
        Long fromDepot = depotService.resolveDepotId(bill.getDepotId());
        Long toDepot = resolveToDepotId(TYPE_TRANSFER, bill.getToDepotId(), fromDepot);
        for (StockBillItem item : items) {
            // 先冲调入仓，再回补调出仓，成本取原单快照保证金额精确对冲
            StockChangeCmd backCmd = buildChangeCmd(bill, item, toDepot,
                    "TRANSFER_IN_REVERSE", now);
            reverseCost(backCmd, item);
            backCmd.setShortageMessage("库存不足，无法反审核");
            stockService.decrease(backCmd);

            StockChangeCmd restoreCmd = buildChangeCmd(bill, item, fromDepot,
                    "TRANSFER_OUT_REVERSE", now);
            reverseCost(restoreCmd, item);
            stockService.increase(restoreCmd);
        }
    }

    private void unauditCheck(StockBill bill, List<StockBillItem> items,
                              Long depotId, LocalDateTime now) {
        for (StockBillItem item : items) {
            if (item.getDiffQty() == null || item.getDiffQty() == 0) {
                continue;
            }
            StockChangeCmd cmd = buildChangeCmd(bill, item, depotId, "CHECK_REVERSE", now);
            BigDecimal costAmount = item.getCostAmount() == null
                    ? ZERO : item.getCostAmount().abs();
            cmd.setCostAmount(scale6(costAmount));
            if (item.getDiffQty() > 0) {
                // 原盘盈：冲回多出的数量
                cmd.setBaseQty(item.getDiffQty());
                cmd.setShortageMessage("库存不足，无法反审核");
                stockService.decrease(cmd);
            } else {
                // 原盘亏：补回盘亏的数量
                cmd.setBaseQty(-item.getDiffQty());
                stockService.increase(cmd);
            }
        }
    }

    private void reverseCost(StockChangeCmd cmd, StockBillItem item) {
        cmd.setCostPrice(item.getCostPrice());
        cmd.setCostAmount(scale6(item.getCostAmount() == null
                ? ZERO : item.getCostAmount()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        StockBill existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿单据可以作废");
        }
        if (stockBillMapper.voidBill(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    private StockChangeCmd buildChangeCmd(StockBill bill, StockBillItem item,
                                          Long depotId, String bizType, LocalDateTime now) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setBizType(bizType);
        cmd.setDepotId(depotId);
        cmd.setProductId(item.getProductId());
        cmd.setSkuId(item.getSkuId());
        cmd.setProductName(item.getProductName());
        cmd.setBaseQty(item.getBaseQty());
        cmd.setAmount(item.getAmount());
        cmd.setBizId(bill.getId());
        cmd.setBizNo(bill.getBillNo());
        cmd.setBizTime(bill.getBizDate());
        cmd.setRemark(item.getRemark() == null ? bill.getRemark() : item.getRemark());
        cmd.setNow(now);
        cmd.setOperator(currentUserId());
        return cmd;
    }

    private List<StockBillItem> buildItems(List<StockBillItemDTO> dtos, String billType,
                                           Long depotId, LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        boolean check = TYPE_CHECK.equals(billType);
        List<StockBillItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (StockBillItemDTO dto : dtos) {
            if (dto.getSkuId() == null) {
                throw badRequest("商品不能为空");
            }
            ProductSku sku = productSkuMapper.selectById(dto.getSkuId());
            if (sku == null) {
                throw badRequest("商品不存在或已删除");
            }
            if (Boolean.FALSE.equals(sku.getEnabled())) {
                throw badRequest("SKU 已停用：" + sku.getSkuCode());
            }
            Product product = productMapper.selectById(sku.getProductId());
            if (product == null) {
                throw badRequest("商品不存在或已删除");
            }
            if (!"1".equals(product.getStatus())) {
                throw badRequest("商品 " + product.getName() + " 已停售");
            }
            if (dto.getUnitId() == null) {
                throw badRequest("单位不能为空");
            }
            UnitInfo unit = resolveUnit(product, sku, dto.getUnitId());

            BigDecimal qty = toBigDecimal(dto.getQty());
            if (check) {
                if (dto.getActualQty() == null) {
                    // 盘点到商品允许不录入实盘数量，审核时跳过该行
                    continue;
                }
                if (dto.getActualQty() < 0) {
                    throw badRequest(product.getName() + " 实盘数量不能为负");
                }
                qty = BigDecimal.valueOf(dto.getActualQty());
            } else if (qty.signum() <= 0) {
                throw badRequest(product.getName() + " 数量必须大于 0");
            }

            BigDecimal price = check ? ZERO : (dto.getPrice() == null ? ZERO : dto.getPrice());
            if (price.signum() < 0) {
                throw badRequest(product.getName() + " 单价不能为负");
            }
            price = scale6(price);

            StockBillItem item = new StockBillItem();
            item.setLineNo(lineNo++);
            item.setProductId(product.getId());
            item.setSkuId(sku.getId());
            item.setSkuCode(sku.getSkuCode());
            item.setBarCode(sku.getBarCode());
            item.setProductName(product.getName());
            item.setSpecText(buildSpecText(sku.getId()));
            item.setUnitId(dto.getUnitId());
            item.setUnitName(unit.name);
            item.setRatio(unit.ratio.intValueExact());
            item.setQty(qty.longValueExact());
            item.setBaseQty(qty.multiply(unit.ratio).longValueExact());
            item.setPrice(price);
            item.setAmount(scale6(qty.multiply(price)));
            item.setCostAmount(ZERO);
            if (check) {
                RetailStock stock = stockMapper.selectByDepotAndSku(depotId, sku.getId());
                BigDecimal bookQty = stock == null ? ZERO : toBigDecimal(stock.getQty());
                item.setBookQty(bookQty.longValueExact());
                item.setActualQty(qty.longValueExact());
                item.setDiffQty(item.getBaseQty() - bookQty.longValueExact());
            }
            item.setRemark(trimToNull(dto.getRemark()));
            item.setCreateTime(now);
            items.add(item);
        }
        if (items.isEmpty()) {
            throw badRequest(check ? "请添加盘点商品" : "请添加商品");
        }
        return items;
    }

    private UnitInfo resolveUnit(Product product, ProductSku sku, Long unitId) {
        List<ProductSkuUnitVO> units = productSkuUnitMapper.selectBySkuId(sku.getId());
        for (ProductSkuUnitVO unit : units) {
            if (Objects.equals(unit.getUnitId(), unitId)) {
                BigDecimal ratio = toRatio(unit.getRatio());
                if (ratio.signum() <= 0) {
                    throw badRequest("单位换算比例无效：" + unit.getUnitName());
                }
                return new UnitInfo(unit.getUnitName(), ratio);
            }
        }
        if (Objects.equals(product.getUnitId(), unitId)) {
            ProductUnit unit = productUnitMapper.selectById(unitId);
            if (unit == null) {
                throw badRequest("单位不存在或已删除");
            }
            BigDecimal ratio = toRatio(unit.getRatio());
            if (ratio.signum() <= 0) {
                throw badRequest("单位换算比例无效：" + unit.getName());
            }
            return new UnitInfo(unit.getName(), ratio);
        }
        throw badRequest("商品 " + product.getName() + " 不支持该单位");
    }

    private String nextBillNo(String billType, LocalDateTime now) {
        String bizType = switch (billType) {
            case TYPE_TRANSFER -> SEQ_STOCK_TRANSFER;
            case TYPE_CHECK -> SEQ_STOCK_CHECK;
            case TYPE_PURCHASE_IN, TYPE_OTHER_IN -> SEQ_STOCK_IN;
            default -> SEQ_STOCK_OUT;
        };
        String prefix = switch (billType) {
            case TYPE_TRANSFER -> PREFIX_TRANSFER;
            case TYPE_CHECK -> PREFIX_CHECK;
            case TYPE_PURCHASE_IN, TYPE_OTHER_IN -> PREFIX_IN;
            default -> PREFIX_OUT;
        };
        stockBillMapper.increaseSequence(bizType, now);
        Long sequence = stockBillMapper.selectSequence(bizType);
        if (sequence == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "单据号生成失败");
        }
        return prefix + DATE_FORMAT.format(now) + String.format("%06d", sequence);
    }

    private String normalizeType(String billType) {
        if (billType == null || billType.isBlank()) {
            throw badRequest("单据类型不能为空");
        }
        String type = billType.trim().toUpperCase(Locale.ROOT);
        if (ALLOWED_TYPES.contains(type)) {
            return type;
        }
        throw badRequest("单据类型只能是 PURCHASE_IN / OTHER_IN / OTHER_OUT / TRANSFER / CHECK / SALES_OUT");
    }

    private Long resolveToDepotId(String billType, Long toDepotId, Long fromDepotId) {
        if (!TYPE_TRANSFER.equals(billType)) {
            return null;
        }
        if (toDepotId == null || toDepotId == 0) {
            throw badRequest("调入仓不能为空");
        }
        Long resolved = depotService.resolveDepotId(toDepotId);
        if (Objects.equals(resolved, fromDepotId)) {
            throw badRequest("调出仓与调入仓不能相同");
        }
        return resolved;
    }

    private void validateSalesOutSource(String billType, String sourceType, Long sourceId) {
        if (!TYPE_SALES_OUT.equals(billType)) {
            return;
        }
        if (!SOURCE_SALES_ORDER.equals(sourceType) || sourceId == null) {
            throw badRequest("销售出库单必须关联销售订单");
        }
        SaleOrder order = saleOrderMapper.selectById(sourceId);
        if (order == null) {
            throw badRequest("销售订单不存在");
        }
        if (!"1".equals(order.getStatus())) {
            throw badRequest("销售订单未审核，无法出库");
        }
    }

    private void recomputeOutStatus(Long sourceId) {
        if (sourceId == null) {
            return;
        }
        SaleOrder order = saleOrderMapper.selectById(sourceId);
        if (order == null) {
            return;
        }
        Long outQty = zeroIfNull(stockBillItemMapper.sumOutQtyBySource(sourceId));
        Long totalQty = zeroIfNull(order.getTotalQty());
        String outStatus = totalQty == 0 || outQty < totalQty ? "3" : "2";
        if (outQty == 0) {
            outStatus = "0";
        }
        saleOrderMapper.updateOutStatus(sourceId, outStatus);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal toBigDecimal(Long value) {
        return value == null ? ZERO : BigDecimal.valueOf(value);
    }

    private BigDecimal toRatio(Integer value) {
        return value == null ? BigDecimal.ONE : BigDecimal.valueOf(value);
    }

    private String depotNameOrNull(Long depotId) {
        if (depotId == null) {
            return null;
        }
        try {
            DepotVO depot = depotService.detail(depotId);
            return depot == null ? null : depot.getDepotName();
        } catch (BusinessException ex) {
            // 历史单据引用的仓库可能已删除，详情展示不因此中断
            return null;
        }
    }

    private Long sumBaseQty(List<StockBillItem> items) {
        long total = 0L;
        for (StockBillItem item : items) {
            total += zeroIfNull(item.getBaseQty());
        }
        return total;
    }

    private BigDecimal sumAmount(List<StockBillItem> items) {
        BigDecimal total = ZERO;
        for (StockBillItem item : items) {
            total = total.add(item.getAmount());
        }
        return scale6(total);
    }

    private StockBill getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        StockBill bill = stockBillMapper.selectById(id);
        if (bill == null) {
            throw notFound();
        }
        return bill;
    }

    private String buildSpecText(Long skuId) {
        List<ProductSkuAttributeVO> attributes = productSkuAttributeRelMapper.selectBySkuId(skuId);
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }
        String text = attributes.stream()
                .map(ProductSkuAttributeVO::getValueName)
                .filter(Objects::nonNull)
                .reduce((a, b) -> a + "/" + b)
                .orElse("");
        return text.isEmpty() ? null : text;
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

    private BigDecimal scale4(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal scale6(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "单据不存在");
    }

    /** 单位换算信息，仅在构建明细时使用。 */
    private record UnitInfo(String name, BigDecimal ratio) {
    }
}

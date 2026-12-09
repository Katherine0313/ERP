package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SaleReturnFeeDTO;
import com.erp.dto.SaleReturnItemDTO;
import com.erp.dto.SaleReturnQueryDTO;
import com.erp.dto.SaleReturnSaveDTO;
import com.erp.entity.SaleOrder;
import com.erp.entity.SaleReturn;
import com.erp.entity.SaleReturnFee;
import com.erp.entity.SaleReturnItem;
import com.erp.mapper.SaleOrderItemMapper;
import com.erp.mapper.SaleOrderFeeMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.mapper.SaleReturnFeeMapper;
import com.erp.mapper.SaleReturnItemMapper;
import com.erp.mapper.SaleReturnMapper;
import com.erp.service.FinanceReceivableService;
import com.erp.service.SaleReturnService;
import com.erp.vo.SaleOrderFeeVO;
import com.erp.vo.SaleOrderItemVO;
import com.erp.vo.SaleReturnAvailableItemVO;
import com.erp.vo.SaleReturnDetailVO;
import com.erp.vo.SaleReturnItemVO;
import com.erp.vo.SaleReturnListVO;
import com.erp.vo.SaleReturnSourceQtyVO;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SaleReturnServiceImpl implements SaleReturnService {

    private static final String BIZ_TYPE = "sales_return";
    private static final String PREFIX = "XSTH";
    private static final String TYPE_MANUAL = "MANUAL";
    private static final String TYPE_ECOMMERCE = "ECOMMERCE";
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Resource
    private SaleReturnMapper saleReturnMapper;
    @Resource
    private SaleReturnItemMapper saleReturnItemMapper;
    @Resource
    private SaleReturnFeeMapper saleReturnFeeMapper;
    @Resource
    private SaleOrderMapper saleOrderMapper;
    @Resource
    private SaleOrderItemMapper saleOrderItemMapper;
    @Resource
    private SaleOrderFeeMapper saleOrderFeeMapper;
    @Resource
    private FinanceReceivableService financeReceivableService;

    @Override
    public PageResult<SaleReturnListVO> page(SaleReturnQueryDTO query) {
        SaleReturnQueryDTO q = query == null ? new SaleReturnQueryDTO() : query;
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw badRequest("开始日期不能晚于结束日期");
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = saleReturnMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<SaleReturnListVO> records = saleReturnMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public SaleReturnDetailVO detail(Long id) {
        SaleReturn existing = getExisting(id);
        SaleReturnDetailVO vo = new SaleReturnDetailVO();
        BeanUtils.copyProperties(existing, vo);
        vo.setItems(saleReturnItemMapper.selectByReturnId(id));
        vo.setFees(saleReturnFeeMapper.selectByReturnId(id));
        return vo;
    }

    @Override
    public List<SaleReturnAvailableItemVO> availableItems(Long orderId) {
        if (orderId == null) {
            throw badRequest("源销售订单不能为空");
        }
        SaleOrder order = saleOrderMapper.selectById(orderId);
        if (order == null) {
            throw badRequest("源销售订单不存在或已删除");
        }
        if (!"1".equals(order.getStatus())) {
            throw badRequest("只有已审核的销售订单可以发起退货");
        }
        List<SaleOrderItemVO> sourceItems = saleOrderItemMapper.selectByOrderId(orderId);
        List<Long> ids = new ArrayList<>(sourceItems.size());
        for (SaleOrderItemVO item : sourceItems) {
            ids.add(item.getId());
        }
        Map<Long, BigDecimal> returned = returnedQty(orderId, ids);
        List<SaleReturnAvailableItemVO> result = new ArrayList<>(sourceItems.size());
        for (SaleOrderItemVO item : sourceItems) {
            BigDecimal already = returned.getOrDefault(item.getId(), BigDecimal.ZERO);
            SaleReturnAvailableItemVO vo = new SaleReturnAvailableItemVO();
            BeanUtils.copyProperties(item, vo);
            vo.setReturnedQty(already.longValueExact());
            vo.setAvailableQty(toBigDecimal(item.getQty()).subtract(already).max(BigDecimal.ZERO)
                    .longValueExact());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional
    public Long create(SaleReturnSaveDTO dto) {
        SaleOrder source = lockSourceOrder(dto.getSourceOrderId());
        LocalDateTime now = LocalDateTime.now();
        Prepared prepared = prepare(dto, source, TYPE_MANUAL, null, null, null, now);
        SaleReturn head = prepared.head;
        head.setReturnNo(nextReturnNo());
        head.setCreatedBy(currentUserId());
        head.setUpdatedBy(currentUserId());
        head.setCreateTime(now);
        head.setUpdateTime(now);
        saleReturnMapper.insert(head);
        insertDetails(head.getId(), prepared, now);
        return head.getId();
    }

    @Override
    @Transactional
    public Long createEcommerceDraft(Long sourceOrderId, String afterSaleNo, String refundNo,
                                     BigDecimal refundAmount, LocalDate bizDate,
                                     List<SaleReturnItemDTO> items) {
        SaleOrder source = lockSourceOrder(sourceOrderId);
        if (afterSaleNo == null || afterSaleNo.trim().isEmpty()) {
            throw badRequest("电商售后单号不能为空");
        }
        SaleReturnSaveDTO dto = new SaleReturnSaveDTO();
        dto.setSourceOrderId(sourceOrderId);
        dto.setBizDate(bizDate == null ? LocalDate.now() : bizDate);
        dto.setRemark("电商退款：" + afterSaleNo.trim());
        dto.setItems(items);
        LocalDateTime now = LocalDateTime.now();
        Prepared prepared = prepare(dto, source, TYPE_ECOMMERCE, afterSaleNo.trim(),
                refundNo, refundAmount, now);
        SaleReturn head = prepared.head;
        head.setReturnNo(nextReturnNo());
        head.setCreatedBy(currentUserId());
        head.setUpdatedBy(currentUserId());
        head.setCreateTime(now);
        head.setUpdateTime(now);
        saleReturnMapper.insert(head);
        insertDetails(head.getId(), prepared, now);
        return head.getId();
    }

    @Override
    @Transactional
    public void update(Long id, SaleReturnSaveDTO dto) {
        SaleReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以修改");
        }
        if (!existing.getSourceOrderId().equals(dto.getSourceOrderId())) {
            throw badRequest("退货单不允许更换源销售订单");
        }
        if (TYPE_ECOMMERCE.equals(existing.getSourceType())) {
            throw badRequest("电商退货草稿不支持修改，请删除后重新拉取");
        }
        SaleOrder source = lockSourceOrder(existing.getSourceOrderId());
        LocalDateTime now = LocalDateTime.now();
        Prepared prepared = prepare(dto, source, existing.getSourceType(),
                existing.getSourceRefundNo(), existing.getSourceRefundTradeNo(), null, now);
        SaleReturn head = prepared.head;
        head.setId(id);
        head.setReturnNo(existing.getReturnNo());
        head.setSourceRefundNo(existing.getSourceRefundNo());
        head.setSourceRefundTradeNo(existing.getSourceRefundTradeNo());
        head.setUpdatedBy(currentUserId());
        head.setUpdateTime(now);
        if (saleReturnMapper.update(head) == 0) {
            throw conflict("退货单已审核或已作废，请刷新后重试");
        }
        saleReturnItemMapper.deleteByReturnId(id);
        saleReturnFeeMapper.deleteByReturnId(id);
        insertDetails(id, prepared, now);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SaleReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        if (saleReturnMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("退货单状态已变更，请刷新后重试");
        }
        saleReturnItemMapper.markDeletedByReturnId(id, currentUserId(), now);
        saleReturnFeeMapper.deleteByReturnId(id);
    }

    @Override
    @Transactional
    public void audit(Long id) {
        SaleReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以审核");
        }
        SaleOrder source = lockSourceOrder(existing.getSourceOrderId());
        List<SaleReturnItemVO> items = saleReturnItemMapper.selectByReturnId(id);
        if (items.isEmpty()) {
            throw badRequest("退货明细不能为空");
        }
        verifyAvailableOnAudit(existing, source, items);
        LocalDateTime now = LocalDateTime.now();
        if (saleReturnMapper.updateStatus(id, "0", "1", currentUserId(), now,
                currentUserId(), now) == 0) {
            throw conflict("退货单状态已变更，请刷新后重试");
        }
        financeReceivableService.onSalesReturnAudit(getExisting(id));
    }

    @Override
    @Transactional
    public void voidBill(Long id) {
        SaleReturn existing = getExisting(id);
        if (!"1".equals(existing.getStatus())) {
            throw badRequest("只有已审核退货单可以作废");
        }
        LocalDateTime now = LocalDateTime.now();
        if (saleReturnMapper.updateStatus(id, "1", "2", existing.getAuditBy(),
                existing.getAuditTime(), currentUserId(), now) == 0) {
            throw conflict("退货单状态已变更，请刷新后重试");
        }
        financeReceivableService.onSalesReturnVoid(existing);
    }

    private void insertDetails(Long returnId, Prepared prepared, LocalDateTime now) {
        for (SaleReturnItem item : prepared.items) {
            item.setReturnId(returnId);
        }
        saleReturnItemMapper.batchInsert(prepared.items);
        if (!prepared.fees.isEmpty()) {
            for (SaleReturnFee fee : prepared.fees) {
                fee.setReturnId(returnId);
                fee.setCreateTime(now);
            }
            saleReturnFeeMapper.batchInsert(prepared.fees);
        }
    }

    /**
     * 校验并组装退货单：数量、价格、优惠分摊、费用退还、应退合计。
     * 调用方必须先锁定源订单。
     */
    private Prepared prepare(SaleReturnSaveDTO dto, SaleOrder source, String sourceType,
                             String afterSaleNo, String refundNo, BigDecimal ecommerceRefund,
                             LocalDateTime now) {
        List<SaleOrderItemVO> sourceItems = saleOrderItemMapper.selectByOrderId(source.getId());
        if (sourceItems.isEmpty()) {
            throw badRequest("源订单没有可退明细");
        }
        Map<Long, SaleOrderItemVO> sourceMap = new HashMap<>(sourceItems.size() * 2);
        for (SaleOrderItemVO item : sourceItems) {
            sourceMap.put(item.getId(), item);
        }

        Map<Long, BigDecimal> requested = new LinkedHashMap<>();
        Map<Long, String> remarks = new HashMap<>();
        Map<Long, BigDecimal> refundByItem = new HashMap<>();
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw badRequest("退货明细不能为空");
        }
        for (SaleReturnItemDTO itemDto : dto.getItems()) {
            if (itemDto.getSourceItemId() == null) {
                throw badRequest("源订单明细不能为空");
            }
            if (!sourceMap.containsKey(itemDto.getSourceItemId())) {
                throw badRequest("源订单明细不存在：" + itemDto.getSourceItemId());
            }
            BigDecimal qty = toBigDecimal(itemDto.getQty());
            if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest("退货数量必须大于0");
            }
            requested.merge(itemDto.getSourceItemId(), qty, BigDecimal::add);
            String remark = trimToNull(itemDto.getRemark());
            if (remark != null) {
                remarks.put(itemDto.getSourceItemId(), remark);
            }
            if (TYPE_ECOMMERCE.equals(sourceType)) {
                if (itemDto.getRefundAmount() == null) {
                    throw badRequest("电商售后明细缺少退款金额");
                }
                refundByItem.merge(itemDto.getSourceItemId(),
                        itemDto.getRefundAmount(), BigDecimal::add);
            }
        }

        Map<Long, BigDecimal> returned = returnedQty(source.getId(), new ArrayList<>(requested.keySet()));
        boolean fullReturn = true;
        for (SaleOrderItemVO src : sourceItems) {
            BigDecimal req = requested.getOrDefault(src.getId(), BigDecimal.ZERO);
            BigDecimal already = returned.getOrDefault(src.getId(), BigDecimal.ZERO);
            BigDecimal available = toBigDecimal(src.getQty()).subtract(already);
            if (req.compareTo(available) > 0) {
                throw badRequest("商品「" + safe(src.getProductName()) + "」可退数量不足，可退 "
                        + available.stripTrailingZeros().toPlainString());
            }
            if (already.add(req).compareTo(toBigDecimal(src.getQty())) < 0) {
                fullReturn = false;
            }
        }

        List<SaleReturnItem> items = new ArrayList<>(requested.size());
        long totalQty = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal taxAmountTotal = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        int lineNo = 1;
        for (Map.Entry<Long, BigDecimal> entry : requested.entrySet()) {
            SaleOrderItemVO src = sourceMap.get(entry.getKey());
            BigDecimal qty = entry.getValue().setScale(4, RoundingMode.HALF_UP);
            BigDecimal price = src.getPrice() == null ? BigDecimal.ZERO : src.getPrice();
            BigDecimal rate = src.getTaxRate() == null ? BigDecimal.ZERO : src.getTaxRate();
            BigDecimal amount = price.multiply(qty).setScale(6, RoundingMode.HALF_UP);
            BigDecimal tax = amount.multiply(rate).divide(HUNDRED, 6, RoundingMode.HALF_UP);
            BigDecimal taxTotal = amount.add(tax).setScale(6, RoundingMode.HALF_UP);
            BigDecimal baseQty = calcBaseQty(src, qty);

            SaleReturnItem item = new SaleReturnItem();
            item.setLineNo(lineNo++);
            item.setSourceItemId(src.getId());
            item.setProductId(src.getProductId());
            item.setSkuId(src.getSkuId());
            item.setUnitId(src.getUnitId());
            item.setUnitName(src.getUnitName());
            item.setProductName(src.getProductName());
            item.setSpecText(src.getSpecText());
            item.setQty(qty.longValueExact());
            item.setBaseQty(baseQty.longValueExact());
            item.setPrice(price.setScale(6, RoundingMode.HALF_UP));
            item.setAmount(amount);
            item.setTaxRate(rate.setScale(4, RoundingMode.HALF_UP));
            item.setIncludeTax(src.getIncludeTax() == null ? "0" : src.getIncludeTax());
            item.setTaxAmount(tax);
            item.setTaxTotalAmount(taxTotal);
            item.setSourceRefundAmount(TYPE_ECOMMERCE.equals(sourceType)
                    ? refundByItem.getOrDefault(src.getId(), BigDecimal.ZERO)
                            .setScale(6, RoundingMode.HALF_UP)
                    : null);
            item.setDiscountAmount(BigDecimal.ZERO);
            item.setRemark(remarks.get(src.getId()));
            item.setDeleteFlag("0");
            item.setCreatedBy(currentUserId());
            item.setUpdatedBy(currentUserId());
            item.setCreateTime(now);
            item.setUpdateTime(now);
            items.add(item);

            totalQty += qty.longValueExact();
            totalAmount = totalAmount.add(amount);
            taxAmountTotal = taxAmountTotal.add(tax);
            totalTaxAmount = totalTaxAmount.add(taxTotal);
        }
        totalAmount = totalAmount.setScale(6, RoundingMode.HALF_UP);
        taxAmountTotal = taxAmountTotal.setScale(6, RoundingMode.HALF_UP);
        totalTaxAmount = totalTaxAmount.setScale(6, RoundingMode.HALF_UP);

        BigDecimal discountAmount = BigDecimal.ZERO;
        if (!TYPE_ECOMMERCE.equals(sourceType)) {
            discountAmount = source.getDiscountAmount() == null
                    ? BigDecimal.ZERO : source.getDiscountAmount();
            if (discountAmount.compareTo(BigDecimal.ZERO) < 0) {
                discountAmount = BigDecimal.ZERO;
            }
            allocateDiscount(items, discountAmount, totalTaxAmount);
        }

        List<SaleReturnFee> fees = new ArrayList<>();
        BigDecimal feeTotal = BigDecimal.ZERO;
        if (!TYPE_ECOMMERCE.equals(sourceType)) {
            FeePlan plan = resolveFees(dto, source, BigDecimal.valueOf(totalQty), fullReturn, now);
            fees = plan.fees;
            feeTotal = plan.total;
        }

        BigDecimal finalAmount;
        if (TYPE_ECOMMERCE.equals(sourceType)) {
            if (ecommerceRefund == null) {
                throw badRequest("电商售后单退款金额不能为空");
            }
            finalAmount = ecommerceRefund.setScale(6, RoundingMode.HALF_UP);
            if (finalAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest("电商售后单退款金额不能为负数");
            }
            BigDecimal refundSum = BigDecimal.ZERO;
            for (BigDecimal value : refundByItem.values()) {
                refundSum = refundSum.add(value == null ? BigDecimal.ZERO : value);
            }
            if (refundSum.subtract(finalAmount).abs().compareTo(AMOUNT_TOLERANCE) > 0) {
                throw badRequest("售后明细退款合计与售后单退款金额不一致");
            }
        } else {
            finalAmount = totalTaxAmount.subtract(discountAmount).add(feeTotal)
                    .setScale(6, RoundingMode.HALF_UP);
            if (finalAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest("应退金额不能为负数");
            }
            if (fullReturn && source.getFinalAmount() != null
                    && finalAmount.subtract(source.getFinalAmount()).abs()
                            .compareTo(AMOUNT_TOLERANCE) > 0) {
                throw badRequest("整单退货应退金额与源订单应收金额不一致");
            }
        }

        SaleReturn head = new SaleReturn();
        head.setSourceOrderId(source.getId());
        head.setSourceOrderNo(source.getOrderNo());
        head.setSourceType(sourceType);
        head.setSourceRefundNo(afterSaleNo);
        head.setSourceRefundTradeNo(refundNo);
        head.setCustomerId(source.getCustomerId());
        head.setCustomerName(source.getCustomerName());
        head.setSalerId(source.getSalerId());
        head.setSalerName(source.getSalerName());
        head.setBizDate(dto.getBizDate() == null ? now : dto.getBizDate().atStartOfDay());
        head.setStatus("0");
        head.setTotalQty(totalQty);
        head.setTotalAmount(totalAmount);
        head.setTaxAmount(taxAmountTotal);
        head.setTotalTaxAmount(totalTaxAmount);
        head.setDiscountAmount(discountAmount);
        head.setFeeAmount(feeTotal);
        head.setFinalAmount(finalAmount);
        head.setRemark(trimToNull(dto.getRemark()));

        Prepared prepared = new Prepared();
        prepared.head = head;
        prepared.items = items;
        prepared.fees = fees;
        return prepared;
    }

    private FeePlan resolveFees(SaleReturnSaveDTO dto, SaleOrder source, BigDecimal returnQty,
                                boolean fullReturn, LocalDateTime now) {
        Map<String, BigDecimal> sourceFees = new HashMap<>();
        for (SaleOrderFeeVO fee : saleOrderFeeMapper.selectByOrderId(source.getId())) {
            if (fee.getFeeType() != null) {
                sourceFees.merge(fee.getFeeType().trim().toUpperCase(),
                        fee.getAmount() == null ? BigDecimal.ZERO : fee.getAmount(),
                        BigDecimal::add);
            }
        }

        Map<String, BigDecimal> chosen = new LinkedHashMap<>();
        if (dto.getFees() != null && !dto.getFees().isEmpty()) {
            for (SaleReturnFeeDTO feeDto : dto.getFees()) {
                if (feeDto == null || feeDto.getFeeType() == null) {
                    throw badRequest("费用类型不能为空");
                }
                String type = feeDto.getFeeType().trim().toUpperCase();
                if (!"FREIGHT".equals(type) && !"INSURANCE".equals(type)) {
                    throw badRequest("不支持的费用类型：" + feeDto.getFeeType());
                }
                BigDecimal amount = feeDto.getAmount();
                if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                    throw badRequest("费用金额不能为空或负数");
                }
                BigDecimal sourceAmount = sourceFees.getOrDefault(type, BigDecimal.ZERO);
                BigDecimal merged = chosen.merge(type, amount, BigDecimal::add);
                if (merged.compareTo(sourceAmount) > 0) {
                    throw badRequest("退还费用不能大于源订单同类型费用");
                }
            }
        } else {
            BigDecimal insurance = sourceFees.getOrDefault("INSURANCE", BigDecimal.ZERO);
            BigDecimal sourceQty = toBigDecimal(source.getTotalQty());
            if (insurance.compareTo(BigDecimal.ZERO) > 0
                    && sourceQty.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal amount = insurance.multiply(returnQty)
                        .divide(sourceQty, 6, RoundingMode.HALF_UP);
                if (amount.compareTo(BigDecimal.ZERO) > 0) {
                    chosen.put("INSURANCE", amount);
                }
            }
            BigDecimal freight = sourceFees.getOrDefault("FREIGHT", BigDecimal.ZERO);
            if (fullReturn && freight.compareTo(BigDecimal.ZERO) > 0) {
                chosen.put("FREIGHT", freight);
            }
        }

        FeePlan plan = new FeePlan();
        for (Map.Entry<String, BigDecimal> entry : chosen.entrySet()) {
            BigDecimal amount = entry.getValue().setScale(6, RoundingMode.HALF_UP);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            SaleReturnFee fee = new SaleReturnFee();
            fee.setFeeType(entry.getKey());
            fee.setAmount(amount);
            fee.setSource(null);
            fee.setCreateTime(now);
            plan.fees.add(fee);
            plan.total = plan.total.add(amount);
        }
        plan.total = plan.total.setScale(6, RoundingMode.HALF_UP);
        return plan;
    }

    /** 按明细价税合计占比分摊原单优惠，尾差落最后一行。 */
    private void allocateDiscount(List<SaleReturnItem> items, BigDecimal discount,
                                  BigDecimal totalTaxAmount) {
        if (discount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (totalTaxAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("源订单存在优惠但退货明细价税合计为0，无法分摊");
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            SaleReturnItem item = items.get(i);
            BigDecimal lineDiscount;
            if (i == items.size() - 1) {
                lineDiscount = discount.subtract(allocated);
            } else {
                lineDiscount = discount.multiply(item.getTaxTotalAmount())
                        .divide(totalTaxAmount, 6, RoundingMode.HALF_UP);
            }
            if (lineDiscount.compareTo(BigDecimal.ZERO) < 0) {
                lineDiscount = BigDecimal.ZERO;
            }
            lineDiscount = lineDiscount.setScale(6, RoundingMode.HALF_UP);
            item.setDiscountAmount(lineDiscount);
            allocated = allocated.add(lineDiscount);
        }
    }

    private void verifyAvailableOnAudit(SaleReturn existing, SaleOrder source,
                                        List<SaleReturnItemVO> items) {
        List<Long> ids = new ArrayList<>(items.size());
        Map<Long, BigDecimal> requested = new LinkedHashMap<>();
        for (SaleReturnItemVO item : items) {
            if (item.getSourceItemId() == null) {
                throw badRequest("退货明细缺少源订单明细");
            }
            ids.add(item.getSourceItemId());
            requested.merge(item.getSourceItemId(), toBigDecimal(item.getQty()), BigDecimal::add);
        }
        Map<Long, SaleOrderItemVO> sourceMap = new HashMap<>();
        for (SaleOrderItemVO item : saleOrderItemMapper.selectByOrderId(source.getId())) {
            sourceMap.put(item.getId(), item);
        }
        Map<Long, BigDecimal> returned = returnedQty(source.getId(), ids);
        boolean fullReturn = true;
        for (SaleOrderItemVO src : sourceMap.values()) {
            BigDecimal req = requested.getOrDefault(src.getId(), BigDecimal.ZERO);
            BigDecimal already = returned.getOrDefault(src.getId(), BigDecimal.ZERO);
            BigDecimal available = toBigDecimal(src.getQty()).subtract(already);
            if (req.compareTo(available) > 0) {
                throw badRequest("商品「" + safe(src.getProductName()) + "」可退数量不足，可退 "
                        + available.stripTrailingZeros().toPlainString());
            }
            if (already.add(req).compareTo(toBigDecimal(src.getQty())) < 0) {
                fullReturn = false;
            }
        }
        if (fullReturn && existing.getFinalAmount() != null && source.getFinalAmount() != null
                && existing.getFinalAmount().subtract(source.getFinalAmount()).abs()
                        .compareTo(AMOUNT_TOLERANCE) > 0) {
            throw badRequest("整单退货应退金额与源订单应收金额不一致");
        }
    }

    private Map<Long, BigDecimal> returnedQty(Long sourceOrderId, List<Long> sourceItemIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (sourceItemIds == null || sourceItemIds.isEmpty()) {
            return result;
        }
        List<SaleReturnSourceQtyVO> rows =
                saleReturnMapper.selectAuditedQtyBySourceItemIds(sourceOrderId, sourceItemIds);
        if (rows == null) {
            return result;
        }
        for (SaleReturnSourceQtyVO row : rows) {
            if (row.getSourceItemId() != null) {
                result.put(row.getSourceItemId(), toBigDecimal(row.getQty()));
            }
        }
        return result;
    }

    private BigDecimal calcBaseQty(SaleOrderItemVO src, BigDecimal qty) {
        BigDecimal srcQty = toBigDecimal(src.getQty());
        if (srcQty.compareTo(BigDecimal.ZERO) <= 0 || src.getBaseQty() == null) {
            return qty.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(src.getBaseQty()).multiply(qty)
                .divide(srcQty, 4, RoundingMode.HALF_UP);
    }

    private SaleOrder lockSourceOrder(Long sourceOrderId) {
        if (sourceOrderId == null) {
            throw badRequest("源销售订单不能为空");
        }
        SaleOrder source = saleOrderMapper.selectByIdForUpdate(sourceOrderId);
        if (source == null) {
            throw badRequest("源销售订单不存在或已删除");
        }
        if (!"1".equals(source.getStatus())) {
            throw badRequest("退货必须关联一张已审核的销售订单");
        }
        return source;
    }

    private SaleReturn getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        SaleReturn existing = saleReturnMapper.selectById(id);
        if (existing == null) {
            throw notFound();
        }
        return existing;
    }

    private String nextReturnNo() {
        LocalDateTime now = LocalDateTime.now();
        saleReturnMapper.increaseSequence(BIZ_TYPE, now);
        Long sequence = saleReturnMapper.selectSequence(BIZ_TYPE);
        if (sequence == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "退货单号生成失败");
        }
        return PREFIX + DATE_FORMAT.format(now) + String.format("%06d", sequence);
    }

    private Long currentUserId() {
        return null;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "销售退货单不存在");
    }

    private BigDecimal toBigDecimal(Long value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }

    private static class Prepared {
        private SaleReturn head;
        private List<SaleReturnItem> items;
        private List<SaleReturnFee> fees;
    }

    private static class FeePlan {
        private final List<SaleReturnFee> fees = new ArrayList<>();
        private BigDecimal total = BigDecimal.ZERO;
    }
}

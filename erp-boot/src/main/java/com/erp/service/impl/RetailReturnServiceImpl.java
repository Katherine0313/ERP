package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.RetailReturnItemDTO;
import com.erp.dto.RetailReturnQueryDTO;
import com.erp.dto.RetailReturnSaveDTO;
import com.erp.entity.BasicSaler;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.ProductUnit;
import com.erp.entity.RetailOrder;
import com.erp.entity.RetailOrderItem;
import com.erp.entity.RetailReturn;
import com.erp.entity.RetailReturnItem;
import com.erp.mapper.BasicSalerMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuAttributeRelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.ProductSkuUnitMapper;
import com.erp.mapper.ProductUnitMapper;
import com.erp.mapper.RetailOrderItemMapper;
import com.erp.mapper.RetailOrderMapper;
import com.erp.mapper.RetailReturnItemMapper;
import com.erp.mapper.RetailReturnMapper;
import com.erp.service.DepotService;
import com.erp.service.RetailReturnService;
import com.erp.service.RetailStockService;
import com.erp.vo.ProductSkuAttributeVO;
import com.erp.vo.ProductSkuUnitVO;
import com.erp.vo.RetailReturnAvailableItemVO;
import com.erp.vo.RetailReturnDetailVO;
import com.erp.vo.RetailReturnItemVO;
import com.erp.vo.RetailReturnListVO;
import com.erp.vo.RetailReturnSourceOrderVO;
import com.erp.vo.RetailReturnSourceQtyVO;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class RetailReturnServiceImpl implements RetailReturnService {

    private static final String BIZ_TYPE = "retail_return";
    private static final String RETURN_PREFIX = "LSTH";
    private static final String SOURCE_ORDER = "ORDER";
    private static final String SOURCE_NONE = "NONE";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");

    @Resource
    private RetailReturnMapper retailReturnMapper;
    @Resource
    private RetailReturnItemMapper retailReturnItemMapper;
    @Resource
    private RetailOrderMapper retailOrderMapper;
    @Resource
    private RetailOrderItemMapper retailOrderItemMapper;
    @Resource
    private RetailStockService retailStockService;
    @Resource
    private DepotService depotService;
    @Resource
    private BasicSalerMapper basicSalerMapper;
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

    /** 无原单退货开关，默认关闭 */
    @Value("${erp.retail.return.allow-no-source:false}")
    private boolean allowNoSource;

    @Override
    public boolean isAllowNoSource() {
        return allowNoSource;
    }

    @Override
    public PageResult<RetailReturnListVO> page(RetailReturnQueryDTO query) {
        RetailReturnQueryDTO q = query == null ? new RetailReturnQueryDTO() : query;
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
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

        long total = retailReturnMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<RetailReturnListVO> records = retailReturnMapper.selectPage(
                q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public RetailReturnDetailVO detail(Long id) {
        RetailReturn r = getExisting(id);
        RetailReturnDetailVO vo = new RetailReturnDetailVO();
        vo.setId(r.getId());
        vo.setReturnNo(r.getReturnNo());
        vo.setSourceOrderId(r.getSourceOrderId());
        vo.setSourceOrderNo(r.getSourceOrderNo());
        vo.setSourceType(r.getSourceType());
        vo.setBizDate(r.getBizDate());
        vo.setDepotId(r.getDepotId());
        vo.setMemberId(r.getMemberId());
        vo.setMemberName(r.getMemberName());
        vo.setSalerId(r.getSalerId());
        vo.setSalerName(r.getSalerName());
        vo.setRefundMethod(r.getRefundMethod());
        vo.setRefundNo(r.getRefundNo());
        vo.setRefundAmount(r.getRefundAmount());
        vo.setRefundTime(r.getRefundTime());
        vo.setTotalQty(r.getTotalQty());
        vo.setTotalAmount(r.getTotalAmount());
        vo.setDiscountAmount(r.getDiscountAmount());
        vo.setCostAmount(r.getCostAmount());
        vo.setStatus(r.getStatus());
        vo.setAuditBy(r.getAuditBy());
        vo.setAuditTime(r.getAuditTime());
        vo.setRemark(r.getRemark());
        vo.setClientRequestId(r.getClientRequestId());
        vo.setCreateTime(r.getCreateTime());
        vo.setItems(retailReturnItemMapper.selectByReturnId(id));
        return vo;
    }

    @Override
    public RetailReturnSourceOrderVO getSourceOrder(String orderNo) {
        String no = trimToNull(orderNo);
        if (no == null) {
            throw badRequest("小票号不能为空");
        }
        RetailOrder order = retailOrderMapper.selectByOrderNo(no);
        if (order == null) {
            throw notFound("原零售单不存在");
        }
        if (!"1".equals(order.getStatus())) {
            throw badRequest("原零售单未审核或已作废，不能退货");
        }
        BigDecimal auditedRefund = retailReturnMapper.selectAuditedRefundAmount(order.getId(), null);
        if (auditedRefund == null) auditedRefund = BigDecimal.ZERO;
        BigDecimal paid = zeroIfNull(order.getPaidAmount());
        BigDecimal refundable = paid.subtract(auditedRefund).setScale(6, RoundingMode.HALF_UP);

        RetailReturnSourceOrderVO vo = new RetailReturnSourceOrderVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBizDate(order.getBizDate());
        vo.setSalerId(order.getSalerId());
        vo.setSalerName(order.getSalerName());
        vo.setPayMethod(order.getPayMethod());
        vo.setTotalQty(order.getTotalQty());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setReceivableAmount(order.getReceivableAmount());
        vo.setPaidAmount(paid);
        vo.setAuditedRefundAmount(auditedRefund);
        vo.setRefundableAmount(refundable);
        return vo;
    }

    @Override
    public List<RetailReturnAvailableItemVO> getAvailableItems(Long orderId, Long excludeReturnId) {
        if (orderId == null) {
            throw badRequest("原零售单不能为空");
        }
        RetailOrder order = retailOrderMapper.selectById(orderId);
        if (order == null || !"1".equals(order.getStatus())) {
            throw badRequest("原零售单不存在或未审核");
        }
        List<RetailOrderItem> sourceItems = retailOrderItemMapper.selectEntitiesByOrderId(orderId);
        if (sourceItems.isEmpty()) {
            return List.of();
        }
        List<Long> sourceItemIds = new ArrayList<>();
        for (RetailOrderItem it : sourceItems) sourceItemIds.add(it.getId());
        List<RetailReturnSourceQtyVO> returnedList = retailReturnMapper.selectAuditedQtyBySourceItemIds(
                orderId, sourceItemIds, excludeReturnId);
        Map<Long, Long> returnedQtyMap = new HashMap<>();
        for (RetailReturnSourceQtyVO r : returnedList) {
            returnedQtyMap.put(r.getSourceItemId(), zeroIfNull(r.getQty()));
        }

        List<RetailReturnAvailableItemVO> result = new ArrayList<>(sourceItems.size());
        BigDecimal totalSourceAmount = BigDecimal.ZERO;
        for (RetailOrderItem si : sourceItems) {
            BigDecimal soldBaseQty = toBigDecimal(si.getBaseQty());
            BigDecimal returnedBaseQty = toBigDecimal(returnedQtyMap.getOrDefault(si.getId(), 0L));
            BigDecimal returnableBaseQty = soldBaseQty.subtract(returnedBaseQty)
                    .setScale(4, RoundingMode.HALF_UP);
            BigDecimal ratio = toRatio(si.getRatio());
            BigDecimal returnableQty = returnableBaseQty.divide(ratio, 4, RoundingMode.HALF_UP);
            BigDecimal netPrice = soldBaseQty.signum() == 0
                    ? BigDecimal.ZERO
                    : zeroIfNull(si.getAmount()).divide(soldBaseQty, 6, RoundingMode.HALF_UP);

            RetailReturnAvailableItemVO vo = new RetailReturnAvailableItemVO();
            vo.setSourceItemId(si.getId());
            vo.setProductId(si.getProductId());
            vo.setSkuId(si.getSkuId());
            vo.setSkuCode(si.getSkuCode());
            vo.setBarCode(si.getBarCode());
            vo.setProductName(si.getProductName());
            vo.setSpecText(si.getSpecText());
            vo.setUnitId(si.getUnitId());
            vo.setUnitName(si.getUnitName());
            vo.setRatio(ratio.intValueExact());
            vo.setSoldQty(si.getQty());
            vo.setSoldBaseQty(soldBaseQty.longValueExact());
            vo.setNetPrice(netPrice);
            vo.setSourceAmount(si.getAmount());
            vo.setReturnedBaseQty(returnedBaseQty.longValueExact());
            vo.setReturnableBaseQty(returnableBaseQty.longValueExact());
            vo.setReturnableQty(returnableQty.longValueExact());
            result.add(vo);
            totalSourceAmount = totalSourceAmount.add(zeroIfNull(si.getAmount()));
        }
        return result;
    }

    @Override
    @Transactional
    public Long create(RetailReturnSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            RetailReturn existing = retailReturnMapper.selectByClientRequestId(requestId);
            if (existing != null) return existing.getId();
        }
        String sourceType = resolveSourceType(dto.getSourceType());
        RetailOrder order = null;
        if (SOURCE_ORDER.equals(sourceType)) {
            order = validateAndLockSourceOrder(dto.getSourceOrderId());
        } else {
            requireNoSourceAllowed();
        }
        LocalDateTime now = LocalDateTime.now();
        List<RetailReturnItem> items = buildItems(dto.getItems(), order, sourceType, now);
        BasicSaler saler = getOrFallbackSaler(dto.getSalerId(), order);
        RetailReturn returns = buildReturn(dto, saler, items, now);

        returns.setReturnNo(nextReturnNo());
        returns.setStatus("0");
        returns.setSourceType(sourceType);
        returns.setDepotId(order == null ? depotService.resolveDepotId(null) : order.getDepotId());
        returns.setSourceOrderId(order == null ? null : order.getId());
        returns.setSourceOrderNo(order == null ? null : order.getOrderNo());
        returns.setMemberId(order == null ? null : order.getMemberId());
        returns.setMemberName(order == null ? null : order.getMemberName());
        returns.setClientRequestId(requestId);
        returns.setCreatedBy(currentUserId());
        returns.setUpdatedBy(currentUserId());
        returns.setCreateTime(now);
        returns.setUpdateTime(now);

        try {
            retailReturnMapper.insert(returns);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                RetailReturn existing = retailReturnMapper.selectByClientRequestId(requestId);
                if (existing != null) return existing.getId();
            }
            throw ex;
        }

        for (RetailReturnItem item : items) {
            item.setReturnId(returns.getId());
        }
        retailReturnItemMapper.batchInsert(items);
        return returns.getId();
    }

    @Override
    @Transactional
    public void update(Long id, RetailReturnSaveDTO dto) {
        RetailReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以修改");
        }
        String sourceType = existing.getSourceType() == null
                ? SOURCE_ORDER : existing.getSourceType();
        RetailOrder order = null;
        if (SOURCE_ORDER.equals(sourceType)) {
            order = validateAndLockSourceOrder(existing.getSourceOrderId());
        } else {
            requireNoSourceAllowed();
        }
        LocalDateTime now = LocalDateTime.now();
        List<RetailReturnItem> items = buildItems(dto.getItems(), order, sourceType, now);
        BasicSaler saler = getOrFallbackSaler(dto.getSalerId(), order);
        RetailReturn returns = buildReturn(dto, saler, items, now);

        returns.setId(id);
        returns.setReturnNo(existing.getReturnNo());
        returns.setDepotId(existing.getDepotId());
        returns.setSourceOrderId(existing.getSourceOrderId());
        returns.setSourceOrderNo(existing.getSourceOrderNo());
        returns.setMemberId(order == null ? existing.getMemberId() : order.getMemberId());
        returns.setMemberName(order == null ? existing.getMemberName() : order.getMemberName());
        if (retailReturnMapper.update(returns) == 0) {
            throw conflict("单据已审核或已作废，请刷新后重试");
        }
        retailReturnItemMapper.markDeletedByReturnId(id, currentUserId(), now);
        for (RetailReturnItem item : items) item.setReturnId(id);
        retailReturnItemMapper.batchInsert(items);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        RetailReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以删除");
        }
        LocalDateTime now = LocalDateTime.now();
        String token = java.util.UUID.randomUUID().toString().replace("-", "");
        if (retailReturnMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        retailReturnItemMapper.markDeletedByReturnId(id, currentUserId(), now);
    }

    @Override
    @Transactional
    public void audit(Long id) {
        RetailReturn returns = retailReturnMapper.selectByIdForUpdate(id);
        if (returns == null || !"0".equals(returns.getStatus())) {
            throw badRequest("单据已审核，请勿重复操作");
        }
        boolean noSource = SOURCE_NONE.equals(returns.getSourceType());
        BigDecimal refundAmount = zeroIfNull(returns.getRefundAmount());
        RetailOrder order = null;
        if (!noSource) {
            order = retailOrderMapper.selectByIdForUpdate(returns.getSourceOrderId());
            if (order == null || !"1".equals(order.getStatus())) {
                throw badRequest("原零售单不存在或未审核");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        List<RetailReturnItem> items = retailReturnItemMapper.selectEntitiesByReturnId(id);
        if (items.isEmpty()) {
            throw badRequest("退货单没有商品明细");
        }

        if (!noSource) {
            // 校验每行可退数量
            List<Long> sourceItemIds = new ArrayList<>();
            Map<Long, Long> thisQtyMap = new HashMap<>();
            for (RetailReturnItem it : items) {
                sourceItemIds.add(it.getSourceItemId());
                thisQtyMap.merge(it.getSourceItemId(), zeroIfNull(it.getBaseQty()), Long::sum);
            }
            List<RetailReturnSourceQtyVO> otherReturned = retailReturnMapper.selectAuditedQtyBySourceItemIds(
                    order.getId(), sourceItemIds, id);
            Map<Long, Long> otherReturnedMap = new HashMap<>();
            for (RetailReturnSourceQtyVO r : otherReturned) {
                otherReturnedMap.put(r.getSourceItemId(), zeroIfNull(r.getQty()));
            }
            List<RetailOrderItem> orderItems = retailOrderItemMapper.selectEntitiesByOrderId(order.getId());
            Map<Long, RetailOrderItem> orderItemMap = new HashMap<>();
            for (RetailOrderItem oi : orderItems) orderItemMap.put(oi.getId(), oi);
            for (Long srcId : sourceItemIds) {
                BigDecimal orderBaseQty = toBigDecimal(orderItemMap.get(srcId).getBaseQty());
                BigDecimal otherReturnedQty = toBigDecimal(otherReturnedMap.getOrDefault(srcId, 0L));
                BigDecimal thisQty = toBigDecimal(thisQtyMap.getOrDefault(srcId, 0L));
                if (thisQty.add(otherReturnedQty).compareTo(orderBaseQty) > 0) {
                    throw badRequest("明细超退：sourceItemId=" + srcId + " 可退 "
                            + orderBaseQty.subtract(otherReturnedQty).setScale(4, RoundingMode.HALF_UP));
                }
            }

            // 校验退款金额上限
            BigDecimal auditedRefund = retailReturnMapper.selectAuditedRefundAmount(order.getId(), id);
            if (auditedRefund == null) auditedRefund = BigDecimal.ZERO;
            BigDecimal refundable = zeroIfNull(order.getPaidAmount()).subtract(auditedRefund);
            if (refundAmount.compareTo(refundable) > 0) {
                throw badRequest("退款金额超过原单可退上限：" + refundable.setScale(2, RoundingMode.HALF_UP));
            }
        } else {
            // 无原单退货：库存行可能从未建立，先补空行再入库
            for (RetailReturnItem it : items) {
                retailStockService.ensureStockRow(returns.getDepotId(), it.getSkuId(), now);
            }
        }
        // 校验 refundAmount ≈ Σ item.amount (容差 0.01)
        BigDecimal sumAmount = items.stream().map(RetailReturnItem::getAmount)
                .map(RetailReturnServiceImpl::zeroIfNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 非现金必须全额退
        String refundMethod = normalizeRefundMethod(returns.getRefundMethod());
        if (!"CASH".equals(refundMethod)
                && refundAmount.subtract(sumAmount).abs().compareTo(AMOUNT_TOLERANCE) > 0) {
            throw badRequest("非现金退款实退金额必须等于应退合计");
        }
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("实退金额必须大于 0");
        }
        if (("WECHAT".equals(refundMethod) || "ALIPAY".equals(refundMethod))
                && trimToNull(returns.getRefundNo()) == null) {
            throw badRequest("微信/支付宝退款必须填写退款流水号");
        }

        // 库存回补
        retailStockService.returnIn(returns, items, now);

        // 汇总成本
        BigDecimal costAmount = BigDecimal.ZERO;
        for (RetailReturnItem it : items) costAmount = costAmount.add(zeroIfNull(it.getCostAmount()));
        costAmount = costAmount.setScale(6, RoundingMode.HALF_UP);

        if (retailReturnMapper.updateStatus(id, "0", "1", now, currentUserId(), now,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        // 成本金额单独 update（updateStatus 不包含它）
        retailReturnMapper.updateCostAmount(id, costAmount, currentUserId(), now);
    }

    @Override
    @Transactional
    public void unaudit(Long id) {
        RetailReturn returns = retailReturnMapper.selectByIdForUpdate(id);
        if (returns == null || !"1".equals(returns.getStatus())) {
            throw badRequest("只有已审核退货单可以反审核");
        }
        LocalDateTime now = LocalDateTime.now();
        List<RetailReturnItem> items = retailReturnItemMapper.selectEntitiesByReturnId(id);
        if (items.isEmpty()) {
            throw badRequest("退货单没有商品明细");
        }
        retailStockService.returnReverse(returns, items, now);
        if (retailReturnMapper.updateStatus(id, "1", "0", null, null, null,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void voidBill(Long id) {
        RetailReturn existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿退货单可以作废");
        }
        LocalDateTime now = LocalDateTime.now();
        if (retailReturnMapper.updateStatus(id, "0", "2", null, null, null,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    // ---------------- 内部方法 ----------------

    private RetailOrder validateAndLockSourceOrder(Long sourceOrderId) {
        if (sourceOrderId == null) {
            throw badRequest("原零售单不能为空");
        }
        RetailOrder order = retailOrderMapper.selectByIdForUpdate(sourceOrderId);
        if (order == null) {
            throw badRequest("原零售单不存在");
        }
        if (!"1".equals(order.getStatus())) {
            throw badRequest("原零售单未审核或已作废，不能退货");
        }
        return order;
    }

    private BasicSaler getOrFallbackSaler(Long salerId, RetailOrder order) {
        if (salerId == null && order != null && order.getSalerId() != null) {
            return basicSalerMapper.selectById(order.getSalerId());
        }
        if (salerId == null) {
            return null;
        }
        BasicSaler saler = basicSalerMapper.selectById(salerId);
        if (saler == null) {
            throw badRequest("经办人不存在");
        }
        return saler;
    }

    private List<RetailReturnItem> buildItems(List<RetailReturnItemDTO> dtos,
                                              RetailOrder order, String sourceType,
                                              LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加退货商品");
        }
        if (SOURCE_NONE.equals(sourceType)) {
            return buildNoSourceItems(dtos, now);
        }
        List<RetailOrderItem> sourceItems = retailOrderItemMapper.selectEntitiesByOrderId(order.getId());
        Map<Long, RetailOrderItem> sourceMap = new HashMap<>();
        for (RetailOrderItem si : sourceItems) sourceMap.put(si.getId(), si);
        BigDecimal totalBaseQty = toBigDecimal(order.getTotalQty());
        BigDecimal orderDiscount = zeroIfNull(order.getDiscountAmount());
        BigDecimal sourceTotalQty = totalBaseQty.signum() == 0
                ? BigDecimal.ONE : totalBaseQty;

        List<RetailReturnItem> result = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (RetailReturnItemDTO dto : dtos) {
            RetailOrderItem src = sourceMap.get(dto.getSourceItemId());
            if (src == null) {
                throw badRequest("原零售单明细不存在：" + dto.getSourceItemId());
            }
            BigDecimal ratio = toRatio(src.getRatio());
            BigDecimal qty = toBigDecimal(dto.getQty()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal baseQty = qty.multiply(ratio).setScale(4, RoundingMode.HALF_UP);

            // 原行实付单价（已扣行优惠）
            BigDecimal srcBaseQty = toBigDecimal(src.getBaseQty());
            BigDecimal netPrice = srcBaseQty.signum() == 0
                    ? BigDecimal.ZERO
                    : zeroIfNull(src.getAmount()).divide(srcBaseQty, 6, RoundingMode.HALF_UP);
            BigDecimal price = netPrice;
            // 行应退金额
            BigDecimal amount = netPrice.multiply(baseQty).setScale(6, RoundingMode.HALF_UP);
            // 整单优惠按数量比例冲减
            BigDecimal discountAmount = BigDecimal.ZERO;
            if (orderDiscount.signum() > 0) {
                discountAmount = orderDiscount.multiply(baseQty)
                        .divide(sourceTotalQty, 6, RoundingMode.HALF_UP);
            }

            RetailReturnItem it = new RetailReturnItem();
            it.setLineNo(lineNo++);
            it.setSourceItemId(src.getId());
            it.setProductId(src.getProductId());
            it.setSkuId(src.getSkuId());
            it.setSkuCode(src.getSkuCode());
            it.setBarCode(src.getBarCode());
            it.setProductName(src.getProductName());
            it.setSpecText(src.getSpecText());
            it.setUnitId(src.getUnitId());
            it.setUnitName(src.getUnitName());
            it.setRatio(ratio.intValueExact());
            it.setQty(qty.longValueExact());
            it.setBaseQty(baseQty.longValueExact());
            it.setPrice(price);
            it.setAmount(amount);
            it.setDiscountAmount(discountAmount);
            it.setTaxRate(src.getTaxRate());
            it.setIncludeTax(src.getIncludeTax());
            it.setTaxAmount(src.getTaxAmount());
            it.setTaxTotalAmount(src.getTaxTotalAmount());
            it.setRemark(trimToNull(dto.getRemark()));
            it.setDeleteFlag("0");
            it.setCreatedBy(currentUserId());
            it.setUpdatedBy(currentUserId());
            it.setCreateTime(now);
            it.setUpdateTime(now);
            result.add(it);
        }
        return result;
    }

    private RetailReturn buildReturn(RetailReturnSaveDTO dto,
                                     BasicSaler saler, List<RetailReturnItem> items, LocalDateTime now) {
        long totalQty = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        for (RetailReturnItem it : items) {
            totalQty += zeroIfNull(it.getBaseQty());
            totalAmount = totalAmount.add(it.getAmount());
            discountAmount = discountAmount.add(it.getDiscountAmount());
        }
        totalAmount = totalAmount.setScale(6, RoundingMode.HALF_UP);
        discountAmount = discountAmount.setScale(6, RoundingMode.HALF_UP);

        BigDecimal expectRefund = totalAmount.subtract(discountAmount).setScale(6, RoundingMode.HALF_UP);

        String refundMethod = normalizeRefundMethod(dto.getRefundMethod());
        String refundNo = trimToNull(dto.getRefundNo());
        BigDecimal refundAmount;
        if (dto.getRefundAmount() == null) {
            refundAmount = expectRefund;
        } else {
            refundAmount = dto.getRefundAmount().setScale(6, RoundingMode.HALF_UP);
        }
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("实退金额必须大于 0");
        }
        if ("CASH".equals(refundMethod)) {
            // 现金可少退（抹零），不能超过应退
            if (refundAmount.compareTo(expectRefund) > 0) {
                throw badRequest("现金退款实退金额不能超过应退合计");
            }
        } else {
            // 非现金必须精确等于应退
            if (refundAmount.subtract(expectRefund).abs().compareTo(AMOUNT_TOLERANCE) > 0) {
                throw badRequest("非现金退款实退金额必须等于应退合计");
            }
            if (refundNo == null) {
                throw badRequest("微信/支付宝退款必须填写退款流水号");
            }
        }

        RetailReturn r = new RetailReturn();
        r.setBizDate(dto.getBizDate());
        r.setSalerId(saler == null ? null : saler.getId());
        r.setSalerName(saler == null ? null : saler.getName());
        r.setRefundMethod(refundMethod);
        r.setRefundNo(refundNo);
        r.setTotalQty(totalQty);
        r.setTotalAmount(totalAmount);
        r.setDiscountAmount(discountAmount);
        r.setRefundAmount(refundAmount);
        r.setRemark(trimToNull(dto.getRemark()));
        r.setCreatedBy(currentUserId());
        r.setUpdatedBy(currentUserId());
        r.setCreateTime(now);
        r.setUpdateTime(now);
        return r;
    }

    /** 无原单退货：按 SKU + 单位 + 当前零售价组装明细，不做原单校验。 */
    private List<RetailReturnItem> buildNoSourceItems(List<RetailReturnItemDTO> dtos, LocalDateTime now) {
        List<RetailReturnItem> result = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (RetailReturnItemDTO dto : dtos) {
            if (dto.getSkuId() == null) {
                throw badRequest("无原单退货必须选择商品");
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
                throw badRequest("退货单位不能为空");
            }
            InternalUnit unit = resolveUnit(product, sku, dto.getUnitId());

            BigDecimal qty = toBigDecimal(dto.getQty());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest(product.getName() + " 数量必须大于 0");
            }
            qty = qty.setScale(4, RoundingMode.HALF_UP);

            BigDecimal price = retailOrderMapper.selectRetailPrice(sku.getId(), dto.getUnitId());
            if (price == null) {
                throw badRequest(product.getName() + " 未设置零售价，无法无原单退货");
            }
            price = price.setScale(6, RoundingMode.HALF_UP);

            BigDecimal amount = qty.multiply(price).setScale(6, RoundingMode.HALF_UP);
            BigDecimal baseQty = qty.multiply(unit.ratio).setScale(4, RoundingMode.HALF_UP);

            RetailReturnItem it = new RetailReturnItem();
            it.setLineNo(lineNo++);
            it.setProductId(product.getId());
            it.setSkuId(sku.getId());
            it.setSkuCode(sku.getSkuCode());
            it.setBarCode(sku.getBarCode());
            it.setProductName(product.getName());
            it.setSpecText(buildSpecText(sku.getId()));
            it.setUnitId(dto.getUnitId());
            it.setUnitName(unit.name);
            it.setRatio(unit.ratio.intValueExact());
            it.setQty(qty.longValueExact());
            it.setBaseQty(baseQty.longValueExact());
            it.setPrice(price);
            it.setAmount(amount);
            it.setDiscountAmount(BigDecimal.ZERO);
            it.setRemark(trimToNull(dto.getRemark()));
            it.setDeleteFlag("0");
            it.setCreatedBy(currentUserId());
            it.setUpdatedBy(currentUserId());
            it.setCreateTime(now);
            it.setUpdateTime(now);
            result.add(it);
        }
        return result;
    }

    private String resolveSourceType(String sourceType) {
        String value = trimToNull(sourceType);
        if (value == null) {
            return SOURCE_ORDER;
        }
        String upper = value.toUpperCase();
        if (!SOURCE_ORDER.equals(upper) && !SOURCE_NONE.equals(upper)) {
            throw badRequest("来源类型只能是 ORDER 或 NONE");
        }
        return upper;
    }

    private void requireNoSourceAllowed() {
        if (!allowNoSource) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无原单退货未开启");
        }
    }

    private InternalUnit resolveUnit(Product product, ProductSku sku, Long unitId) {
        List<ProductSkuUnitVO> units = productSkuUnitMapper.selectBySkuId(sku.getId());
        for (ProductSkuUnitVO unit : units) {
            if (Objects.equals(unit.getUnitId(), unitId)) {
                BigDecimal ratio = toRatio(unit.getRatio());
                if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                    throw badRequest("单位换算比例无效：" + unit.getUnitName());
                }
                return new InternalUnit(unit.getUnitName(), ratio);
            }
        }
        if (Objects.equals(product.getUnitId(), unitId)) {
            ProductUnit unit = productUnitMapper.selectById(unitId);
            if (unit == null) {
                throw badRequest("单位不存在或已删除");
            }
            BigDecimal ratio = toRatio(unit.getRatio());
            if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest("单位换算比例无效：" + unit.getName());
            }
            return new InternalUnit(unit.getName(), ratio);
        }
        throw badRequest("商品 " + product.getName() + " 不支持该单位");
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

    private String normalizeRefundMethod(String refundMethod) {
        if (refundMethod == null || refundMethod.trim().isEmpty()) {
            return "CASH";
        }
        String v = refundMethod.trim().toUpperCase();
        if (!"CASH".equals(v) && !"WECHAT".equals(v)
                && !"ALIPAY".equals(v) && !"CARD".equals(v)) {
            throw badRequest("退款方式只能是 CASH/WECHAT/ALIPAY/CARD");
        }
        return v;
    }

    private String nextReturnNo() {
        LocalDateTime now = LocalDateTime.now();
        retailReturnMapper.increaseSequence(BIZ_TYPE, now);
        Long seq = retailReturnMapper.selectSequence(BIZ_TYPE);
        if (seq == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "零售退货单号生成失败");
        }
        return RETURN_PREFIX + DATE_FORMAT.format(now) + String.format("%06d", seq);
    }

    private RetailReturn getExisting(Long id) {
        if (id == null) throw notFound();
        RetailReturn r = retailReturnMapper.selectById(id);
        if (r == null) throw notFound();
        return r;
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static BigDecimal zeroIfNull(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static Long zeroIfNull(Long v) {
        return v == null ? 0L : v;
    }

    private static BigDecimal toBigDecimal(Long v) {
        return v == null ? BigDecimal.ZERO : BigDecimal.valueOf(v);
    }

    private static BigDecimal toRatio(Integer v) {
        return v == null ? BigDecimal.ONE : BigDecimal.valueOf(v);
    }

    private Long currentUserId() { return AdminContext.getAdminId(); }

    private BusinessException badRequest(String msg) {
        return new BusinessException(HttpStatus.BAD_REQUEST, msg);
    }

    private BusinessException conflict(String msg) {
        return new BusinessException(HttpStatus.CONFLICT, msg);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "零售退货单不存在");
    }

    private BusinessException notFound(String msg) {
        return new BusinessException(HttpStatus.NOT_FOUND, msg);
    }

    /** 单位解析结果：名称 + 换算比例。 */
    private static class InternalUnit {
        private final String name;
        private final BigDecimal ratio;

        private InternalUnit(String name, BigDecimal ratio) {
            this.name = name;
            this.ratio = ratio;
        }
    }
}

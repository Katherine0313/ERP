package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.entity.RetailOrder;
import com.erp.entity.RetailOrderItem;
import com.erp.entity.RetailReturn;
import com.erp.entity.RetailReturnItem;
import com.erp.entity.RetailStock;
import com.erp.entity.RetailStockFlow;
import com.erp.mapper.RetailOrderItemMapper;
import com.erp.mapper.RetailReturnItemMapper;
import com.erp.mapper.RetailStockFlowMapper;
import com.erp.mapper.RetailStockMapper;
import com.erp.service.RetailStockService;
import com.erp.vo.RetailStockVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class RetailStockServiceImpl implements RetailStockService {

    private static final String BIZ_SALE = "RETAIL_SALE";
    private static final String BIZ_SALE_REVERSE = "RETAIL_SALE_REVERSE";
    private static final String BIZ_RETURN = "RETAIL_RETURN";
    private static final String BIZ_RETURN_REVERSE = "RETAIL_RETURN_REVERSE";

    @Resource
    private RetailStockMapper retailStockMapper;
    @Resource
    private RetailStockFlowMapper retailStockFlowMapper;
    @Resource
    private RetailOrderItemMapper retailOrderItemMapper;
    @Resource
    private RetailReturnItemMapper retailReturnItemMapper;

    @Override
    public void deduct(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now) {
        List<RetailStockFlow> flows = new ArrayList<>(items.size());
        for (RetailOrderItem item : items) {
            int rows = retailStockMapper.deduct(
                    order.getDepotId(), item.getSkuId(), item.getBaseQty(), now);
            if (rows == 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        item.getProductName() + " 库存不足");
            }
            RetailStock stock = retailStockMapper.selectByDepotAndSku(
                    order.getDepotId(), item.getSkuId());
            BigDecimal avgCost = stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAvgCost());
            BigDecimal costPrice = avgCost.setScale(4, RoundingMode.HALF_UP);
            BigDecimal costAmount = item.getBaseQty().multiply(avgCost)
                    .setScale(6, RoundingMode.HALF_UP);

            item.setCostPrice(costPrice);
            item.setCostAmount(costAmount);
            retailOrderItemMapper.updateCost(item.getId(), costPrice, costAmount,
                    order.getUpdatedBy(), now);

            RetailStockFlow flow = new RetailStockFlow();
            flow.setBizType(BIZ_SALE);
            flow.setBizId(order.getId());
            flow.setBizNo(order.getOrderNo());
            flow.setDirection("OUT");
            flow.setDepotId(order.getDepotId());
            flow.setProductId(item.getProductId());
            flow.setSkuId(item.getSkuId());
            flow.setQty(item.getBaseQty());
            flow.setPrice(unitPrice(item.getAmount(), item.getBaseQty()));
            flow.setAmount(item.getAmount());
            flow.setCostPrice(costPrice);
            flow.setCostAmount(costAmount);
            flow.setStockQtyAfter(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getQty()));
            flow.setStockAmountAfter(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAmount()));
            flow.setBizTime(order.getBizDate());
            flow.setCreateTime(now);
            flows.add(flow);
        }
        retailStockFlowMapper.batchInsert(flows);
    }

    @Override
    public void restore(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now) {
        List<RetailStockFlow> flows = new ArrayList<>(items.size());
        for (RetailOrderItem item : items) {
            BigDecimal costAmount = zeroIfNull(item.getCostAmount());
            int rows = retailStockMapper.add(order.getDepotId(), item.getSkuId(),
                    item.getBaseQty(), costAmount, now);
            if (rows == 0) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        item.getProductName() + " 库存记录不存在，无法反审核");
            }
            RetailStock stock = retailStockMapper.selectByDepotAndSku(
                    order.getDepotId(), item.getSkuId());

            RetailStockFlow flow = new RetailStockFlow();
            flow.setBizType(BIZ_SALE_REVERSE);
            flow.setBizId(order.getId());
            flow.setBizNo(order.getOrderNo());
            flow.setDirection("IN");
            flow.setDepotId(order.getDepotId());
            flow.setProductId(item.getProductId());
            flow.setSkuId(item.getSkuId());
            flow.setQty(item.getBaseQty());
            flow.setPrice(unitPrice(item.getAmount(), item.getBaseQty()));
            flow.setAmount(item.getAmount());
            flow.setCostPrice(zeroIfNull(item.getCostPrice()));
            flow.setCostAmount(costAmount);
            flow.setStockQtyAfter(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getQty()));
            flow.setStockAmountAfter(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAmount()));
            flow.setBizTime(order.getBizDate());
            flow.setCreateTime(now);
            flows.add(flow);
        }
        retailStockFlowMapper.batchInsert(flows);
    }

    @Override
    public void returnIn(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now) {
        List<RetailStockFlow> flows = new ArrayList<>(items.size());
        BigDecimal refundTotal = zeroIfNull(returns.getRefundAmount());
        BigDecimal refundAllocated = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            RetailReturnItem item = items.get(i);
            RetailStock stock = retailStockMapper.selectByDepotAndSku(
                    returns.getDepotId(), item.getSkuId());
            if (stock == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        item.getProductName() + " 库存记录不存在，无法退货");
            }
            BigDecimal avgCost = zeroIfNull(stock.getAvgCost());
            BigDecimal baseQty = zeroIfNull(item.getBaseQty());
            BigDecimal costPrice = avgCost.setScale(4, RoundingMode.HALF_UP);
            BigDecimal costAmount = baseQty.multiply(avgCost).setScale(6, RoundingMode.HALF_UP);

            int rows = retailStockMapper.add(returns.getDepotId(), item.getSkuId(),
                    baseQty, costAmount, now);
            if (rows == 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        item.getProductName() + " 库存记录不存在，无法退货");
            }
            RetailStock after = retailStockMapper.selectByDepotAndSku(
                    returns.getDepotId(), item.getSkuId());

            // 按行分摊实退金额：除最后一行外按 amount 占比分摊，尾差落最后一行
            BigDecimal refundShare;
            if (i < items.size() - 1) {
                BigDecimal itemAmount = zeroIfNull(item.getAmount());
                BigDecimal totalAmount = zeroIfNull(returns.getTotalAmount());
                refundShare = refundTotal.multiply(itemAmount)
                        .divide(totalAmount, 6, RoundingMode.HALF_UP);
                refundAllocated = refundAllocated.add(refundShare);
            } else {
                refundShare = refundTotal.subtract(refundAllocated)
                        .setScale(6, RoundingMode.HALF_UP);
            }

            item.setCostPrice(costPrice);
            item.setCostAmount(costAmount);
            item.setRefundAmount(refundShare);
            retailReturnItemMapper.updateCost(item.getId(), costPrice, costAmount,
                    refundShare, returns.getUpdatedBy(), now);

            RetailStockFlow flow = new RetailStockFlow();
            flow.setBizType(BIZ_RETURN);
            flow.setBizId(returns.getId());
            flow.setBizNo(returns.getReturnNo());
            flow.setDirection("IN");
            flow.setDepotId(returns.getDepotId());
            flow.setProductId(item.getProductId());
            flow.setSkuId(item.getSkuId());
            flow.setQty(baseQty);
            flow.setPrice(unitPrice(zeroIfNull(item.getAmount()), baseQty));
            flow.setAmount(zeroIfNull(item.getAmount()));
            flow.setCostPrice(costPrice);
            flow.setCostAmount(costAmount);
            flow.setStockQtyAfter(after == null ? BigDecimal.ZERO : zeroIfNull(after.getQty()));
            flow.setStockAmountAfter(after == null ? BigDecimal.ZERO : zeroIfNull(after.getAmount()));
            flow.setBizTime(returns.getBizDate());
            flow.setCreateTime(now);
            flows.add(flow);
        }
        retailStockFlowMapper.batchInsert(flows);
    }

    @Override
    public void returnReverse(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now) {
        List<RetailStockFlow> flows = new ArrayList<>(items.size());
        for (RetailReturnItem item : items) {
            BigDecimal baseQty = zeroIfNull(item.getBaseQty());
            BigDecimal costAmount = zeroIfNull(item.getCostAmount());
            // 条件更新：当前库存必须够，防止已再次售出无法反审核
            int rows = retailStockMapper.deductWithCost(
                    returns.getDepotId(), item.getSkuId(), baseQty, costAmount, now);
            if (rows == 0) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        item.getProductName() + " 退货商品已再次售出，无法反审核");
            }
            RetailStock after = retailStockMapper.selectByDepotAndSku(
                    returns.getDepotId(), item.getSkuId());

            RetailStockFlow flow = new RetailStockFlow();
            flow.setBizType(BIZ_RETURN_REVERSE);
            flow.setBizId(returns.getId());
            flow.setBizNo(returns.getReturnNo());
            flow.setDirection("OUT");
            flow.setDepotId(returns.getDepotId());
            flow.setProductId(item.getProductId());
            flow.setSkuId(item.getSkuId());
            flow.setQty(baseQty);
            flow.setPrice(unitPrice(zeroIfNull(item.getAmount()), baseQty));
            flow.setAmount(zeroIfNull(item.getAmount()));
            flow.setCostPrice(zeroIfNull(item.getCostPrice()));
            flow.setCostAmount(costAmount);
            flow.setStockQtyAfter(after == null ? BigDecimal.ZERO : zeroIfNull(after.getQty()));
            flow.setStockAmountAfter(after == null ? BigDecimal.ZERO : zeroIfNull(after.getAmount()));
            flow.setBizTime(returns.getBizDate());
            flow.setCreateTime(now);
            flows.add(flow);
        }
        retailStockFlowMapper.batchInsert(flows);
    }

    @Override
    public RetailStockVO getStock(Long depotId, Long skuId) {
        RetailStockVO vo = new RetailStockVO();
        vo.setDepotId(depotId);
        vo.setSkuId(skuId);
        RetailStock stock = retailStockMapper.selectByDepotAndSku(depotId, skuId);
        vo.setQty(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getQty()));
        vo.setAmount(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAmount()));
        vo.setAvgCost(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAvgCost()));
        return vo;
    }

    @Override
    public void ensureStockRow(Long depotId, Long skuId, LocalDateTime now) {
        retailStockMapper.ensureRow(depotId, skuId, now);
    }

    private BigDecimal unitPrice(BigDecimal amount, BigDecimal baseQty) {        if (amount == null || baseQty == null || baseQty.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return amount.divide(baseQty, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}

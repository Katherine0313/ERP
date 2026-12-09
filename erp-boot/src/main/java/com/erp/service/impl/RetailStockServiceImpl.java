package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.RetailOrder;
import com.erp.entity.RetailOrderItem;
import com.erp.entity.RetailReturn;
import com.erp.entity.RetailReturnItem;
import com.erp.entity.RetailStock;
import com.erp.mapper.RetailOrderItemMapper;
import com.erp.mapper.RetailReturnItemMapper;
import com.erp.mapper.RetailStockMapper;
import com.erp.service.RetailStockService;
import com.erp.service.StockService;
import com.erp.vo.RetailStockVO;
import com.erp.vo.StockChangeResult;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 零售库存服务。
 *
 * <p>库存增减与流水统一委托 {@link StockService}，本类只负责把零售单据翻译成库存指令，
 * 并回写明细成本与退货分摊金额。
 */
@Service
public class RetailStockServiceImpl implements RetailStockService {

    private static final String BIZ_SALE = "RETAIL_SALE";
    private static final String BIZ_SALE_REVERSE = "RETAIL_SALE_REVERSE";
    private static final String BIZ_RETURN = "RETAIL_RETURN";
    private static final String BIZ_RETURN_REVERSE = "RETAIL_RETURN_REVERSE";

    @Resource
    private RetailStockMapper retailStockMapper;
    @Resource
    private RetailOrderItemMapper retailOrderItemMapper;
    @Resource
    private RetailReturnItemMapper retailReturnItemMapper;
    @Resource
    private StockService stockService;

    @Override
    public void deduct(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now) {
        for (RetailOrderItem item : items) {
            StockChangeCmd cmd = cmd(order.getDepotId(), item.getProductId(), item.getSkuId(),
                    item.getProductName(), item.getBaseQty(), now);
            cmd.setAmount(item.getAmount());
            cmd.setUnitPrice(unitPrice(item.getAmount(), item.getBaseQty()));
            cmd.setBizType(BIZ_SALE);
            cmd.setBizId(order.getId());
            cmd.setBizNo(order.getOrderNo());
            cmd.setBizTime(order.getBizDate());

            StockChangeResult result = stockService.decrease(cmd);

            item.setCostPrice(result.getCostPrice());
            item.setCostAmount(result.getCostAmount());
            retailOrderItemMapper.updateCost(item.getId(), result.getCostPrice(),
                    result.getCostAmount(), order.getUpdatedBy(), now);
        }
    }

    @Override
    public void restore(RetailOrder order, List<RetailOrderItem> items, LocalDateTime now) {
        for (RetailOrderItem item : items) {
            StockChangeCmd cmd = cmd(order.getDepotId(), item.getProductId(), item.getSkuId(),
                    item.getProductName(), item.getBaseQty(), now);
            cmd.setAmount(item.getAmount());
            cmd.setUnitPrice(unitPrice(item.getAmount(), item.getBaseQty()));
            cmd.setCostAmount(zeroIfNull(item.getCostAmount()));
            cmd.setCostPrice(zeroIfNull(item.getCostPrice()));
            cmd.setBizType(BIZ_SALE_REVERSE);
            cmd.setBizId(order.getId());
            cmd.setBizNo(order.getOrderNo());
            cmd.setBizTime(order.getBizDate());

            stockService.increase(cmd);
        }
    }

    @Override
    public void returnIn(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now) {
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
            BigDecimal baseQty = toBigDecimal(item.getBaseQty());
            BigDecimal costPrice = avgCost.setScale(4, RoundingMode.HALF_UP);
            BigDecimal costAmount = baseQty.multiply(avgCost).setScale(6, RoundingMode.HALF_UP);

            StockChangeCmd cmd = cmd(returns.getDepotId(), item.getProductId(), item.getSkuId(),
                    item.getProductName(), item.getBaseQty(), now);
            cmd.setAmount(zeroIfNull(item.getAmount()));
            cmd.setUnitPrice(unitPrice(zeroIfNull(item.getAmount()), item.getBaseQty()));
            cmd.setCostPrice(costPrice);
            cmd.setCostAmount(costAmount);
            cmd.setBizType(BIZ_RETURN);
            cmd.setBizId(returns.getId());
            cmd.setBizNo(returns.getReturnNo());
            cmd.setBizTime(returns.getBizDate());

            stockService.increase(cmd);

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
        }
    }

    @Override
    public void returnReverse(RetailReturn returns, List<RetailReturnItem> items, LocalDateTime now) {
        for (RetailReturnItem item : items) {
            BigDecimal baseQty = toBigDecimal(item.getBaseQty());
            StockChangeCmd cmd = cmd(returns.getDepotId(), item.getProductId(), item.getSkuId(),
                    item.getProductName(), item.getBaseQty(), now);
            cmd.setAmount(zeroIfNull(item.getAmount()));
            cmd.setUnitPrice(unitPrice(zeroIfNull(item.getAmount()), item.getBaseQty()));
            cmd.setCostPrice(zeroIfNull(item.getCostPrice()));
            cmd.setCostAmount(zeroIfNull(item.getCostAmount()));
            // 条件更新：当前库存必须够，防止已再次售出无法反审核
            cmd.setShortageMessage("退货商品已再次售出，无法反审核");
            cmd.setBizType(BIZ_RETURN_REVERSE);
            cmd.setBizId(returns.getId());
            cmd.setBizNo(returns.getReturnNo());
            cmd.setBizTime(returns.getBizDate());

            stockService.decrease(cmd);
        }
    }

    @Override
    public RetailStockVO getStock(Long depotId, Long skuId) {
        RetailStockVO vo = new RetailStockVO();
        vo.setDepotId(depotId);
        vo.setSkuId(skuId);
        RetailStock stock = retailStockMapper.selectByDepotAndSku(depotId, skuId);
        vo.setQty(stock == null ? 0L : zeroIfNull(stock.getQty()));
        vo.setAmount(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAmount()));
        vo.setAvgCost(stock == null ? BigDecimal.ZERO : zeroIfNull(stock.getAvgCost()));
        return vo;
    }

    @Override
    public void ensureStockRow(Long depotId, Long skuId, LocalDateTime now) {
        stockService.ensureRow(depotId, skuId, now);
    }

    private StockChangeCmd cmd(Long depotId, Long productId, Long skuId, String productName,
                               Long baseQty, LocalDateTime now) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setProductName(productName);
        cmd.setBaseQty(baseQty);
        cmd.setNow(now);
        return cmd;
    }

    private BigDecimal unitPrice(BigDecimal amount, Long qty) {
        if (amount == null || qty == null || qty == 0L) {
            return BigDecimal.ZERO;
        }
        return amount.divide(BigDecimal.valueOf(qty), 6, RoundingMode.HALF_UP);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal toBigDecimal(Long value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }
}

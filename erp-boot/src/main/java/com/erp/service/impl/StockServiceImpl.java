package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.RetailStock;
import com.erp.entity.RetailStockFlow;
import com.erp.helper.SysConfigCache;
import com.erp.mapper.StockFlowMapper;
import com.erp.mapper.StockMapper;
import com.erp.service.StockService;
import com.erp.vo.StockChangeResult;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 库存变动实现。
 *
 * <p>所有库存变动只在这里落库：改结存 + 写流水成对出现，调用方负责事务边界。
 * 流水一律记「本次变动量」，期初/调整也按增量拆成 IN / OUT，保证台账可以直接求和对账。
 *
 * <p>系统配置里的三个库存开关在这里生效：
 * <ul>
 *   <li>stock.in.out.auto：关闭后业务单据不再自动记账，仅期初/调整仍记账</li>
 *   <li>stock.allow.negative：开启后出库不再校验可用数量</li>
 *   <li>stock.moving.average.price：关闭后入库不再重算移动加权均价</li>
 * </ul>
 */
@Service
public class StockServiceImpl implements StockService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final String DIRECTION_IN = "IN";
    private static final String DIRECTION_OUT = "OUT";
    private static final String DEFAULT_SHORTAGE_MESSAGE = "库存不足";

    /** 系统配置键 */
    private static final String CFG_AUTO_STOCK = "stock.in.out.auto";
    private static final String CFG_ALLOW_NEGATIVE = "stock.allow.negative";
    private static final String CFG_MOVING_AVERAGE = "stock.moving.average.price";

    /** 手工记账类型：不受「出入库自动记账」开关影响，否则期初与调整将无法录入 */
    private static final Set<String> MANUAL_BIZ_TYPES = Set.of("OPENING", "ADJUST");

    /** 流水业务类型白名单；新增单据类型时同步补充 */
    private static final Set<String> BIZ_TYPES = Set.of(
            "RETAIL_SALE", "RETAIL_SALE_REVERSE", "RETAIL_RETURN", "RETAIL_RETURN_REVERSE",
            "OPENING", "ADJUST",
            "PURCHASE_IN", "PURCHASE_IN_REVERSE", "PURCHASE_RETURN", "PURCHASE_RETURN_REVERSE",
            "OTHER_IN", "OTHER_IN_REVERSE",
            "OTHER_OUT", "OTHER_OUT_REVERSE",
            "TRANSFER_OUT", "TRANSFER_IN", "TRANSFER_OUT_REVERSE", "TRANSFER_IN_REVERSE",
            "CHECK", "CHECK_REVERSE",
            "SALES_OUT", "SALES_OUT_REVERSE", "SALES_RETURN");

    @Resource
    private StockMapper stockMapper;
    @Resource
    private StockFlowMapper stockFlowMapper;
    @Resource
    private SysConfigCache sysConfigCache;

    @Override
    public void ensureRow(Long depotId, Long skuId, LocalDateTime now) {
        if (depotId == null || skuId == null) {
            throw badRequest("仓库与 SKU 不能为空");
        }
        stockMapper.ensureRow(depotId, skuId, now == null ? LocalDateTime.now() : now);
    }

    @Override
    public StockChangeResult increase(StockChangeCmd cmd) {
        validate(cmd);
        if (skipAutoAccounting(cmd)) {
            return currentResult(cmd);
        }
        LocalDateTime now = now(cmd);
        BigDecimal baseQty = toBigDecimal(cmd.getBaseQty());
        BigDecimal costAmount = resolveInCost(cmd, baseQty);

        stockMapper.ensureRow(cmd.getDepotId(), cmd.getSkuId(), now);
        // 关闭移动加权平均时只累加金额，不重算均价
        int rows = useMovingAverage()
                ? stockMapper.increase(cmd.getDepotId(), cmd.getSkuId(),
                        baseQty.longValueExact(), costAmount, now)
                : stockMapper.increaseKeepAvgCost(cmd.getDepotId(), cmd.getSkuId(),
                        baseQty.longValueExact(), costAmount, now);
        if (rows == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, name(cmd) + " 库存记录不存在，无法入库");
        }

        RetailStock after = selectStock(cmd);
        StockChangeResult result = buildResult(after, baseQty, costAmount);

        BigDecimal flowPrice = cmd.getUnitPrice() != null
                ? cmd.getUnitPrice() : unitPrice(flowAmount(cmd, costAmount), baseQty);
        writeFlow(cmd, DIRECTION_IN, baseQty, flowAmount(cmd, costAmount), flowPrice,
                result.getCostPrice(), costAmount, result, now);
        return result;
    }

    @Override
    public StockChangeResult decrease(StockChangeCmd cmd) {
        validate(cmd);
        if (skipAutoAccounting(cmd)) {
            return currentResult(cmd);
        }
        LocalDateTime now = now(cmd);
        BigDecimal baseQty = toBigDecimal(cmd.getBaseQty());

        RetailStock before = selectStock(cmd);
        BigDecimal avgCost = before == null ? ZERO : zeroIfNull(before.getAvgCost());
        BigDecimal costAmount = cmd.getCostAmount() != null
                ? scale6(cmd.getCostAmount()) : scale6(baseQty.multiply(avgCost));
        BigDecimal costPrice = cmd.getCostPrice() != null
                ? scale4(cmd.getCostPrice()) : scale4(avgCost);

        // 允许负库存时不做数量校验，否则走条件更新防超卖
        int rows = allowNegativeStock()
                ? stockMapper.decreaseAllowNegative(cmd.getDepotId(), cmd.getSkuId(),
                        baseQty.longValueExact(), costAmount, now)
                : stockMapper.decrease(cmd.getDepotId(), cmd.getSkuId(),
                        baseQty.longValueExact(), costAmount, now);
        if (rows == 0) {
            if (allowNegativeStock()) {
                throw new BusinessException(HttpStatus.CONFLICT, name(cmd) + " 库存记录不存在，无法出库");
            }
            String shortage = cmd.getShortageMessage() == null
                    ? DEFAULT_SHORTAGE_MESSAGE : cmd.getShortageMessage();
            throw new BusinessException(HttpStatus.BAD_REQUEST, name(cmd) + " " + shortage);
        }

        RetailStock after = selectStock(cmd);
        StockChangeResult result = buildResult(after, baseQty, costAmount);
        result.setCostPrice(costPrice);
        result.setCostAmount(costAmount);

        BigDecimal flowPrice = cmd.getUnitPrice() != null
                ? cmd.getUnitPrice() : unitPrice(flowAmount(cmd, costAmount), baseQty);
        writeFlow(cmd, DIRECTION_OUT, baseQty, flowAmount(cmd, costAmount), flowPrice,
                costPrice, costAmount, result, now);
        return result;
    }

    @Override
    public StockChangeResult adjustTo(StockChangeCmd cmd) {
        validate(cmd);
        if (skipAutoAccounting(cmd)) {
            return currentResult(cmd);
        }
        LocalDateTime now = now(cmd);
        BigDecimal targetQty = toBigDecimal(cmd.getTargetQty());
        if (targetQty.signum() < 0) {
            throw badRequest("调整后数量不能为负");
        }
        BigDecimal targetAmount = scale6(zeroIfNull(cmd.getTargetAmount()));

        stockMapper.ensureRow(cmd.getDepotId(), cmd.getSkuId(), now);
        RetailStock before = selectStock(cmd);
        BigDecimal beforeQty = before == null ? ZERO : toBigDecimal(before.getQty());
        BigDecimal beforeAmount = before == null ? ZERO : zeroIfNull(before.getAmount());

        int rows = stockMapper.adjust(cmd.getDepotId(), cmd.getSkuId(),
                targetQty.longValueExact(), targetAmount, now);
        if (rows == 0) {
            throw badRequest("库存行不存在，无法调整");
        }

        RetailStock after = selectStock(cmd);
        StockChangeResult result = buildResult(after, targetQty, targetAmount);
        BigDecimal avgCost = after == null ? ZERO : zeroIfNull(after.getAvgCost());
        result.setAvgCost(avgCost);
        result.setCostPrice(scale4(avgCost));
        result.setCostAmount(targetAmount);

        // 期初/调整按「本次增量」记流水，方向随增减变化，保证台账求和等于结存
        BigDecimal diffQty = targetQty.subtract(beforeQty);
        BigDecimal diffAmount = targetAmount.subtract(beforeAmount);
        int sign = diffQty.signum() != 0 ? diffQty.signum() : diffAmount.signum();
        writeFlow(cmd, sign > 0 ? DIRECTION_IN : DIRECTION_OUT,
                diffQty.abs(), diffAmount.abs(), unitPrice(diffAmount.abs(), diffQty.abs()),
                scale4(avgCost), diffAmount.abs(), result, now);
        return result;
    }

    /** 出入库自动记账关闭时，业务单据直接跳过库存变更（期初/调整除外） */
    private boolean skipAutoAccounting(StockChangeCmd cmd) {
        boolean auto = sysConfigCache.getBool(CFG_AUTO_STOCK, true);
        if (auto) {
            return false;
        }
        return !MANUAL_BIZ_TYPES.contains(cmd.getBizType());
    }

    /** 返回不变动库存的当前结存结果，供跳过记账时保持调用方逻辑一致 */
    private StockChangeResult currentResult(StockChangeCmd cmd) {
        RetailStock stock = selectStock(cmd);
        BigDecimal avgCost = stock == null ? ZERO : zeroIfNull(stock.getAvgCost());
        StockChangeResult result = new StockChangeResult();
        result.setQtyAfter(stock == null ? 0L : zeroIfNull(stock.getQty()));
        result.setAmountAfter(stock == null ? ZERO : zeroIfNull(stock.getAmount()));
        result.setAvgCost(avgCost);
        result.setCostAmount(ZERO);
        result.setCostPrice(scale4(avgCost));
        return result;
    }

    private boolean useMovingAverage() {
        return sysConfigCache.getBool(CFG_MOVING_AVERAGE, true);
    }

    private boolean allowNegativeStock() {
        return sysConfigCache.getBool(CFG_ALLOW_NEGATIVE, false);
    }

    /** 入库成本：显式给定优先，其次业务单价，最后按当前均价 */
    private BigDecimal resolveInCost(StockChangeCmd cmd, BigDecimal baseQty) {
        if (cmd.getCostAmount() != null) {
            return scale6(cmd.getCostAmount());
        }
        if (cmd.getUnitPrice() != null) {
            return scale6(baseQty.multiply(cmd.getUnitPrice()));
        }
        RetailStock before = selectStock(cmd);
        BigDecimal avgCost = before == null ? ZERO : zeroIfNull(before.getAvgCost());
        return scale6(baseQty.multiply(avgCost));
    }

    private BigDecimal flowAmount(StockChangeCmd cmd, BigDecimal costAmount) {
        return cmd.getAmount() != null ? cmd.getAmount() : costAmount;
    }

    private StockChangeResult buildResult(RetailStock stock, BigDecimal baseQty, BigDecimal costAmount) {
        StockChangeResult result = new StockChangeResult();
        result.setQtyAfter(stock == null ? 0L : zeroIfNull(stock.getQty()));
        result.setAmountAfter(stock == null ? ZERO : zeroIfNull(stock.getAmount()));
        result.setAvgCost(stock == null ? ZERO : zeroIfNull(stock.getAvgCost()));
        result.setCostAmount(costAmount);
        result.setCostPrice(baseQty.signum() == 0 ? ZERO
                : costAmount.divide(baseQty, 4, RoundingMode.HALF_UP));
        return result;
    }

    private void writeFlow(StockChangeCmd cmd, String direction, BigDecimal qty,
                           BigDecimal flowAmount, BigDecimal flowPrice,
                           BigDecimal costPrice, BigDecimal costAmount,
                           StockChangeResult result, LocalDateTime now) {
        RetailStockFlow flow = new RetailStockFlow();
        flow.setBizType(cmd.getBizType());
        flow.setBizId(cmd.getBizId());
        flow.setBizNo(cmd.getBizNo());
        flow.setDirection(direction);
        flow.setDepotId(cmd.getDepotId());
        flow.setProductId(cmd.getProductId());
        flow.setSkuId(cmd.getSkuId());
        flow.setQty(qty.longValueExact());
        flow.setPrice(flowPrice);
        flow.setAmount(flowAmount);
        flow.setCostPrice(costPrice);
        flow.setCostAmount(costAmount);
        flow.setStockQtyAfter(result.getQtyAfter());
        flow.setStockAmountAfter(result.getAmountAfter());
        flow.setBizTime(cmd.getBizTime() == null ? now : cmd.getBizTime());
        flow.setRemark(cmd.getRemark());
        flow.setCreateTime(now);
        stockFlowMapper.insert(flow);
    }

    private RetailStock selectStock(StockChangeCmd cmd) {
        return stockMapper.selectByDepotAndSku(cmd.getDepotId(), cmd.getSkuId());
    }

    private void validate(StockChangeCmd cmd) {
        if (cmd == null) {
            throw badRequest("库存变更参数不能为空");
        }
        if (cmd.getDepotId() == null || cmd.getSkuId() == null) {
            throw badRequest("仓库与 SKU 不能为空");
        }
        if (cmd.getBizType() == null || !BIZ_TYPES.contains(cmd.getBizType())) {
            throw badRequest("不支持的库存流水类型：" + cmd.getBizType());
        }
        if (cmd.getTargetQty() != null) {
            if (cmd.getTargetQty() < 0) {
                throw badRequest("调整后数量不能为负");
            }
            return;
        }
        if (cmd.getBaseQty() == null || cmd.getBaseQty() <= 0) {
            throw badRequest("变动数量必须大于 0");
        }
    }

    private LocalDateTime now(StockChangeCmd cmd) {
        return cmd.getNow() == null ? LocalDateTime.now() : cmd.getNow();
    }

    private String name(StockChangeCmd cmd) {
        return cmd.getProductName() == null ? "商品" : cmd.getProductName();
    }

    private BigDecimal unitPrice(BigDecimal amount, BigDecimal qty) {
        if (amount == null || qty == null || qty.signum() == 0) {
            return ZERO;
        }
        return amount.divide(qty, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal scale4(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal scale6(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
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

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}

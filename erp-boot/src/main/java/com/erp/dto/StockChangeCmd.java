package com.erp.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存变更入参。
 *
 * <p>{@code depotId} 必须是已解析的真实仓库 ID（调用方先过 {@code DepotService#resolveDepotId}），
 * Service 内部不再兜底 null / 0。
 */
@Data
public class StockChangeCmd {

    private Long depotId;
    private Long productId;
    private Long skuId;
    /** 商品名称快照，仅用于库存不足等错误提示 */
    private String productName;

    /** 变动数量（基本单位，正数）；adjustTo 使用 targetQty */
    private BigDecimal baseQty;

    /** 业务单价，写流水 price；为空时按 amount / baseQty 反算 */
    private BigDecimal unitPrice;
    /** 业务金额，写流水 amount；为空时按成本金额 */
    private BigDecimal amount;
    /** 成本单价；出库为空时按当前移动加权均价 */
    private BigDecimal costPrice;
    /** 成本金额；为空时按 unitPrice 或当前均价计算 */
    private BigDecimal costAmount;

    /** 库存不足时的提示语，默认「库存不足」 */
    private String shortageMessage;

    /** adjustTo 专用：目标数量与目标金额 */
    private BigDecimal targetQty;
    private BigDecimal targetAmount;

    private String bizType;
    private Long bizId;
    private String bizNo;
    private LocalDateTime bizTime;
    private String remark;

    /** 操作时间，为空取当前时间 */
    private LocalDateTime now;
    private Long operator;
}

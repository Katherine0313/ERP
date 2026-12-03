package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 零售库存期初 / 调整 入参。 */
@Data
public class RetailStockAdjustDTO {

    @NotNull(message = "仓库不能为空")
    private Long depotId;

    /** OPENING 期初 / ADJUST 调整 */
    @NotNull(message = "业务类型不能为空")
    private String bizType;

    /** ABSOLUTE 按调整后录入（默认）/ DELTA 按增减量录入 */
    private String adjustMode;

    @Valid
    @NotEmpty(message = "请至少录入一个 SKU")
    private List<Item> items;

    @Data
    public static class Item {
        @NotNull(message = "SKU 不能为空")
        private Long skuId;

        /** 调整后数量；adjustMode=DELTA 时表示增减量（可为负） */
        @NotNull(message = "调整后数量不能为空")
        private BigDecimal targetQty;

        /** 调整后金额；可空则按 targetQty * 当前 avg_cost 推算（调整时）或 0（期初时） */
        private BigDecimal targetAmount;

        /** 调整原因 */
        private String remark;
    }
}

package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 销售退货明细入参，只允许指定源明细与退回数量。 */
@Data
public class SaleReturnItemDTO {

    @NotNull(message = "源订单明细不能为空")
    private Long sourceItemId;

    @NotNull(message = "退货数量不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "退货数量必须大于0")
    private BigDecimal qty;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    /** 电商售后明细退款金额；仅电商拉取时内部使用，手工退货不传 */
    private BigDecimal refundAmount;
}

package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 订单费用入参：运费 / 保险费，计入应收总额。 */
@Data
public class SaleOrderFeeDTO {

    @NotBlank(message = "费用类型不能为空")
    private String feeType;

    @NotNull(message = "费用金额不能为空")
    @DecimalMin(value = "0", message = "费用金额不能为负数")
    private BigDecimal amount;

    @Size(max = 32, message = "费用来源不能超过32个字符")
    private String source;
}

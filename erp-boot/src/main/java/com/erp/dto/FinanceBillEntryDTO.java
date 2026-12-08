package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 资金单账户分录入参。 */
@Data
public class FinanceBillEntryDTO {

    @NotNull(message = "账户不能为空")
    private Long accountId;

    @NotBlank(message = "收支方向不能为空")
    private String direction;

    @NotNull(message = "分录金额不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "分录金额必须大于0")
    private BigDecimal amount;

    @Size(max = 500, message = "分录备注不能超过500个字符")
    private String remark;
}

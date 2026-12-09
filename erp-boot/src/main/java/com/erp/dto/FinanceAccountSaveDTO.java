package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 账户新增/修改入参。 */
@Data
public class FinanceAccountSaveDTO {

    @NotBlank(message = "账户名称不能为空")
    @Size(max = 64, message = "账户名称不能超过64个字符")
    private String accountName;

    @NotBlank(message = "账户类型不能为空")
    @Size(max = 20, message = "账户类型长度不能超过20个字符")
    private String accountType;

    @NotNull(message = "期初余额不能为空")
    private BigDecimal openingAmount;

    private String status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}

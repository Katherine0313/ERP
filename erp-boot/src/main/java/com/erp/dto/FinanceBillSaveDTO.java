package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 资金单新增、修改入参。 */
@Data
public class FinanceBillSaveDTO {

    @NotBlank(message = "资金单类型不能为空")
    private String billType;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private Long customerId;
    private Long inoutItemId;
    private String sourceType;
    private Long sourceId;
    private String sourceKey;

    @Size(max = 64, message = "请求幂等键不能超过64个字符")
    private String clientRequestId;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @NotEmpty(message = "账户分录不能为空")
    @Valid
    private List<FinanceBillEntryDTO> entries;
}

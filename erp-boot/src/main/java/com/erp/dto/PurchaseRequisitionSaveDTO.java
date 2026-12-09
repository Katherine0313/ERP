package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 请购单新增/修改入参。 */
@Data
public class PurchaseRequisitionSaveDTO {

    @Size(max = 64, message = "需求部门不能超过64个字符")
    private String deptName;

    @Size(max = 50, message = "申请人不能超过50个字符")
    private String applyName;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private LocalDateTime expectDate;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<PurchaseItemDTO> items;
}

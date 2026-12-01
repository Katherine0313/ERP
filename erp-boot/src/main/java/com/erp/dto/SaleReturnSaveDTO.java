package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/** 销售退货新增/修改入参。 */
@Data
public class SaleReturnSaveDTO {

    @NotNull(message = "源销售订单不能为空")
    private Long sourceOrderId;

    @NotNull(message = "业务日期不能为空")
    private LocalDate bizDate;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @NotEmpty(message = "退货明细不能为空")
    @Valid
    private List<SaleReturnItemDTO> items;

    /** 可选；为空时由后端按规则生成保险费/运费退还金额 */
    @Valid
    private List<SaleReturnFeeDTO> fees;
}

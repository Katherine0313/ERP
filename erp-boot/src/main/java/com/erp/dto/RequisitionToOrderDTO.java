package com.erp.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/** 请购单转采购订单入参：请购单本身没有供应商，转单时指定。 */
@Data
public class RequisitionToOrderDTO {

    @NotNull(message = "供应商不能为空")
    private Long supplierId;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private LocalDateTime expectDate;

    private String remark;
}

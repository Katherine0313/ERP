package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购订单新增/修改入参。 */
@Data
public class PurchaseOrderSaveDTO {

    @NotNull(message = "供应商不能为空")
    private Long supplierId;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private LocalDateTime expectDate;

    /** 整单优惠金额 */
    private BigDecimal discountAmount;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** MANUAL手工 / REQUISITION请购单；不传按 MANUAL */
    private String sourceType;

    private Long sourceId;
    private String sourceNo;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<PurchaseItemDTO> items;
}

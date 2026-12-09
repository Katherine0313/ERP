package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购入库新增/修改入参。 */
@Data
public class PurchaseInSaveDTO {

    /** 供应商可空；关联订单时以订单供应商为准 */
    private Long supplierId;

    /** 来源采购订单 id，可空 */
    private Long orderId;

    private String orderNo;

    /** 仓库 id，为空或 0 走默认仓 */
    private Long depotId;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private BigDecimal discountAmount;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** MANUAL手工 / ORDER采购订单；不传按 MANUAL */
    private String sourceType;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<PurchaseItemDTO> items;
}

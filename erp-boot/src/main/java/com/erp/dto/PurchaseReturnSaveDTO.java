package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 采购退货新增/修改入参。 */
@Data
public class PurchaseReturnSaveDTO {

    /** 供应商可空；关联入库单时以入库单供应商为准 */
    private Long supplierId;

    /** 原采购入库单 id，可空 */
    private Long inId;

    private String inNo;

    /** 出库仓 id，为空或 0 走默认仓；关联入库单时默认取原入库仓 */
    private Long depotId;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    private BigDecimal discountAmount;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** MANUAL手工 / IN采购入库；不传按 MANUAL */
    private String sourceType;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<PurchaseItemDTO> items;
}

package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 库存单据新增/修改入参。 */
@Data
public class StockBillSaveDTO {

    /** PURCHASE_IN / OTHER_IN / OTHER_OUT */
    @NotBlank(message = "单据类型不能为空")
    private String billType;

    @NotNull(message = "业务日期不能为空")
    private LocalDateTime bizDate;

    /** 仓库 id，为空或 0 走默认仓 */
    private Long depotId;

    /** 调入仓，仅调拨单使用 */
    private Long toDepotId;

    /** 来源类型，销售出库单传 SALES_ORDER */
    @Size(max = 20, message = "来源类型不能超过20个字符")
    private String sourceType;

    /** 来源单据 id，销售出库单必填 */
    private Long sourceId;

    /** 来源单据号快照 */
    @Size(max = 32, message = "来源单号不能超过32个字符")
    private String sourceNo;

    @Size(max = 128, message = "对方名称不能超过128个字符")
    private String partnerName;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;

    /** 前端幂等键 */
    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** 保存后立即审核 */
    private Boolean auditImmediately;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<StockBillItemDTO> items;
}

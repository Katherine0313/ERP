package com.erp.integration.ecommerce.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SalesSyncReconcile {

    @Schema(description = "主键ID")
    private Long id;
    @Schema(description = "来源系统")
    private String sourceSystem;
    @Schema(description = "对账业务日期")
    private LocalDate businessDate;
    @Schema(description = "预期订单数")
    private Integer expectedCount;
    @Schema(description = "实际订单数")
    private Integer actualCount;
    @Schema(description = "不一致数量")
    private Integer mismatchCount;
    @Schema(description = "不一致明细（JSON）")
    private String detailJson;
    @Schema(description = "对账状态")
    private String status;
    @Schema(description = "对账开始时间")
    private LocalDateTime startTime;
    @Schema(description = "对账结束时间")
    private LocalDateTime endTime;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}

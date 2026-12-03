package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 零售退货单新增/修改入参。 */
@Data
public class RetailReturnSaveDTO {

    /** ORDER 有原单退货（默认）/ NONE 无原单退货 */
    private String sourceType;

    /** 原零售单；sourceType=NONE 时可为空 */
    private Long sourceOrderId;

    @NotNull(message = "业务时间不能为空")
    private LocalDateTime bizDate;

    /** 经办人 */
    private Long salerId;

    /** CASH/WECHAT/ALIPAY/CARD，默认 CASH */
    private String refundMethod;

    @Size(max = 64, message = "退款流水号不能超过64个字符")
    private String refundNo;

    /** 实退金额；非现金必须等于应退合计 */
    private BigDecimal refundAmount;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;

    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** 保存后立即审核 */
    private Boolean auditImmediately;

    @NotEmpty(message = "请添加退货商品")
    @Valid
    private List<RetailReturnItemDTO> items;
}

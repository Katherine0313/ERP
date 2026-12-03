package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 零售单新增/修改入参。 */
@Data
public class RetailOrderSaveDTO {

    @NotNull(message = "业务时间不能为空")
    private LocalDateTime bizDate;

    @NotNull(message = "收银员不能为空")
    private Long salerId;

    /** 客户 id，散客可不选 */
    private Long customerId;

    /** CASH/WECHAT/ALIPAY/CARD，默认 CASH */
    private String payMethod;

    @Size(max = 64, message = "第三方流水号不能超过64个字符")
    private String transactionNo;

    /** 整单优惠金额 */
    private BigDecimal discountAmount;

    /** 实收金额 */
    private BigDecimal paidAmount;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;

    /** POS 幂等键 */
    @Size(max = 64, message = "幂等键不能超过64个字符")
    private String clientRequestId;

    /** 保存后立即审核 */
    private Boolean auditImmediately;

    @NotEmpty(message = "请添加商品")
    @Valid
    private List<RetailOrderItemDTO> items;
}

package com.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** 销售订单新增/修改入参。 */
@Data
public class SaleOrderSaveDTO {

    @NotNull(message = "客户不能为空")
    private Long customerId;

    @NotNull(message = "销售员不能为空")
    private Long salerId;

    @NotNull(message = "业务日期不能为空")
    private LocalDate bizDate;

    /** 整单优惠率(%) */
    private BigDecimal discountRate;

    /** 整单优惠金额；与优惠率同时传时以优惠金额为准 */
    private BigDecimal discountAmount;

    private BigDecimal receivedAmount;
    private BigDecimal depositAmount;

    /** 1现付 2记账 3预收 */
    private String payType;

    /** 订单渠道：MANUAL手工 / POS门店 / ECOMMERCE电商；留空默认 MANUAL */
    @Size(max = 20, message = "渠道长度不能超过20个字符")
    private String channel;

    /** 渠道侧单号，电商为平台订单号 */
    @Size(max = 64, message = "渠道单号长度不能超过64个字符")
    private String channelOrderNo;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    @NotEmpty(message = "订单明细不能为空")
    @Valid
    private List<SaleOrderItemDTO> items;

    /** 运费 / 保险费，计入应收总额；无费用时为空 */
    @Valid
    private List<SaleOrderFeeDTO> fees;
}

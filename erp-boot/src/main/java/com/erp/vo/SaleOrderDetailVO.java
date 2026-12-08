package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/** 销售订单详情。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SaleOrderDetailVO extends SaleOrderListVO {

    private BigDecimal discountRate;
    private BigDecimal discountAmount;
    private BigDecimal depositAmount;
    private String payType;
    /** 待退金额 = max(-应收余额, 0) */
    private BigDecimal refundDueAmount;
    /** 实际收退款资金单账户明细 */
    private List<SaleOrderPaymentVO> payments;
    private List<SaleOrderItemVO> items;
    private List<SaleOrderFeeVO> fees;
    /** 退货记录 */
    private List<SaleReturnListVO> returns;
    /** 已审核退货数量合计 */
    private BigDecimal returnedQty;
    /** 已审核退货金额合计 */
    private BigDecimal returnedAmount;
    /** 未退金额 = 订单应收 − 已退金额 */
    private BigDecimal unreturnedAmount;
}

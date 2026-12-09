package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 销售订单财务派生信息。 */
@Data
public class SaleOrderFinanceVO {

    private BigDecimal orderAmount;
    private BigDecimal receivedAmount;
    private BigDecimal debtAmount;
    private BigDecimal depositAmount;
    private BigDecimal refundDueAmount;
    private String payType;
    private List<SaleOrderPaymentVO> payments;
}

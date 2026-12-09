package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 供应商对账单（一期为采购往来：期初 + 入库 - 退货）。 */
@Data
public class SupplierStatementVO {

    private Long supplierId;
    private String supplierName;
    /** 供应商档案上的建账期初应付 */
    private BigDecimal beginNeedPay;
    /** 期初应付 = 建账期初 + 期间开始前累计（入库 - 退货） */
    private BigDecimal openingPayable;
    private BigDecimal periodInAmount;
    private BigDecimal periodReturnAmount;
    /** 本期付款，一期恒为 0 */
    private BigDecimal periodPaidAmount;
    /** 期末应付 = 期初 + 入库 - 退货 - 付款 */
    private BigDecimal closingPayable;
    private List<SupplierStatementRecordVO> records;
}

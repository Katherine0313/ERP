package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 库存单据明细行。 */
@Data
public class StockBillItemVO {

    private Long id;
    private Long billId;
    private Integer lineNo;
    private Long productId;
    private Long skuId;
    private String skuCode;
    private String barCode;
    private String productName;
    private String specText;
    private Long unitId;
    private String unitName;
    private Integer ratio;
    private Long qty;
    private Long baseQty;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private Long bookQty;
    private Long actualQty;
    private Long diffQty;
    private String remark;
}

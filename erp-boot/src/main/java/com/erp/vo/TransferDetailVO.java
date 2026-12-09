package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 调拨明细，一行显示调出仓 → 调入仓。 */
@Data
public class TransferDetailVO {

    private Long billId;
    private String billNo;
    private LocalDateTime bizDate;
    private Long fromDepotId;
    private String fromDepotName;
    private Long toDepotId;
    private String toDepotName;
    private Long skuId;
    private String skuCode;
    private String productName;
    private Long qty;
    private Long baseQty;
    private String unitName;
    private BigDecimal costPrice;
    private BigDecimal costAmount;
    private String remark;
}

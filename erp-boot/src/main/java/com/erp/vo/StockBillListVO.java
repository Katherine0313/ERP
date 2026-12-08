package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 库存单据列表行。 */
@Data
public class StockBillListVO {

    private Long id;
    private String billNo;
    private String billType;
    private LocalDateTime bizDate;
    private Long depotId;
    private String depotName;
    private Long toDepotId;
    private String toDepotName;
    private String sourceNo;
    private String partnerName;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private BigDecimal totalCostAmount;
    private String status;
    private LocalDateTime auditTime;
    private String remark;
    private LocalDateTime createTime;
}

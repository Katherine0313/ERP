package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 资金单列表行。 */
@Data
public class FinanceBillListVO {

    private Long id;
    private String billNo;
    private String billType;
    private LocalDateTime bizDate;
    private Long customerId;
    private String customerName;
    private Long inoutItemId;
    private String inoutItemName;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime auditTime;
    private LocalDateTime reverseTime;
    private String remark;
    private LocalDateTime createTime;
}

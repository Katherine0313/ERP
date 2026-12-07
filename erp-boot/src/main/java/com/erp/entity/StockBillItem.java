package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 库存单据明细，对应 stock_bill_item。明细不软删，编辑时物理删除后重建。 */
@Data
public class StockBillItem {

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
    private BigDecimal ratio;
    /** 录入单位数量 */
    private BigDecimal qty;
    /** 基本单位数量 */
    private BigDecimal baseQty;
    /** 入库价 / 出库价（业务价） */
    private BigDecimal price;
    /** 行金额 = qty × price */
    private BigDecimal amount;
    /** 成本单价，审核后回填 */
    private BigDecimal costPrice;
    /** 成本金额，审核后回填 */
    private BigDecimal costAmount;
    /** 账面数量，仅盘点单 */
    private BigDecimal bookQty;
    /** 实盘数量，仅盘点单 */
    private BigDecimal actualQty;
    /** 盈亏数量，仅盘点单 */
    private BigDecimal diffQty;
    private String remark;
    private LocalDateTime createTime;
}

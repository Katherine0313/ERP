package com.erp.dto;

import lombok.Data;

import java.time.LocalDate;

/** 采购单据分页查询条件，请购单/订单/入库/退货共用。 */
@Data
public class PurchaseBillQueryDTO {

    /** 单号 / 供应商名称 / 来源单号模糊匹配 */
    private String keyword;

    /** 0草稿 1已审核 2已作废 */
    private String status;

    private Long supplierId;

    /** 仅入库/退货使用 */
    private Long depotId;

    private LocalDate bizDateStart;
    private LocalDate bizDateEnd;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

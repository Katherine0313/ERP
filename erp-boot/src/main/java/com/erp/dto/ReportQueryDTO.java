package com.erp.dto;

import lombok.Data;

import java.time.LocalDate;

/** 报表汇总查询条件，库存/采购/销售/资金报表共用。 */
@Data
public class ReportQueryDTO {

    /** 业务日期起（含），为空默认近 30 天 */
    private LocalDate startDate;

    /** 业务日期止（含），为空默认今天 */
    private LocalDate endDate;

    private Long depotId;
    private Long supplierId;
    private Long customerId;
    private Long accountId;
    private Long categoryId;
    private Long skuId;
    private Long productId;

    /** 单号 / 商品名称 / SKU 编码 / 往来单位名称 */
    private String keyword;

    /** 分组维度：SKU / PRODUCT / CATEGORY / DEPOT，默认 SKU */
    private String groupBy;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

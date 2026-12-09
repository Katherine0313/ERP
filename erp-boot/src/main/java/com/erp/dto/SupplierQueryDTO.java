package com.erp.dto;

import lombok.Data;

/** 供应商分页查询条件。 */
@Data
public class SupplierQueryDTO {

    /** 名称 / 编号 / 联系人 / 手机号模糊匹配 */
    private String keyword;

    /** 1企业 2个人 */
    private String supplierType;

    /** GOODS/MATERIAL/SERVICE/OTHER */
    private String supplierCategory;

    private Boolean enabled;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

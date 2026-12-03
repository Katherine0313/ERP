package com.erp.dto;

import lombok.Data;

/** 客户分页与导出查询条件。 */
@Data
public class CustomerQueryDTO {

    /** 名称 / 编号 / 公司全称 / 联系人 / 手机号模糊匹配 */
    private String keyword;

    /** 客户类型：1企业客户 2个人客户 */
    private String customerType;

    /** 客户分类：RETAIL/WHOLESALE/CORP/INTERNAL */
    private String customerCategory;

    private String customerLevel;
    private Boolean enabled;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

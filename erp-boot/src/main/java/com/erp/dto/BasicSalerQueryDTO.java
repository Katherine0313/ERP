package com.erp.dto;

import lombok.Data;

/** 销售员分页查询条件。 */
@Data
public class BasicSalerQueryDTO {

    /** 姓名 / 手机号 / 邮箱模糊匹配 */
    private String keyword;

    private Boolean enabled;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

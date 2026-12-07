package com.erp.dto;

import lombok.Data;

/** 仓库档案分页查询条件。 */
@Data
public class DepotQueryDTO {

    /** 编码 / 名称 / 负责人 / 地址模糊匹配 */
    private String keyword;

    /** WAREHOUSE / STORE / VIRTUAL */
    private String depotType;

    private Boolean enabled;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}

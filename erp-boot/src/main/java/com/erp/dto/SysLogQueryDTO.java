package com.erp.dto;

import lombok.Data;

import java.time.LocalDate;

/** 日志分页查询条件。 */
@Data
public class SysLogQueryDTO {

    /** 关键字：账号 / 操作人 / 模块 */
    private String keyword;

    /** 模块名 */
    private String module;

    /** 结果：0 成功 1 失败 */
    private Integer status;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}

package com.erp.dto;

import lombok.Data;

import java.util.List;

/** 用户分页查询条件。 */
@Data
public class SysUserQueryDTO {

    /** 账号 / 姓名 / 手机号关键字 */
    private String keyword;

    /** 部门 id，查询时含其全部子部门 */
    private Long deptId;

    /** 内部使用：由 Service 根据 deptId 递归出的部门 id 集合，不接收前端入参 */
    private List<Long> deptIds;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}

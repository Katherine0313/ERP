package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 部门，对应 sys_dept。树结构用 parent_id 自关联。 */
@Data
public class SysDept {

    private Long id;

    /** 租户 id；当前单租户恒为 0 */
    private Long tenantId;

    /** 上级部门 id，0 表示根 */
    private Long parentId;

    /** 部门编码 */
    private String deptCode;

    /** 部门名称 */
    private String deptName;

    /** 负责人 */
    private String leader;

    /** 联系电话 */
    private String phone;

    /** 排序，越小越前 */
    private Integer sort;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private String remark;

    /** '0' 未删除 '1' 已删除 */
    private String deleteFlag;

    /** 软删令牌 */
    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

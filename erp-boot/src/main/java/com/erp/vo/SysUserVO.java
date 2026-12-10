package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 用户视图，列表与详情共用。 */
@Data
public class SysUserVO {

    private Long id;

    private String username;

    private String name;

    private String phone;

    private String email;

    private Long deptId;

    private String deptName;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private Integer canModifyPrice;

    private LocalDateTime lastLoginTime;

    private String lastLoginIp;

    private String remark;

    private LocalDateTime createTime;

    /** 详情返回：已分配的角色 id */
    private List<Long> roleIds;

    /** 详情返回：已分配的角色名称 */
    private List<String> roleNames;
}

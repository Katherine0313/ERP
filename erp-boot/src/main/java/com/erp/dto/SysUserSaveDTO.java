package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 用户新增/修改入参。密码只在新增时生效。 */
@Data
public class SysUserSaveDTO {

    @NotBlank(message = "登录账号不能为空")
    @Size(max = 50, message = "登录账号不能超过50个字符")
    private String username;

    /** 新增时必填；修改时不传表示不改密码 */
    @Size(min = 6, max = 20, message = "密码长度需为 6-20 位")
    private String password;

    @Size(max = 50, message = "姓名不能超过50个字符")
    private String name;

    @Size(max = 20, message = "手机号不能超过20个字符")
    private String phone;

    @Size(max = 100, message = "邮箱不能超过100个字符")
    private String email;

    /** 所属部门 id */
    private Long deptId;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    /** 是否允许零售改价：1 允许 0 不允许 */
    private Integer canModifyPrice;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    /** 角色 id 列表 */
    private List<Long> roleIds;
}

package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 菜单新增/修改入参。 */
@Data
public class SysMenuSaveDTO {

    /** 上级菜单 id，0 表示根 */
    private Long parentId;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 64, message = "菜单名称不能超过64个字符")
    private String menuName;

    /** M 目录 C 菜单 F 按钮 */
    @NotBlank(message = "菜单类型不能为空")
    private String menuType;

    @Size(max = 128, message = "权限串不能超过128个字符")
    private String perms;

    @Size(max = 128, message = "路由路径不能超过128个字符")
    private String path;

    @Size(max = 128, message = "组件路径不能超过128个字符")
    private String component;

    @Size(max = 64, message = "图标名不能超过64个字符")
    private String icon;

    private Integer sort;

    private Integer visible;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}

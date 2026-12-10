package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 菜单视图，树形结构时 children 有值。 */
@Data
public class SysMenuVO {

    private Long id;

    private Long parentId;

    private String menuName;

    /** M 目录 C 菜单 F 按钮 */
    private String menuType;

    private String perms;

    private String path;

    private String component;

    private String icon;

    private Integer sort;

    private Integer visible;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    private List<SysMenuVO> children;
}

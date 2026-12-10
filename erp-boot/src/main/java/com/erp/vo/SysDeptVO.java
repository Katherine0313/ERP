package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 部门视图，树形结构时 children 有值。 */
@Data
public class SysDeptVO {

    private Long id;

    private Long parentId;

    private String deptCode;

    private String deptName;

    private String leader;

    private String phone;

    private Integer sort;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 子部门，组树时填充 */
    private List<SysDeptVO> children;
}

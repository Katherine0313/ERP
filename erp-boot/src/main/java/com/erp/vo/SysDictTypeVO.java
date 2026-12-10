package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 字典类型视图。 */
@Data
public class SysDictTypeVO {

    private Long id;

    private String dictType;

    private String dictName;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;
}

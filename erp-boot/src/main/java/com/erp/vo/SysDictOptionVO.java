package com.erp.vo;

import lombok.Data;

/**
 * 字典下拉项：业务页面直接用这个结构，字段名与前端 dict.js 的数组字典保持一致。
 */
@Data
public class SysDictOptionVO {

    private String label;

    private String value;

    /** 列表回显色，如 success/warning */
    private String color;
}

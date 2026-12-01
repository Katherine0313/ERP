package com.erp.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 客户 Excel 导入结果。 */
@Data
public class CustomerImportResultVO {

    private int total;
    private int success;
    private int fail;
    /** 失败原因最多保留20条，避免响应过大。 */
    private List<String> messages = new ArrayList<>();
}

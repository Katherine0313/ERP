package com.erp.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 电商售后拉取结果。 */
@Data
public class SaleReturnPullResultVO {

    private String orderNo;
    private int created;
    private int skipped;
    private int failed;
    private List<String> messages = new ArrayList<>();
}

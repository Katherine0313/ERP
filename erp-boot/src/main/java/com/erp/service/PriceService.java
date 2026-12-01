package com.erp.service;

import com.erp.vo.SalePriceVO;

import java.math.BigDecimal;

/** 销售取价服务。 */
public interface PriceService {

    /** 按客户 + SKU + 单位取价。 */
    SalePriceVO suggestPrice(Long customerId, Long skuId, Long unitId);

    /**
     * 计算订单行价格。
     * 前端传了 price 就用传入值（视为不含税）；否则按客户 + SKU + 单位取价。
     */
    SalePriceVO resolvePrice(Long customerId, Long skuId, Long unitId,
                             BigDecimal price, BigDecimal taxRate);
}

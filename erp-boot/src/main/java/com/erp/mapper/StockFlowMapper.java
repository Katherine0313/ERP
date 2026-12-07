package com.erp.mapper;

import com.erp.entity.RetailStockFlow;
import org.apache.ibatis.annotations.Mapper;

/** stock_flow 写入，只给 StockService 使用；查询类 SQL 仍在 RetailStockFlowMapper。 */
@Mapper
public interface StockFlowMapper {

    int insert(RetailStockFlow flow);
}

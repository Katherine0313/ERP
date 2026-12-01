package com.erp.mapper;

import com.erp.entity.SaleOrderFee;
import com.erp.vo.SaleOrderFeeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** sales_order_fee Mapper。 */
@Mapper
public interface SaleOrderFeeMapper {

    List<SaleOrderFeeVO> selectByOrderId(@Param("orderId") Long orderId);

    int batchInsert(@Param("fees") List<SaleOrderFee> fees);

    int deleteByOrderId(@Param("orderId") Long orderId);
}

package com.erp.mapper;

import com.erp.entity.SaleReturnFee;
import com.erp.vo.SaleReturnFeeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** sales_return_fee Mapper。 */
@Mapper
public interface SaleReturnFeeMapper {

    List<SaleReturnFeeVO> selectByReturnId(@Param("returnId") Long returnId);

    int batchInsert(@Param("fees") List<SaleReturnFee> fees);

    int deleteByReturnId(@Param("returnId") Long returnId);
}

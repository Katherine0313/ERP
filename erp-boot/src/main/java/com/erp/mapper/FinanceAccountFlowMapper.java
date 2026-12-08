package com.erp.mapper;

import com.erp.dto.FinanceFlowQueryDTO;
import com.erp.entity.FinanceAccountFlow;
import com.erp.vo.FinanceAccountFlowVO;
import com.erp.vo.FinanceAccountReconciliationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FinanceAccountFlowMapper {

    List<FinanceAccountFlowVO> selectPage(@Param("query") FinanceFlowQueryDTO query,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    long countPage(@Param("query") FinanceFlowQueryDTO query);

    FinanceAccountFlow selectById(@Param("id") Long id);

    FinanceAccountFlow selectByReversedFlowId(@Param("reversedFlowId") Long reversedFlowId);

    List<FinanceAccountFlow> selectNormalByBillId(@Param("billId") Long billId);

    List<FinanceAccountFlowVO> selectDetailByBillId(@Param("billId") Long billId);

    int insert(FinanceAccountFlow flow);

    List<FinanceAccountReconciliationVO> selectAccountDiscrepancies();
}

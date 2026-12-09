package com.erp.mapper;

import com.erp.entity.FinanceSettlement;
import com.erp.vo.FinanceSettlementVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** finance_settlement Mapper。 */
@Mapper
public interface FinanceSettlementMapper {

    int insert(FinanceSettlement settlement);

    FinanceSettlement selectById(@Param("id") Long id);

    FinanceSettlement selectByIdForUpdate(@Param("id") Long id);

    int countReversalByOriginal(@Param("originalSettlementId") Long originalSettlementId);

    BigDecimal sumEffectiveByBill(@Param("billId") Long billId);

    List<FinanceSettlementVO> selectByBillId(@Param("billId") Long billId);

    int countEffectiveByBill(@Param("billId") Long billId);

    int countEffectiveByReceivable(@Param("receivableId") Long receivableId);
}

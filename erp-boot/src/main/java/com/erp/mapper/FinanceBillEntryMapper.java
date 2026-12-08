package com.erp.mapper;

import com.erp.entity.FinanceBillEntry;
import com.erp.vo.FinanceBillEntryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FinanceBillEntryMapper {

    List<FinanceBillEntry> selectByBillId(@Param("billId") Long billId);

    List<FinanceBillEntryVO> selectDetailByBillId(@Param("billId") Long billId);

    int insert(FinanceBillEntry entry);

    int markDeletedByBillId(@Param("billId") Long billId,
                            @Param("deletedToken") String deletedToken);
}

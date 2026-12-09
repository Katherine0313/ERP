package com.erp.mapper;

import com.erp.dto.ReportQueryDTO;
import com.erp.vo.AccountStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 资金类报表查询。 */
@Mapper
public interface ReportFinanceMapper {

    List<AccountStatVO> selectAccountStat(@Param("q") ReportQueryDTO query,
                                          @Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);
}

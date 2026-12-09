package com.erp.mapper;

import com.erp.dto.FinanceAccountQueryDTO;
import com.erp.entity.FinanceAccount;
import com.erp.vo.FinanceAccountListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** finance_account Mapper。 */
@Mapper
public interface FinanceAccountMapper {

    List<FinanceAccountListVO> selectPage(@Param("query") FinanceAccountQueryDTO query,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    long countPage(@Param("query") FinanceAccountQueryDTO query);

    List<FinanceAccountListVO> listOptions(@Param("accountType") String accountType,
                                           @Param("status") String status);

    FinanceAccount selectById(@Param("id") Long id);

    FinanceAccount selectByIdForUpdate(@Param("id") Long id);

    int countByName(@Param("accountName") String accountName,
                    @Param("excludeId") Long excludeId);

    int insert(FinanceAccount account);

    int update(FinanceAccount account);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    int countFlow(@Param("id") Long id);

    int countEntry(@Param("id") Long id);

    int changeBalance(@Param("id") Long id,
                      @Param("direction") String direction,
                      @Param("amount") BigDecimal amount,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);
}

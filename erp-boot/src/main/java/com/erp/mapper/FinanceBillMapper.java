package com.erp.mapper;

import com.erp.dto.FinanceBillQueryDTO;
import com.erp.entity.FinanceBill;
import com.erp.vo.FinanceBillListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FinanceBillMapper {

    List<FinanceBillListVO> selectPage(@Param("query") FinanceBillQueryDTO query,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    long countPage(@Param("query") FinanceBillQueryDTO query);

    FinanceBill selectById(@Param("id") Long id);

    FinanceBill selectByIdForUpdate(@Param("id") Long id);

    FinanceBill selectByClientRequestId(@Param("clientRequestId") String clientRequestId);

    int insert(FinanceBill bill);

    int update(FinanceBill bill);

    int audit(@Param("id") Long id,
              @Param("auditBy") Long auditBy,
              @Param("auditTime") LocalDateTime auditTime,
              @Param("updatedBy") Long updatedBy,
              @Param("updateTime") LocalDateTime updateTime);

    int reverse(@Param("id") Long id,
                @Param("reverseBy") Long reverseBy,
                @Param("reverseTime") LocalDateTime reverseTime,
                @Param("updatedBy") Long updatedBy,
                @Param("updateTime") LocalDateTime updateTime);

    int voidBill(@Param("id") Long id,
                 @Param("updatedBy") Long updatedBy,
                 @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}

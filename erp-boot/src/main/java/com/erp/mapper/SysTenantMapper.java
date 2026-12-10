package com.erp.mapper;

import com.erp.dto.SysTenantQueryDTO;
import com.erp.entity.SysTenant;
import com.erp.vo.SysTenantVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 租户 Mapper。 */
@Mapper
public interface SysTenantMapper {

    List<SysTenantVO> selectPage(@Param("query") SysTenantQueryDTO query,
                                 @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysTenantQueryDTO query);

    SysTenant selectById(@Param("id") Long id);

    int insert(SysTenant tenant);

    int update(SysTenant tenant);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    long countByCode(@Param("tenantCode") String tenantCode, @Param("excludeId") Long excludeId);
}

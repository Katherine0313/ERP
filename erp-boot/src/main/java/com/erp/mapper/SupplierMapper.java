package com.erp.mapper;

import com.erp.dto.SupplierQueryDTO;
import com.erp.entity.Supplier;
import com.erp.vo.SupplierVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** basic_supplier Mapper，SQL 位于 resources/mapper/SupplierMapper.xml。 */
@Mapper
public interface SupplierMapper {

    List<SupplierVO> selectPage(@Param("tenantId") Long tenantId,
                                @Param("query") SupplierQueryDTO query,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId,
                   @Param("query") SupplierQueryDTO query);

    List<SupplierVO> selectOptions(@Param("tenantId") Long tenantId,
                                   @Param("keyword") String keyword);

    Supplier selectById(@Param("tenantId") Long tenantId, @Param("id") Long id);

    int countByName(@Param("tenantId") Long tenantId,
                    @Param("name") String name,
                    @Param("excludeId") Long excludeId);

    int countBySort(@Param("tenantId") Long tenantId,
                    @Param("sort") Integer sort,
                    @Param("excludeId") Long excludeId);

    int selectMaxSort(@Param("tenantId") Long tenantId);

    /** 是否已被采购单据引用；大于 0 时不允许删除 */
    int countReferenced(@Param("supplierId") Long supplierId);

    int insert(Supplier supplier);

    int update(Supplier supplier);

    int updateSupplierNo(@Param("tenantId") Long tenantId,
                         @Param("id") Long id,
                         @Param("supplierNo") String supplierNo);

    int updateEnabled(@Param("tenantId") Long tenantId,
                      @Param("id") Long id,
                      @Param("enabled") Boolean enabled,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("tenantId") Long tenantId,
                   @Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}

package com.erp.integration.ecommerce.mapper;

import com.erp.integration.ecommerce.dto.EcommerceMappingOptionVO;
import com.erp.integration.ecommerce.dto.EcommerceMappingVO;
import com.erp.integration.ecommerce.entity.SalesExternalEntityMap;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SalesExternalEntityMapMapper {

    SalesExternalEntityMap selectEnabled(@Param("sourceSystem") String sourceSystem,
                                         @Param("entityType") String entityType,
                                         @Param("sourceKey") String sourceKey);

    SalesExternalEntityMap selectById(@Param("id") Long id);

    SalesExternalEntityMap selectByUnique(@Param("sourceSystem") String sourceSystem,
                                          @Param("entityType") String entityType,
                                          @Param("sourceKey") String sourceKey);

    List<EcommerceMappingVO> selectPage(@Param("sourceSystem") String sourceSystem,
                                        @Param("entityType") String entityType,
                                        @Param("sourceKey") String sourceKey,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countPage(@Param("sourceSystem") String sourceSystem,
                   @Param("entityType") String entityType,
                   @Param("sourceKey") String sourceKey);

    int insert(SalesExternalEntityMap mapping);

    int update(SalesExternalEntityMap mapping);

    int deleteById(@Param("id") Long id);

    int countCustomerById(@Param("id") Long id);

    int countProductById(@Param("id") Long id);

    int countSkuById(@Param("id") Long id);

    List<EcommerceMappingOptionVO> selectCustomerOptions(@Param("keyword") String keyword);

    List<EcommerceMappingOptionVO> selectProductOptions(@Param("keyword") String keyword);

    List<EcommerceMappingOptionVO> selectSkuOptions(@Param("keyword") String keyword);
}

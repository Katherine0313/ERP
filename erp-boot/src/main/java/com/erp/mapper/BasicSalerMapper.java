package com.erp.mapper;

import com.erp.dto.BasicSalerQueryDTO;
import com.erp.entity.BasicSaler;
import com.erp.vo.BasicSalerVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** basic_saler Mapper，SQL 位于 resources/mapper/BasicSalerMapper.xml。 */
@Mapper
public interface BasicSalerMapper {

    List<BasicSalerVO> selectPage(@Param("query") BasicSalerQueryDTO query,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    long countPage(@Param("query") BasicSalerQueryDTO query);

    List<BasicSalerVO> selectOptions();

    BasicSaler selectById(@Param("id") Long id);

    int countByName(@Param("name") String name, @Param("excludeId") Long excludeId);

    /** 排序值是否重复（排除自身） */
    int countBySort(@Param("sort") Integer sort, @Param("excludeId") Long excludeId);

    /** 最大排序值，用于留空时自动排到末尾 */
    int selectMaxSort();

    int insert(BasicSaler saler);

    int update(BasicSaler saler);

    int updateEnabled(@Param("id") Long id,
                      @Param("enabled") Boolean enabled,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}

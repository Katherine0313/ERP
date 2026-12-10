package com.erp.mapper;

import com.erp.dto.SysDictTypeQueryDTO;
import com.erp.entity.SysDictType;
import com.erp.vo.SysDictTypeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 字典类型 Mapper。 */
@Mapper
public interface SysDictTypeMapper {

    List<SysDictTypeVO> selectPage(@Param("query") SysDictTypeQueryDTO query,
                                   @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysDictTypeQueryDTO query);

    SysDictType selectById(@Param("id") Long id);

    int insert(SysDictType type);

    int update(SysDictType type);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    long countByType(@Param("dictType") String dictType, @Param("excludeId") Long excludeId);
}

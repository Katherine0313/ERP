package com.erp.mapper;

import com.erp.entity.SysDictData;
import com.erp.vo.SysDictDataVO;
import com.erp.vo.SysDictOptionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 字典项 Mapper。 */
@Mapper
public interface SysDictDataMapper {

    /** 按类型查全部字典项（管理页用） */
    List<SysDictDataVO> selectByType(@Param("dictType") String dictType);

    /** 按类型查启用项（业务页面下拉用） */
    List<SysDictOptionVO> selectOptionsByType(@Param("dictType") String dictType);

    SysDictData selectById(@Param("id") Long id);

    int insert(SysDictData data);

    int update(SysDictData data);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    long countByValue(@Param("dictType") String dictType, @Param("dictValue") String dictValue,
                      @Param("excludeId") Long excludeId);
}

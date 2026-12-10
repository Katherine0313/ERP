package com.erp.mapper;

import com.erp.dto.SysPluginQueryDTO;
import com.erp.entity.SysPlugin;
import com.erp.vo.SysPluginVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 插件 Mapper。 */
@Mapper
public interface SysPluginMapper {

    List<SysPluginVO> selectPage(@Param("query") SysPluginQueryDTO query,
                                 @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysPluginQueryDTO query);

    SysPlugin selectById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);
}

package com.erp.mapper;

import com.erp.entity.SysConfig;
import com.erp.vo.SysConfigVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 配置 Mapper。 */
@Mapper
public interface SysConfigMapper {

    /** 全部配置，启动时加载进缓存 */
    List<SysConfigVO> selectAll();

    /** 按分组查配置 */
    List<SysConfigVO> selectByGroup(@Param("configGroup") String configGroup);

    SysConfig selectById(@Param("id") Long id);

    int updateValue(@Param("id") Long id, @Param("configValue") String configValue,
                    @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);
}

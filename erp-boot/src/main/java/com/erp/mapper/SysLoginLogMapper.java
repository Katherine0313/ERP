package com.erp.mapper;

import com.erp.dto.SysLogQueryDTO;
import com.erp.entity.SysLoginLog;
import com.erp.vo.SysLoginLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 登录日志 Mapper。 */
@Mapper
public interface SysLoginLogMapper {

    int insert(SysLoginLog log);

    List<SysLoginLogVO> selectPage(@Param("query") SysLogQueryDTO query,
                                   @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysLogQueryDTO query);
}

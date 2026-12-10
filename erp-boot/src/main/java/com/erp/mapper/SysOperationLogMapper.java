package com.erp.mapper;

import com.erp.dto.SysLogQueryDTO;
import com.erp.entity.SysOperationLog;
import com.erp.vo.SysOperationLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 操作日志 Mapper。 */
@Mapper
public interface SysOperationLogMapper {

    int insert(SysOperationLog log);

    List<SysOperationLogVO> selectPage(@Param("query") SysLogQueryDTO query,
                                       @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysLogQueryDTO query);
}

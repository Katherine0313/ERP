package com.erp.mapper;

import com.erp.dto.SysDeptQueryDTO;
import com.erp.entity.SysDept;
import com.erp.vo.SysDeptVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 部门 Mapper，SQL 写在 resources/mapper/SysDeptMapper.xml。 */
@Mapper
public interface SysDeptMapper {

    /** 查询全部部门（扁平），由 Service 组树 */
    List<SysDeptVO> selectList(@Param("query") SysDeptQueryDTO query);

    /** 按主键查实体 */
    SysDept selectById(@Param("id") Long id);

    /** 按主键查视图 */
    SysDeptVO selectVoById(@Param("id") Long id);

    int insert(SysDept dept);

    int update(SysDept dept);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    /** 子部门数量，删除前校验 */
    long countChildren(@Param("parentId") Long parentId);

    /** 编码唯一性校验，excludeId 用于修改时排除自身 */
    long countByCode(@Param("deptCode") String deptCode, @Param("excludeId") Long excludeId);
}

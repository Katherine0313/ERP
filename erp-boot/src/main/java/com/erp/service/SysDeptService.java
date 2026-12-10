package com.erp.service;

import com.erp.dto.SysDeptQueryDTO;
import com.erp.dto.SysDeptSaveDTO;
import com.erp.vo.SysDeptVO;

import java.util.List;

/** 部门管理。 */
public interface SysDeptService {

    /** 部门树 */
    List<SysDeptVO> tree(SysDeptQueryDTO query);

    /** 部门详情 */
    SysDeptVO detail(Long id);

    /** 新增 */
    void create(SysDeptSaveDTO dto);

    /** 修改 */
    void update(Long id, SysDeptSaveDTO dto);

    /** 删除（有子部门或在职用户时拒绝） */
    void delete(Long id);

    /** 含自身在内的全部下级部门 id，用户分页按部门过滤时使用 */
    List<Long> selfAndDescendantIds(Long deptId);
}

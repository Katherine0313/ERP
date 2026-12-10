package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.dto.SysDeptQueryDTO;
import com.erp.dto.SysDeptSaveDTO;
import com.erp.entity.SysDept;
import com.erp.mapper.AdminMapper;
import com.erp.mapper.SysDeptMapper;
import com.erp.service.SysDeptService;
import com.erp.vo.SysDeptVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 部门管理实现：树形结构在 Java 里组，不走递归 SQL（部门量级只有几十条）。 */
@Service
public class SysDeptServiceImpl implements SysDeptService {

    @Resource
    private SysDeptMapper sysDeptMapper;

    @Resource
    private AdminMapper adminMapper;

    @Override
    public List<SysDeptVO> tree(SysDeptQueryDTO query) {
        List<SysDeptVO> all = sysDeptMapper.selectList(query == null ? new SysDeptQueryDTO() : query);
        return buildTree(all);
    }

    @Override
    public SysDeptVO detail(Long id) {
        SysDeptVO vo = sysDeptMapper.selectVoById(id);
        if (vo == null) {
            throw notFound();
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(SysDeptSaveDTO dto) {
        SysDept dept = build(dto, null);
        if (sysDeptMapper.countByCode(dept.getDeptCode(), null) > 0) {
            throw badRequest("部门编码已存在");
        }
        if (dept.getParentId() != null && dept.getParentId() != 0
                && sysDeptMapper.selectById(dept.getParentId()) == null) {
            throw badRequest("上级部门不存在");
        }
        Long userId = AdminContext.getAdminId();
        dept.setCreatedBy(userId);
        dept.setUpdatedBy(userId);
        dept.setCreateTime(LocalDateTime.now());
        dept.setUpdateTime(LocalDateTime.now());
        sysDeptMapper.insert(dept);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysDeptSaveDTO dto) {
        SysDept existing = getExisting(id);
        SysDept dept = build(dto, existing);
        if (sysDeptMapper.countByCode(dept.getDeptCode(), id) > 0) {
            throw badRequest("部门编码已存在");
        }
        Long parentId = dept.getParentId();
        if (parentId != null && parentId != 0) {
            if (parentId.equals(id)) {
                throw badRequest("上级部门不能是自己");
            }
            if (selfAndDescendantIds(id).contains(parentId)) {
                throw badRequest("上级部门不能是自己的下级");
            }
            if (sysDeptMapper.selectById(parentId) == null) {
                throw badRequest("上级部门不存在");
            }
        }
        dept.setId(id);
        dept.setUpdatedBy(AdminContext.getAdminId());
        dept.setUpdateTime(LocalDateTime.now());
        if (sysDeptMapper.update(dept) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        if (sysDeptMapper.countChildren(id) > 0) {
            throw badRequest("该部门下还有子部门，请先删除子部门");
        }
        if (adminMapper.countByDept(id) > 0) {
            throw badRequest("该部门下还有用户，请先调整用户所属部门");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (sysDeptMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    public List<Long> selfAndDescendantIds(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        List<SysDeptVO> all = sysDeptMapper.selectList(new SysDeptQueryDTO());
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (SysDeptVO dept : all) {
            childrenMap.computeIfAbsent(dept.getParentId(), key -> new ArrayList<>()).add(dept.getId());
        }
        Set<Long> result = new LinkedHashSet<>();
        collect(deptId, childrenMap, result);
        return new ArrayList<>(result);
    }

    private void collect(Long id, Map<Long, List<Long>> childrenMap, Set<Long> result) {
        result.add(id);
        for (Long child : childrenMap.getOrDefault(id, List.of())) {
            collect(child, childrenMap, result);
        }
    }

    private SysDept build(SysDeptSaveDTO dto, SysDept existing) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String code = trimToNull(dto.getDeptCode());
        if (code == null) {
            throw badRequest("部门编码不能为空");
        }
        if (code.length() > 32) {
            throw badRequest("部门编码不能超过32个字符");
        }
        String name = trimToNull(dto.getDeptName());
        if (name == null) {
            throw badRequest("部门名称不能为空");
        }
        if (name.length() > 64) {
            throw badRequest("部门名称不能超过64个字符");
        }
        String remark = trimToNull(dto.getRemark());
        if (remark != null && remark.length() > 500) {
            throw badRequest("备注不能超过500个字符");
        }

        SysDept dept = new SysDept();
        dept.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        dept.setDeptCode(code);
        dept.setDeptName(name);
        dept.setLeader(trimToNull(dto.getLeader()));
        dept.setPhone(trimToNull(dto.getPhone()));
        dept.setSort(dto.getSort() == null ? 0 : dto.getSort());
        dept.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        dept.setRemark(remark);
        return dept;
    }

    /** 扁平列表组树：父节点不在结果集里的作为根 */
    private List<SysDeptVO> buildTree(List<SysDeptVO> flat) {
        Map<Long, SysDeptVO> index = new LinkedHashMap<>();
        for (SysDeptVO vo : flat) {
            vo.setChildren(new ArrayList<>());
            index.put(vo.getId(), vo);
        }
        List<SysDeptVO> roots = new ArrayList<>();
        for (SysDeptVO vo : flat) {
            SysDeptVO parent = index.get(vo.getParentId());
            if (parent != null && !parent.getId().equals(vo.getId())) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    private SysDept getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        SysDept dept = sysDeptMapper.selectById(id);
        if (dept == null) {
            throw notFound();
        }
        return dept;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "部门不存在");
    }
}

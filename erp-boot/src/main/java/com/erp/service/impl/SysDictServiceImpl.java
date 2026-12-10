package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SysDictDataSaveDTO;
import com.erp.dto.SysDictTypeQueryDTO;
import com.erp.dto.SysDictTypeSaveDTO;
import com.erp.entity.SysDictData;
import com.erp.entity.SysDictType;
import com.erp.mapper.SysDictDataMapper;
import com.erp.mapper.SysDictTypeMapper;
import com.erp.service.SysDictService;
import com.erp.vo.SysDictDataVO;
import com.erp.vo.SysDictOptionVO;
import com.erp.vo.SysDictTypeVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** 字典管理实现。 */
@Service
public class SysDictServiceImpl implements SysDictService {

    @Resource
    private SysDictTypeMapper sysDictTypeMapper;

    @Resource
    private SysDictDataMapper sysDictDataMapper;

    @Override
    public PageResult<SysDictTypeVO> typePage(SysDictTypeQueryDTO query) {
        SysDictTypeQueryDTO q = query == null ? new SysDictTypeQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        long total = sysDictTypeMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, sysDictTypeMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createType(SysDictTypeSaveDTO dto) {
        SysDictType type = buildType(dto);
        if (sysDictTypeMapper.countByType(type.getDictType(), null) > 0) {
            throw badRequest("字典类型编码已存在");
        }
        Long userId = AdminContext.getAdminId();
        type.setCreatedBy(userId);
        type.setUpdatedBy(userId);
        type.setCreateTime(LocalDateTime.now());
        type.setUpdateTime(LocalDateTime.now());
        sysDictTypeMapper.insert(type);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateType(Long id, SysDictTypeSaveDTO dto) {
        if (sysDictTypeMapper.selectById(id) == null) {
            throw notFoundType();
        }
        SysDictType type = buildType(dto);
        if (sysDictTypeMapper.countByType(type.getDictType(), id) > 0) {
            throw badRequest("字典类型编码已存在");
        }
        type.setId(id);
        type.setUpdatedBy(AdminContext.getAdminId());
        type.setUpdateTime(LocalDateTime.now());
        sysDictTypeMapper.update(type);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteType(Long id) {
        SysDictType type = sysDictTypeMapper.selectById(id);
        if (type == null) {
            throw notFoundType();
        }
        List<SysDictDataVO> items = sysDictDataMapper.selectByType(type.getDictType());
        if (!items.isEmpty()) {
            throw badRequest("该字典类型下还有 " + items.size() + " 个字典项，请先删除字典项");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        sysDictTypeMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now());
    }

    @Override
    public List<SysDictDataVO> dataList(String dictType) {
        if (dictType == null || dictType.isBlank()) {
            throw badRequest("字典类型不能为空");
        }
        return sysDictDataMapper.selectByType(dictType.trim());
    }

    @Override
    public List<SysDictOptionVO> options(String dictType) {
        if (dictType == null || dictType.isBlank()) {
            return List.of();
        }
        return sysDictDataMapper.selectOptionsByType(dictType.trim());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createData(SysDictDataSaveDTO dto) {
        SysDictData data = buildData(dto);
        if (sysDictDataMapper.countByValue(data.getDictType(), data.getDictValue(), null) > 0) {
            throw badRequest("同一字典类型下实际值不能重复");
        }
        Long userId = AdminContext.getAdminId();
        data.setCreatedBy(userId);
        data.setUpdatedBy(userId);
        data.setCreateTime(LocalDateTime.now());
        data.setUpdateTime(LocalDateTime.now());
        sysDictDataMapper.insert(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateData(Long id, SysDictDataSaveDTO dto) {
        if (sysDictDataMapper.selectById(id) == null) {
            throw notFoundData();
        }
        SysDictData data = buildData(dto);
        if (sysDictDataMapper.countByValue(data.getDictType(), data.getDictValue(), id) > 0) {
            throw badRequest("同一字典类型下实际值不能重复");
        }
        data.setId(id);
        data.setUpdatedBy(AdminContext.getAdminId());
        data.setUpdateTime(LocalDateTime.now());
        sysDictDataMapper.update(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteData(Long id) {
        if (sysDictDataMapper.selectById(id) == null) {
            throw notFoundData();
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        sysDictDataMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now());
    }

    private SysDictType buildType(SysDictTypeSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String type = trimToNull(dto.getDictType());
        if (type == null) {
            throw badRequest("字典类型编码不能为空");
        }
        String name = trimToNull(dto.getDictName());
        if (name == null) {
            throw badRequest("字典类型名称不能为空");
        }
        SysDictType entity = new SysDictType();
        entity.setDictType(type);
        entity.setDictName(name);
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        entity.setRemark(trimToNull(dto.getRemark()));
        return entity;
    }

    private SysDictData buildData(SysDictDataSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String dictType = trimToNull(dto.getDictType());
        if (dictType == null) {
            throw badRequest("字典类型不能为空");
        }
        String label = trimToNull(dto.getDictLabel());
        if (label == null) {
            throw badRequest("显示文本不能为空");
        }
        String value = trimToNull(dto.getDictValue());
        if (value == null) {
            throw badRequest("实际值不能为空");
        }
        SysDictData entity = new SysDictData();
        entity.setDictType(dictType);
        entity.setDictLabel(label);
        entity.setDictValue(value);
        entity.setDictSort(dto.getDictSort() == null ? 0 : dto.getDictSort());
        entity.setCssClass(trimToNull(dto.getCssClass()));
        entity.setListClass(trimToNull(dto.getListClass()));
        entity.setIsDefault(dto.getIsDefault() == null ? 0 : dto.getIsDefault());
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        entity.setRemark(trimToNull(dto.getRemark()));
        return entity;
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

    private BusinessException notFoundType() {
        return new BusinessException(HttpStatus.NOT_FOUND, "字典类型不存在");
    }

    private BusinessException notFoundData() {
        return new BusinessException(HttpStatus.NOT_FOUND, "字典项不存在");
    }
}

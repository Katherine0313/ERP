package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.BasicSalerQueryDTO;
import com.erp.dto.BasicSalerSaveDTO;
import com.erp.entity.BasicSaler;
import com.erp.mapper.BasicSalerMapper;
import com.erp.service.BasicSalerService;
import com.erp.vo.BasicSalerVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BasicSalerServiceImpl implements BasicSalerService {

    @Resource
    private BasicSalerMapper basicSalerMapper;

    @Override
    public PageResult<BasicSalerVO> page(BasicSalerQueryDTO query) {
        BasicSalerQueryDTO q = query == null ? new BasicSalerQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }

        long total = basicSalerMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<BasicSalerVO> records = basicSalerMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public BasicSalerVO detail(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    public List<BasicSalerVO> listOptions() {
        return basicSalerMapper.selectOptions();
    }

    @Override
    public void create(BasicSalerSaveDTO dto) {
        BasicSaler saler = build(dto);
        if (basicSalerMapper.countByName(saler.getName(), null) > 0) {
            throw badRequest("销售员姓名已存在");
        }
        saler.setSort(resolveSort(saler.getSort(), null, null));
        saler.setCreatedBy(currentUserId());
        saler.setUpdatedBy(currentUserId());
        saler.setCreateTime(LocalDateTime.now());
        saler.setUpdateTime(LocalDateTime.now());
        basicSalerMapper.insert(saler);
    }

    @Override
    public void update(Long id, BasicSalerSaveDTO dto) {
        BasicSaler existing = getExisting(id);
        BasicSaler saler = build(dto);
        if (basicSalerMapper.countByName(saler.getName(), id) > 0) {
            throw badRequest("销售员姓名已存在");
        }
        saler.setSort(resolveSort(saler.getSort(), id, existing.getSort()));
        saler.setId(id);
        saler.setUpdatedBy(currentUserId());
        saler.setUpdateTime(LocalDateTime.now());
        if (basicSalerMapper.update(saler) == 0) {
            throw notFound();
        }
    }

    @Override
    public void updateStatus(Long id, Boolean enabled) {
        if (enabled == null) {
            throw badRequest("enabled 不能为空");
        }
        getExisting(id);
        if (basicSalerMapper.updateEnabled(id, enabled, currentUserId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    public void delete(Long id) {
        getExisting(id);
        String token = UUID.randomUUID().toString().replace("-", "");
        if (basicSalerMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    private BasicSaler build(BasicSalerSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.isEmpty()) {
            throw badRequest("销售员姓名不能为空");
        }
        if (name.length() > 50) {
            throw badRequest("销售员姓名不能超过50个字符");
        }
        String mobile = trimToNull(dto.getMobile());
        if (mobile != null && mobile.length() > 30) {
            throw badRequest("手机号不能超过30个字符");
        }
        String email = trimToNull(dto.getEmail());
        if (email != null && email.length() > 100) {
            throw badRequest("邮箱不能超过100个字符");
        }
        String remark = trimToNull(dto.getRemark());
        if (remark != null && remark.length() > 500) {
            throw badRequest("备注不能超过500个字符");
        }

        BasicSaler saler = new BasicSaler();
        saler.setName(name);
        saler.setMobile(mobile);
        saler.setEmail(email);
        saler.setEnabled(dto.getEnabled() == null ? Boolean.TRUE : dto.getEnabled());
        saler.setSort(dto.getSort());
        saler.setRemark(remark);
        return saler;
    }

    private BasicSaler getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        BasicSaler saler = basicSalerMapper.selectById(id);
        if (saler == null) {
            throw notFound();
        }
        return saler;
    }

    private BasicSalerVO toVO(BasicSaler saler) {
        BasicSalerVO vo = new BasicSalerVO();
        vo.setId(saler.getId());
        vo.setName(saler.getName());
        vo.setMobile(saler.getMobile());
        vo.setEmail(saler.getEmail());
        vo.setEnabled(saler.getEnabled());
        vo.setSort(saler.getSort());
        vo.setRemark(saler.getRemark());
        vo.setCreateTime(saler.getCreateTime());
        vo.setUpdateTime(saler.getUpdateTime());
        return vo;
    }

    /** 排序：留空沿用原值或排到末尾，填写则不能重复 */
    private int resolveSort(Integer sort, Long excludeId, Integer fallback) {
        int finalSort = sort != null ? sort : (fallback != null ? fallback : basicSalerMapper.selectMaxSort() + 1);
        if (finalSort < 0) {
            throw badRequest("排序值不能小于0");
        }
        if (basicSalerMapper.countBySort(finalSort, excludeId) > 0) {
            throw badRequest("排序值 " + finalSort + " 已被其他销售员占用，请使用其他值");
        }
        return finalSort;
    }

    private Long currentUserId() {
        return null;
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
        return new BusinessException(HttpStatus.NOT_FOUND, "销售员不存在");
    }
}

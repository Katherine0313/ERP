package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.FinanceInoutItemQueryDTO;
import com.erp.dto.FinanceInoutItemSaveDTO;
import com.erp.entity.FinanceInoutItem;
import com.erp.mapper.FinanceInoutItemMapper;
import com.erp.service.FinanceInoutItemService;
import com.erp.vo.FinanceInoutItemListVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class FinanceInoutItemServiceImpl implements FinanceInoutItemService {

    @Resource
    private FinanceInoutItemMapper financeInoutItemMapper;

    @Override
    public PageResult<FinanceInoutItemListVO> page(FinanceInoutItemQueryDTO query) {
        if (query.getPageNum() == null || query.getPageNum() < 1) {
            query.setPageNum(1);
        }
        if (query.getPageSize() == null || query.getPageSize() < 1) {
            query.setPageSize(20);
        } else if (query.getPageSize() > 100) {
            query.setPageSize(100);
        }
        int offset = (query.getPageNum() - 1) * query.getPageSize();
        long total = financeInoutItemMapper.countPage(query);
        List<FinanceInoutItemListVO> records = financeInoutItemMapper.selectPage(query, offset, query.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public List<FinanceInoutItemListVO> list(String direction, String status) {
        return financeInoutItemMapper.listOptions(direction, status);
    }

    @Override
    public FinanceInoutItemListVO detail(Long id) {
        FinanceInoutItem item = financeInoutItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收支类别不存在");
        }
        return toVO(item);
    }

    @Override
    public Long create(FinanceInoutItemSaveDTO dto) {
        validate(dto);
        ensureUnique(dto.getItemName().trim(), dto.getDirection(), null);
        FinanceInoutItem item = new FinanceInoutItem();
        item.setItemName(dto.getItemName().trim());
        item.setDirection(dto.getDirection());
        item.setStatus(dto.getStatus() == null || dto.getStatus().isBlank() ? "1" : dto.getStatus());
        item.setRemark(dto.getRemark());
        item.setDeleteFlag("0");
        item.setDeletedToken("0");
        LocalDateTime now = LocalDateTime.now();
        Long adminId = AdminContext.getAdminId();
        item.setCreatedBy(adminId);
        item.setUpdatedBy(adminId);
        item.setCreateTime(now);
        item.setUpdateTime(now);
        financeInoutItemMapper.insert(item);
        return item.getId();
    }

    @Override
    public void update(Long id, FinanceInoutItemSaveDTO dto) {
        validate(dto);
        ensureUnique(dto.getItemName().trim(), dto.getDirection(), id);
        FinanceInoutItem item = financeInoutItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收支类别不存在");
        }
        if (!dto.getDirection().equals(item.getDirection()) && financeInoutItemMapper.countBill(id) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "类别已被资金单使用，方向不可修改");
        }
        item.setItemName(dto.getItemName().trim());
        item.setDirection(dto.getDirection());
        item.setRemark(dto.getRemark());
        item.setUpdatedBy(AdminContext.getAdminId());
        item.setUpdateTime(LocalDateTime.now());
        financeInoutItemMapper.update(item);
    }

    @Override
    public void updateStatus(Long id, String status) {
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "状态不合法");
        }
        if (financeInoutItemMapper.selectById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收支类别不存在");
        }
        financeInoutItemMapper.updateStatus(id, status, AdminContext.getAdminId(), LocalDateTime.now());
    }

    @Override
    public void delete(Long id) {
        if (financeInoutItemMapper.selectById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收支类别不存在");
        }
        if (financeInoutItemMapper.countBill(id) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "类别已被使用，不能删除");
        }
        financeInoutItemMapper.softDelete(id, UUID.randomUUID().toString().replace("-", ""),
                AdminContext.getAdminId(), LocalDateTime.now());
    }

    private void ensureUnique(String itemName, String direction, Long excludeId) {
        if (financeInoutItemMapper.countByNameAndDirection(itemName, direction, excludeId) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "同方向下类别名称已存在");
        }
    }

    private void validate(FinanceInoutItemSaveDTO dto) {
        if (!"IN".equals(dto.getDirection()) && !"OUT".equals(dto.getDirection())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "收支方向不合法");
        }
    }

    private FinanceInoutItemListVO toVO(FinanceInoutItem item) {
        FinanceInoutItemListVO vo = new FinanceInoutItemListVO();
        vo.setId(item.getId());
        vo.setItemName(item.getItemName());
        vo.setDirection(item.getDirection());
        vo.setStatus(item.getStatus());
        vo.setRemark(item.getRemark());
        return vo;
    }
}

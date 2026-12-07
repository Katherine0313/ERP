package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.DepotQueryDTO;
import com.erp.dto.DepotSaveDTO;
import com.erp.entity.Depot;
import com.erp.mapper.DepotMapper;
import com.erp.service.DepotService;
import com.erp.vo.DepotVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class DepotServiceImpl implements DepotService {

    /** 仓库类型白名单，前端 utils/dict.js 保持同一组取值 */
    private static final Set<String> DEPOT_TYPES = Set.of("WAREHOUSE", "STORE", "VIRTUAL");
    private static final String DEFAULT_TYPE = "WAREHOUSE";

    @Resource
    private DepotMapper depotMapper;

    @Override
    public PageResult<DepotVO> page(DepotQueryDTO query) {
        DepotQueryDTO q = query == null ? new DepotQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        if (q.getDepotType() != null && !q.getDepotType().isBlank()) {
            q.setDepotType(q.getDepotType().trim().toUpperCase(Locale.ROOT));
        }

        long total = depotMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, depotMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    public List<DepotVO> listOptions(String depotType, Boolean enabled) {
        String type = depotType == null || depotType.isBlank()
                ? null : depotType.trim().toUpperCase(Locale.ROOT);
        return depotMapper.selectOptions(type, enabled);
    }

    @Override
    public DepotVO detail(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(DepotSaveDTO dto) {
        Depot depot = build(dto);
        if (depotMapper.countByCode(depot.getDepotCode(), null) > 0) {
            throw conflict("仓库编码 " + depot.getDepotCode() + " 已存在");
        }
        // 第一个仓库自动成为默认仓，避免出现「有仓库但没有默认仓」
        boolean makeDefault = Boolean.TRUE.equals(dto.getIsDefault()) || depotMapper.countActive() == 0;
        if (makeDefault) {
            depot.setEnabled(Boolean.TRUE);
        }

        LocalDateTime now = LocalDateTime.now();
        depot.setIsDefault(Boolean.FALSE);
        depot.setSort(dto.getSort() == null ? depotMapper.selectMaxSort() + 1 : dto.getSort());
        depot.setCreatedBy(currentUserId());
        depot.setUpdatedBy(currentUserId());
        depot.setCreateTime(now);
        depot.setUpdateTime(now);
        depotMapper.insert(depot);

        if (makeDefault) {
            switchDefault(depot.getId());
        }
        return depot.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DepotSaveDTO dto) {
        Depot existing = getExisting(id);
        Depot depot = build(dto);
        if (depotMapper.countByCode(depot.getDepotCode(), id) > 0) {
            throw conflict("仓库编码 " + depot.getDepotCode() + " 已存在");
        }

        boolean wasDefault = Boolean.TRUE.equals(existing.getIsDefault());
        boolean wantDefault = Boolean.TRUE.equals(dto.getIsDefault());
        if (wasDefault && !Boolean.TRUE.equals(depot.getEnabled())) {
            throw conflict("默认仓不能停用，请先将其他仓库设为默认仓");
        }
        if (wasDefault && Boolean.FALSE.equals(dto.getIsDefault())) {
            throw conflict("默认仓不能取消默认，请先将其他仓库设为默认仓");
        }
        if (!wasDefault && wantDefault && !Boolean.TRUE.equals(depot.getEnabled())) {
            throw conflict("停用的仓库不能设为默认仓");
        }

        depot.setId(id);
        depot.setSort(dto.getSort() == null ? existing.getSort() : dto.getSort());
        depot.setUpdatedBy(currentUserId());
        depot.setUpdateTime(LocalDateTime.now());
        if (depotMapper.update(depot) == 0) {
            throw notFound();
        }
        if (wantDefault && !wasDefault) {
            switchDefault(id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Boolean enabled) {
        if (enabled == null) {
            throw badRequest("enabled 不能为空");
        }
        Depot existing = getExisting(id);
        if (!enabled && Boolean.TRUE.equals(existing.getIsDefault())) {
            throw conflict("默认仓不能停用，请先将其他仓库设为默认仓");
        }
        if (depotMapper.updateEnabled(id, enabled, currentUserId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Depot existing = getExisting(id);
        if (Boolean.TRUE.equals(existing.getIsDefault())) {
            throw conflict("默认仓不能删除，请先将其他仓库设为默认仓");
        }
        checkReferences(id);

        String token = UUID.randomUUID().toString().replace("-", "");
        if (depotMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw notFound();
        }
    }

    @Override
    public Long resolveDepotId(Long depotId) {
        if (depotId == null || depotId <= 0L) {
            Depot defaultDepot = depotMapper.selectDefault();
            if (defaultDepot == null) {
                throw conflict("未配置默认仓库，请先在仓库档案中设置默认仓");
            }
            if (!Boolean.TRUE.equals(defaultDepot.getEnabled())) {
                throw conflict("默认仓已停用，请先启用或更换默认仓");
            }
            return defaultDepot.getId();
        }
        Depot depot = depotMapper.selectById(depotId);
        if (depot == null) {
            throw badRequest("仓库不存在或已删除");
        }
        if (!Boolean.TRUE.equals(depot.getEnabled())) {
            throw badRequest("仓库已停用，不能继续使用");
        }
        return depot.getId();
    }

    /** 切换默认仓：先锁住当前默认仓行，再清空、置位，保证全库始终只有一个默认仓 */
    private void switchDefault(Long id) {
        depotMapper.lockDefaultRows();
        LocalDateTime now = LocalDateTime.now();
        depotMapper.clearDefault(currentUserId(), now);
        if (depotMapper.markDefault(id, currentUserId(), now) == 0) {
            throw notFound();
        }
    }

    private void checkReferences(Long depotId) {
        long stockCount = depotMapper.countStockByDepot(depotId);
        if (stockCount > 0) {
            throw conflict("该仓库已有 " + stockCount + " 条库存结存记录，不能删除");
        }
        long flowCount = depotMapper.countStockFlowByDepot(depotId);
        if (flowCount > 0) {
            throw conflict("该仓库已有 " + flowCount + " 条库存流水，不能删除");
        }
        long orderCount = depotMapper.countRetailOrderByDepot(depotId);
        if (orderCount > 0) {
            throw conflict("该仓库已被 " + orderCount + " 张零售单引用，不能删除");
        }
        long returnCount = depotMapper.countRetailReturnByDepot(depotId);
        if (returnCount > 0) {
            throw conflict("该仓库已被 " + returnCount + " 张零售退货单引用，不能删除");
        }
    }

    private Depot build(DepotSaveDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        String code = dto.getDepotCode() == null ? "" : dto.getDepotCode().trim();
        if (code.isEmpty()) {
            throw badRequest("仓库编码不能为空");
        }
        if (code.length() > 32) {
            throw badRequest("仓库编码不能超过32个字符");
        }
        String name = dto.getDepotName() == null ? "" : dto.getDepotName().trim();
        if (name.isEmpty()) {
            throw badRequest("仓库名称不能为空");
        }
        if (name.length() > 64) {
            throw badRequest("仓库名称不能超过64个字符");
        }
        String type = dto.getDepotType() == null || dto.getDepotType().isBlank()
                ? DEFAULT_TYPE : dto.getDepotType().trim().toUpperCase(Locale.ROOT);
        if (!DEPOT_TYPES.contains(type)) {
            throw badRequest("仓库类型只能是 WAREHOUSE / STORE / VIRTUAL");
        }
        String address = trimToNull(dto.getAddress());
        if (address != null && address.length() > 255) {
            throw badRequest("地址不能超过255个字符");
        }
        String principal = trimToNull(dto.getPrincipal());
        if (principal != null && principal.length() > 64) {
            throw badRequest("负责人不能超过64个字符");
        }
        String phone = trimToNull(dto.getPhone());
        if (phone != null && phone.length() > 32) {
            throw badRequest("联系电话不能超过32个字符");
        }
        String remark = trimToNull(dto.getRemark());
        if (remark != null && remark.length() > 255) {
            throw badRequest("备注不能超过255个字符");
        }

        Depot depot = new Depot();
        depot.setDepotCode(code);
        depot.setDepotName(name);
        depot.setDepotType(type);
        depot.setAddress(address);
        depot.setPrincipal(principal);
        depot.setPhone(phone);
        depot.setEnabled(dto.getEnabled() == null ? Boolean.TRUE : dto.getEnabled());
        depot.setRemark(remark);
        return depot;
    }

    private Depot getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        Depot depot = depotMapper.selectById(id);
        if (depot == null) {
            throw notFound();
        }
        return depot;
    }

    private DepotVO toVO(Depot depot) {
        DepotVO vo = new DepotVO();
        vo.setId(depot.getId());
        vo.setDepotCode(depot.getDepotCode());
        vo.setDepotName(depot.getDepotName());
        vo.setDepotType(depot.getDepotType());
        vo.setAddress(depot.getAddress());
        vo.setPrincipal(depot.getPrincipal());
        vo.setPhone(depot.getPhone());
        vo.setIsDefault(depot.getIsDefault());
        vo.setEnabled(depot.getEnabled());
        vo.setSort(depot.getSort());
        vo.setRemark(depot.getRemark());
        vo.setCreateTime(depot.getCreateTime());
        vo.setUpdateTime(depot.getUpdateTime());
        return vo;
    }

    private Long currentUserId() {
        return AdminContext.getAdminId();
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

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "仓库不存在");
    }
}

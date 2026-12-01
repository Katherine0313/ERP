package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceMappingOptionVO;
import com.erp.integration.ecommerce.dto.EcommerceMappingSaveDTO;
import com.erp.integration.ecommerce.dto.EcommerceMappingVO;
import com.erp.integration.ecommerce.entity.SalesExternalEntityMap;
import com.erp.integration.ecommerce.mapper.SalesExternalEntityMapMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class EcommerceMappingService {

    private static final Set<String> ENTITY_TYPES = Set.of("CUSTOMER", "PRODUCT", "SKU");

    private final EcommerceIntegrationProperties properties;
    private final SalesExternalEntityMapMapper entityMapMapper;

    public EcommerceMappingService(EcommerceIntegrationProperties properties,
                                   SalesExternalEntityMapMapper entityMapMapper) {
        this.properties = properties;
        this.entityMapMapper = entityMapMapper;
    }

    public PageResult<EcommerceMappingVO> page(String entityType, String sourceKey, int pageNum, int pageSize) {
        int page = Math.max(1, pageNum);
        int size = Math.max(1, Math.min(pageSize, 200));
        String type = entityType == null || entityType.isBlank() ? null : normalizeType(entityType);
        String key = sourceKey == null || sourceKey.isBlank() ? null : sourceKey.trim();
        long total = entityMapMapper.countPage(properties.getSourceSystem(), type, key);
        List<EcommerceMappingVO> records = total == 0
                ? List.of()
                : entityMapMapper.selectPage(properties.getSourceSystem(), type, key, (page - 1) * size, size);
        return PageResult.of(total, records);
    }

    @Transactional
    public Long create(EcommerceMappingSaveDTO dto) {
        String type = normalizeType(dto.getEntityType());
        String sourceKey = normalizeSourceKey(dto.getSourceKey());
        validateErpEntity(type, dto.getErpId());
        SalesExternalEntityMap exists = entityMapMapper.selectByUnique(
                properties.getSourceSystem(), type, sourceKey);
        if (exists != null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该外部标识已存在映射");
        }
        LocalDateTime now = LocalDateTime.now();
        SalesExternalEntityMap mapping = new SalesExternalEntityMap();
        mapping.setSourceSystem(properties.getSourceSystem());
        mapping.setEntityType(type);
        mapping.setSourceKey(sourceKey);
        mapping.setErpId(dto.getErpId());
        mapping.setEnabled(dto.getEnabled() == null ? Boolean.TRUE : dto.getEnabled());
        mapping.setCreateTime(now);
        mapping.setUpdateTime(now);
        entityMapMapper.insert(mapping);
        return mapping.getId();
    }

    @Transactional
    public void update(Long id, EcommerceMappingSaveDTO dto) {
        SalesExternalEntityMap current = entityMapMapper.selectById(id);
        if (current == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "映射不存在");
        }
        String type = normalizeType(dto.getEntityType());
        String sourceKey = normalizeSourceKey(dto.getSourceKey());
        validateErpEntity(type, dto.getErpId());
        SalesExternalEntityMap exists = entityMapMapper.selectByUnique(
                properties.getSourceSystem(), type, sourceKey);
        if (exists != null && !exists.getId().equals(id)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该外部标识已存在映射");
        }
        current.setEntityType(type);
        current.setSourceKey(sourceKey);
        current.setErpId(dto.getErpId());
        current.setEnabled(dto.getEnabled() == null ? current.getEnabled() : dto.getEnabled());
        current.setUpdateTime(LocalDateTime.now());
        entityMapMapper.update(current);
    }

    @Transactional
    public void delete(Long id) {
        if (entityMapMapper.selectById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "映射不存在");
        }
        entityMapMapper.deleteById(id);
    }

    public List<EcommerceMappingOptionVO> options(String entityType, String keyword) {
        String type = normalizeType(entityType);
        String value = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return switch (type) {
            case "CUSTOMER" -> entityMapMapper.selectCustomerOptions(value);
            case "PRODUCT" -> entityMapMapper.selectProductOptions(value);
            case "SKU" -> entityMapMapper.selectSkuOptions(value);
            default -> List.of();
        };
    }

    private String normalizeType(String entityType) {
        if (entityType == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "映射类型不能为空");
        }
        String type = entityType.trim().toUpperCase();
        if (!ENTITY_TYPES.contains(type)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不支持的映射类型：" + entityType);
        }
        return type;
    }

    private String normalizeSourceKey(String sourceKey) {
        if (sourceKey == null || sourceKey.trim().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "外部标识不能为空");
        }
        String value = sourceKey.trim();
        if (value.length() > 128) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "外部标识不能超过128个字符");
        }
        return value;
    }

    private void validateErpEntity(String entityType, Long erpId) {
        if (erpId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ERP实体不能为空");
        }
        int count = switch (entityType) {
            case "CUSTOMER" -> entityMapMapper.countCustomerById(erpId);
            case "PRODUCT" -> entityMapMapper.countProductById(erpId);
            case "SKU" -> entityMapMapper.countSkuById(erpId);
            default -> 0;
        };
        if (count == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "选择的ERP实体不存在");
        }
    }
}

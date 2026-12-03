package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.dto.CustomerChannelSaveDTO;
import com.erp.entity.CustomerChannel;
import com.erp.mapper.CustomerChannelMapper;
import com.erp.mapper.CustomerMapper;
import com.erp.service.CustomerChannelService;
import com.erp.vo.CustomerChannelVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 客户渠道账号绑定。
 *
 * <p>渠道固定三值：ECOMMERCE 电商 / POS 门店 / MANUAL 手工，与订单侧 channel 保持一致；
 * 不细分电商平台。
 */
@Service
public class CustomerChannelServiceImpl implements CustomerChannelService {

    private static final Set<String> CHANNELS = Set.of("ECOMMERCE", "POS", "MANUAL");

    @Resource
    private CustomerChannelMapper customerChannelMapper;

    @Resource
    private CustomerMapper customerMapper;

    @Override
    public List<CustomerChannelVO> listByCustomer(Long customerId) {
        requireCustomer(customerId);
        return customerChannelMapper.selectByCustomer(currentTenantId(), customerId);
    }

    @Override
    @Transactional
    public void create(Long customerId, CustomerChannelSaveDTO dto) {
        requireCustomer(customerId);
        String channel = normalizeChannel(dto.getChannel());
        String account = requireText(dto.getChannelAccount(), "渠道账号不能为空");

        CustomerChannelVO bound = customerChannelMapper.selectBound(currentTenantId(), channel, account);
        if (bound != null) {
            if (customerId.equals(bound.getCustomerId())) {
                throw badRequest("该渠道账号已存在");
            }
            String owner = bound.getCustomerName() == null
                    ? String.valueOf(bound.getCustomerId()) : bound.getCustomerName();
            throw badRequest("该渠道账号已绑定客户：" + owner);
        }

        CustomerChannel entity = new CustomerChannel();
        entity.setTenantId(currentTenantId());
        entity.setCustomerId(customerId);
        entity.setChannel(channel);
        entity.setChannelAccount(account);
        entity.setChannelAccountName(trimToNull(dto.getChannelAccountName()));
        entity.setRemark(trimToNull(dto.getRemark()));
        entity.setEnabled(Boolean.TRUE);
        entity.setCreatedBy(AdminContext.getAdminId());
        customerChannelMapper.insert(entity);
    }

    @Override
    public void updateEnabled(Long customerId, Long id, Boolean enabled) {
        if (enabled == null) {
            throw badRequest("启用状态不能为空");
        }
        requireChannel(customerId, id);
        customerChannelMapper.updateEnabled(currentTenantId(), customerId, id, enabled);
    }

    @Override
    public void delete(Long customerId, Long id) {
        requireChannel(customerId, id);
        customerChannelMapper.deleteById(currentTenantId(), customerId, id);
    }

    private void requireCustomer(Long customerId) {
        if (customerId == null || customerMapper.selectById(currentTenantId(), customerId) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "客户不存在或已删除");
        }
    }

    /** 防止越权修改其他客户名下的绑定。 */
    private CustomerChannel requireChannel(Long customerId, Long id) {
        CustomerChannel channel = customerChannelMapper.selectById(currentTenantId(), id);
        if (channel == null || !channel.getCustomerId().equals(customerId)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "渠道账号不存在");
        }
        return channel;
    }

    private String normalizeChannel(String channel) {
        String value = trimToNull(channel);
        if (value == null) {
            throw badRequest("渠道不能为空");
        }
        String upper = value.toUpperCase(Locale.ROOT);
        if (!CHANNELS.contains(upper)) {
            throw badRequest("渠道只能是电商、门店或手工");
        }
        return upper;
    }

    private String requireText(String value, String message) {
        String text = trimToNull(value);
        if (text == null) {
            throw badRequest(message);
        }
        return text;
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

    /** 当前单租户运行，恒为0；不接受前端传值。 */
    private Long currentTenantId() {
        return 0L;
    }
}

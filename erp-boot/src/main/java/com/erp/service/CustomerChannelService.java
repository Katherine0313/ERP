package com.erp.service;

import com.erp.dto.CustomerChannelSaveDTO;
import com.erp.vo.CustomerChannelVO;

import java.util.List;

/** 客户渠道账号绑定。 */
public interface CustomerChannelService {

    List<CustomerChannelVO> listByCustomer(Long customerId);

    void create(Long customerId, CustomerChannelSaveDTO dto);

    void updateEnabled(Long customerId, Long id, Boolean enabled);

    void delete(Long customerId, Long id);
}

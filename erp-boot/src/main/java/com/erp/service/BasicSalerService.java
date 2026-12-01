package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.BasicSalerQueryDTO;
import com.erp.dto.BasicSalerSaveDTO;
import com.erp.vo.BasicSalerVO;

import java.util.List;

/** 销售员档案服务。 */
public interface BasicSalerService {

    PageResult<BasicSalerVO> page(BasicSalerQueryDTO query);

    BasicSalerVO detail(Long id);

    List<BasicSalerVO> listOptions();

    void create(BasicSalerSaveDTO dto);

    void update(Long id, BasicSalerSaveDTO dto);

    void updateStatus(Long id, Boolean enabled);

    void delete(Long id);
}

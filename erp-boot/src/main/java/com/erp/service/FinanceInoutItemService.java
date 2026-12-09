package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceInoutItemQueryDTO;
import com.erp.dto.FinanceInoutItemSaveDTO;
import com.erp.vo.FinanceInoutItemListVO;

import java.util.List;

/** 收支类别服务。 */
public interface FinanceInoutItemService {

    PageResult<FinanceInoutItemListVO> page(FinanceInoutItemQueryDTO query);

    List<FinanceInoutItemListVO> list(String direction, String status);

    FinanceInoutItemListVO detail(Long id);

    Long create(FinanceInoutItemSaveDTO dto);

    void update(Long id, FinanceInoutItemSaveDTO dto);

    void updateStatus(Long id, String status);

    void delete(Long id);
}

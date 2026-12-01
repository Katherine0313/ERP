package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SaleReturnItemDTO;
import com.erp.dto.SaleReturnQueryDTO;
import com.erp.dto.SaleReturnSaveDTO;
import com.erp.vo.SaleReturnAvailableItemVO;
import com.erp.vo.SaleReturnDetailVO;
import com.erp.vo.SaleReturnListVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** 销售退货服务。 */
public interface SaleReturnService {

    PageResult<SaleReturnListVO> page(SaleReturnQueryDTO query);

    SaleReturnDetailVO detail(Long id);

    List<SaleReturnAvailableItemVO> availableItems(Long orderId);

    Long create(SaleReturnSaveDTO dto);

    void update(Long id, SaleReturnSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void voidBill(Long id);

    /** 电商售后拉取专用：按售后单生成草稿，明细退款额以售后单为准。 */
    Long createEcommerceDraft(Long sourceOrderId, String afterSaleNo, String refundNo,
                              BigDecimal refundAmount, LocalDate bizDate,
                              List<SaleReturnItemDTO> items);
}

package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.RetailReturnQueryDTO;
import com.erp.dto.RetailReturnSaveDTO;
import com.erp.vo.RetailReturnAvailableItemVO;
import com.erp.vo.RetailReturnDetailVO;
import com.erp.vo.RetailReturnListVO;
import com.erp.vo.RetailReturnSourceOrderVO;

import java.util.List;

/** 零售退货单服务。 */
public interface RetailReturnService {

    PageResult<RetailReturnListVO> page(RetailReturnQueryDTO query);

    RetailReturnDetailVO detail(Long id);

    /** 按小票号查原单摘要 + 可退金额上限。 */
    RetailReturnSourceOrderVO getSourceOrder(String orderNo);

    /** 可退明细（原单行 + 已售/已退/可退）。 */
    List<RetailReturnAvailableItemVO> getAvailableItems(Long orderId, Long excludeReturnId);

    Long create(RetailReturnSaveDTO dto);

    void update(Long id, RetailReturnSaveDTO dto);

    void delete(Long id);

    void audit(Long id);

    void unaudit(Long id);

    void voidBill(Long id);

    /** 当前是否允许无原单退货。 */
    boolean isAllowNoSource();
}

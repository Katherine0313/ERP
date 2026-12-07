package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.DepotQueryDTO;
import com.erp.dto.DepotSaveDTO;
import com.erp.vo.DepotVO;

import java.util.List;

/** 仓库档案服务。 */
public interface DepotService {

    PageResult<DepotVO> page(DepotQueryDTO query);

    /** 仓库下拉，可按类型与启用状态过滤，含默认仓标记 */
    List<DepotVO> listOptions(String depotType, Boolean enabled);

    DepotVO detail(Long id);

    Long create(DepotSaveDTO dto);

    void update(Long id, DepotSaveDTO dto);

    void updateStatus(Long id, Boolean enabled);

    void delete(Long id);

    /**
     * 把业务传入的仓库 ID 解析成真实仓库 ID。
     *
     * <p>null 或 0 视为「未指定」，落到默认仓；大于 0 时校验仓库存在、未删除且启用。
     * 旧版前端固定传 depotId=0，必须继续按默认仓处理。
     */
    Long resolveDepotId(Long depotId);
}

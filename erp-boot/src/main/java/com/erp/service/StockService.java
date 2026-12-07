package com.erp.service;

import com.erp.dto.StockChangeCmd;
import com.erp.vo.StockChangeResult;

import java.time.LocalDateTime;

/**
 * 库存变动唯一入口。
 *
 * <p>所有业务（零售、销售、入库、出库、调拨、盘点、期初、调整）都必须经过这里，
 * 禁止任何 Service 直接 {@code UPDATE stock}。三个变更方法都自带流水，
 * 不自己开事务，由调用方的 {@code @Transactional} 包裹。
 */
public interface StockService {

    /** 确保该仓库该 SKU 有库存行（无原单退货入库前补空行）。 */
    void ensureRow(Long depotId, Long skuId, LocalDateTime now);

    /** 入库：加数量、加金额、重算移动加权均价，写 IN 流水。 */
    StockChangeResult increase(StockChangeCmd cmd);

    /** 出库：条件更新防超卖，按当前均价结转成本，写 OUT 流水。 */
    StockChangeResult decrease(StockChangeCmd cmd);

    /** 期初/调整：直接设定目标数量与金额，写 ADJUST 流水。 */
    StockChangeResult adjustTo(StockChangeCmd cmd);
}

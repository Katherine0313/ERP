/**
 * 业务枚举字典。
 *
 * 与后端表结构中的取值严格对应。
 */

/** 商品状态：0草稿 1启用 2停售 3淘汰 */
export const PRODUCT_STATUS = [
    { value: '0', label: '草稿', color: 'default' },
    { value: '1', label: '启用', color: 'success' },
    { value: '2', label: '停售', color: 'warning' },
    { value: '3', label: '淘汰', color: 'danger' },
]

/** 价格类型：1采购 2零售 3批发 4最低 5客户等级 6客户协议 7供应商 */
export const PRICE_TYPE = [
    { value: '1', label: '采购价' },
    { value: '2', label: '零售价' },
    { value: '3', label: '销售价' },
    { value: '4', label: '最低售价' },
    { value: '5', label: '客户等级价' },
    { value: '6', label: '客户协议价' },
    { value: '7', label: '供应商价' },
]

/** 价格对象类型：0无 1客户 2供应商 */
export const PARTNER_TYPE = [
    { value: '0', label: '不限' },
    { value: '1', label: '客户' },
    { value: '2', label: '供应商' },
]

/** 是否启用：0否 1是 */
export const ENABLE_FLAG = [
    { value: '1', label: '启用', color: 'success' },
    { value: '0', label: '停用', color: 'default' },
]

/** 用户/是否标记的显示值：1是 0否（与后端 varchar 字段对应） */
export const YES_NO = [
    { value: '1', label: '是' },
    { value: '0', label: '否' },
]

/** SKU 笛卡尔积组合数上限，与后端 ProductServiceImpl.MAX_SKU_COUNT 保持一致 */
export const MAX_SKU_COUNT = 50

/** 客户类型：1企业客户 2个人客户 */
export const CUSTOMER_TYPE = [
    { value: '1', label: '企业客户', color: 'blue' },
    { value: '2', label: '个人客户', color: 'purple' },
]

/** 客户等级，与后端 CustomerServiceImpl.CUSTOMER_LEVELS 保持一致 */
export const CUSTOMER_LEVEL = [
    { value: '普通', label: '普通' },
    { value: '银卡', label: '银卡' },
    { value: '金卡', label: '金卡' },
    { value: '钻石', label: '钻石' },
]

/** 客户分类，与后端 CustomerServiceImpl.CUSTOMER_CATEGORIES 保持一致 */
export const CUSTOMER_CATEGORY = [
    { value: 'RETAIL', label: '零售散客', color: 'green' },
    { value: 'WHOLESALE', label: '经销商', color: 'blue' },
    { value: 'CORP', label: '企业大客户', color: 'gold' },
    { value: 'INTERNAL', label: '内部门店', color: 'default' },
]

/** 客户渠道账号的渠道枚举，与后端 CustomerChannelServiceImpl.CHANNELS 保持一致 */
export const CUSTOMER_CHANNEL = [
    { value: 'ECOMMERCE', label: '电商', color: 'blue' },
    { value: 'POS', label: '门店', color: 'green' },
    { value: 'MANUAL', label: '手工', color: 'default' },
]

/** 订单渠道，与后端 SaleOrderServiceImpl.CHANNELS 保持一致 */
export const ORDER_CHANNEL = [
    { value: 'MANUAL', label: '手工', color: 'default' },
    { value: 'POS', label: '门店', color: 'green' },
    { value: 'ECOMMERCE', label: '电商', color: 'blue' },
]

/** 销售订单状态：0草稿 1已审核 2已作废 */
export const ORDER_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'blue' },
    '2': { text: '已作废', color: 'red' },
}

/** 销售退货状态：0草稿 1已审核 2已作废 */
export const RETURN_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'blue' },
    '2': { text: '已作废', color: 'red' },
}

/** 退货来源：MANUAL手工 ECOMMERCE电商退款 */
export const RETURN_SOURCE_TYPE = {
    MANUAL: '手工',
    ECOMMERCE: '电商退款',
}

/** 收款方式：1现付 2记账 3预收 */
export const PAY_TYPE = {
    '1': '现付',
    '2': '记账',
    '3': '预收',
}

/** 零售单状态：0草稿 1已审核 2已作废，与 retail_order.status 一致 */
export const RETAIL_ORDER_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'blue' },
    '2': { text: '已作废', color: 'red' },
}

/** 零售收款方式，与后端 RetailOrderServiceImpl 的 payMethod 白名单一致 */
export const RETAIL_PAY_METHOD = {
    CASH: '现金',
    WECHAT: '微信',
    ALIPAY: '支付宝',
    CARD: '银行卡',
}

/** 零售退货单状态：0草稿 1已审核 2已作废，与 retail_return.status 一致 */
export const RETAIL_RETURN_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'blue' },
    '2': { text: '已作废', color: 'red' },
}

/** 零售退款方式，与后端 RetailReturnServiceImpl 的白名单一致 */
export const RETAIL_REFUND_METHOD = {
    CASH: '现金',
    WECHAT: '微信',
    ALIPAY: '支付宝',
    CARD: '银行卡',
}

/** 库存单据状态：0草稿 1已审核 2已作废，与 stock_bill.status 一致 */
export const STOCK_BILL_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'blue' },
    '2': { text: '已作废', color: 'red' },
}

/** 库存单据类型，与 StockBillServiceImpl.ALLOWED_TYPES 一致 */
export const STOCK_BILL_TYPE = {
    PURCHASE_IN: '采购入库',
    OTHER_IN: '其他入库',
    OTHER_OUT: '其他出库',
    TRANSFER: '调拨单',
    CHECK: '盘点单',
    SALES_OUT: '销售出库',
}

/** 仓储库存流水业务类型 */
export const WAREHOUSE_STOCK_BIZ_TYPE = {
    RETAIL_SALE: '零售出库',
    RETAIL_SALE_REVERSE: '零售反审核',
    RETAIL_RETURN: '退货入库',
    RETAIL_RETURN_REVERSE: '退货反审核',
    OPENING: '期初',
    ADJUST: '调整',
    PURCHASE_IN: '采购入库',
    PURCHASE_IN_REVERSE: '采购入库冲销',
    PURCHASE_RETURN: '采购退货',
    PURCHASE_RETURN_REVERSE: '采购退货冲销',
    OTHER_IN: '其他入库',
    OTHER_IN_REVERSE: '其他入库冲销',
    OTHER_OUT: '其他出库',
    OTHER_OUT_REVERSE: '其他出库冲销',
    TRANSFER_OUT: '调拨出库',
    TRANSFER_IN: '调拨入库',
    TRANSFER_OUT_REVERSE: '调拨出库冲销',
    TRANSFER_IN_REVERSE: '调拨入库冲销',
    CHECK: '盘点调整',
    CHECK_REVERSE: '盘点冲销',
    SALES_OUT: '销售出库',
    SALES_OUT_REVERSE: '销售出库冲销',
}

/** 库存预警级别 */
export const STOCK_WARNING_LEVEL = {
    LOW: { text: '低库存', color: 'red' },
    HIGH: { text: '高库存', color: 'orange' },
    NORMAL: { text: '库存正常', color: 'green' },
}

/** 零售库存流水业务类型，与 retail_stock_flow.biz_type 一致 */
export const RETAIL_STOCK_BIZ_TYPE = {
    RETAIL_SALE: '零售出库',
    RETAIL_RETURN: '退货入库',
    RETAIL_RETURN_REVERSE: '退货反审核',
    OPENING: '期初',
    ADJUST: '调整',
}

/** 财务账户类型，需与后端 FinanceAccountType 枚举保持一致 */
export const FINANCE_ACCOUNT_TYPE = [
    { value: 'CASH', label: '现金', color: 'gold' },
    { value: 'BANK', label: '银行', color: 'blue' },
    { value: 'WECHAT', label: '微信', color: 'green' },
    { value: 'ALIPAY', label: '支付宝', color: 'geekblue' },
    { value: 'PLATFORM', label: '平台清算', color: 'purple' },
    { value: 'OTHER', label: '其他', color: 'default' },
]

/** 资金单类型 */
export const FINANCE_BILL_TYPE = {
    RECEIPT: '收款单',
    REFUND: '退款单',
    TRANSFER: '转账单',
    OTHER_IN: '其他收入单',
    OTHER_OUT: '其他支出单',
}

/** 资金单状态：0草稿 1已审核 2已作废 3已冲销 */
export const FINANCE_BILL_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'success' },
    '2': { text: '已作废', color: 'red' },
    '3': { text: '已冲销', color: 'orange' },
}

/** 财务收支方向 */
export const FINANCE_DIRECTION = {
    IN: { text: '收入', color: 'green' },
    OUT: { text: '支出', color: 'red' },
}

/** 账户流水类型 */
export const FINANCE_FLOW_KIND = {
    NORMAL: '正常',
    REVERSE: '冲销',
}

/** 应收状态 */
export const FINANCE_RECEIVABLE_STATUS = {
    ACTIVE: { text: '有效', color: 'success' },
    CANCELLED: { text: '已取消', color: 'default' },
}

/** 采购单据状态：0草稿 1已审核 2已作废 */
export const PURCHASE_BILL_STATUS = {
    '0': { text: '草稿', color: 'default' },
    '1': { text: '已审核', color: 'success' },
    '2': { text: '已作废', color: 'red' },
}

/** 采购订单入库进度：0未入库 1部分入库 2全部入库 */
export const PURCHASE_EXECUTE_STATUS = {
    '0': { text: '未入库', color: 'default' },
    '1': { text: '部分入库', color: 'orange' },
    '2': { text: '全部入库', color: 'green' },
}

/** 请购单转单进度：0未转单 1部分转单 2已转单 */
export const PURCHASE_TRANSFER_STATUS = {
    '0': { text: '未转单', color: 'default' },
    '1': { text: '部分转单', color: 'orange' },
    '2': { text: '已转单', color: 'green' },
}

/** 采购来源类型 */
export const PURCHASE_SOURCE_TYPE = {
    MANUAL: '手工新增',
    REQUISITION: '请购单转入',
    ORDER: '采购订单',
    IN: '采购入库',
}

/** 供应商类型：1企业 2个人 */
export const SUPPLIER_TYPE = [
    { value: '1', label: '企业', color: 'blue' },
    { value: '2', label: '个人', color: 'purple' },
]

/** 供应商分类 */
export const SUPPLIER_CATEGORY = [
    { value: 'GOODS', label: '商品' },
    { value: 'MATERIAL', label: '原材料' },
    { value: 'SERVICE', label: '服务' },
    { value: 'OTHER', label: '其他' },
]

/** 报表分组维度 */
export const REPORT_GROUP_BY = [
    { value: 'SKU', label: '按 SKU' },
    { value: 'PRODUCT', label: '按商品' },
    { value: 'CATEGORY', label: '按类目' },
    { value: 'DEPOT', label: '按仓库' },
]

/**
 * 按字典取值对应的标签。
 */
export function labelOf(dict, value) {
    for (const item of dict) {
        if (item.value === value) {
            return item.label
        }
    }
    return '-'
}

/**
 * 按字典取值对应的颜色。
 */
export function colorOf(dict, value) {
    for (const item of dict) {
        if (item.value === value) {
            return item.color || 'default'
        }
    }
    return 'default'
}

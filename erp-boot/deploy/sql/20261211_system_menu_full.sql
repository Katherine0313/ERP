-- ============================================================================
-- 全量侧边栏菜单补齐（按 erp-web/src/router/index.js 对齐）
--
-- 适用：MySQL 5.7 / 8.0；可重复执行（幂等）
-- 背景：system_phase1.sql 只灌了 11 条系统管理菜单，而 SideMenu.vue 在菜单接口
--       成功后会整表替换静态菜单，导致当前用户（超管）侧边栏只剩「系统管理」，
--       商品/销售/采购/仓储/财务/报表/零售等业务模块全部消失。
-- 本脚本：
--   1) 补齐「首页」+ 8 个业务模块目录及其 44 个菜单（共 53 条，M/C 类型）
--   2) 给 SUPER_ADMIN 角色补 sys_role_menu 授权（角色管理里可见勾选状态）
-- 说明：
--   - 固定 id 100~909，避开 system_phase1.sql 已使用的 1000~2003；
--   - path 必须与 router 严格一致：SideMenu.buildFromMenus 直接把 path 拼成
--     `/layout/${path}`，目录带前导斜杠、子菜单用完整相对路径；
--   - 业务模块 controller 没有 @RequiresPermission，前端也无 v-perm，
--     因此不需要新增 F 类型按钮权限点；
--   - 重复执行只会按 id 覆盖本脚本管理的字段，不影响系统管理原有菜单。
-- ============================================================================

START TRANSACTION;

-- ---------------------------------------------------------------------------
-- 1. 首页 + 8 个业务一级目录（parent_id = 0）
--    sort 与 router 中模块顺序一致；系统管理既有 sort=90，自然排在最后
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (100, 0, 0, '首页',     'C', NULL, 'home',      'home/Home',    'HomeOutlined',        0,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (200, 0, 0, '商品管理', 'M', NULL, '/product',  NULL,           'ShopOutlined',       10,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (300, 0, 0, '基础资料', 'M', NULL, '/basic',    NULL,           'TeamOutlined',       20,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (400, 0, 0, '销售管理', 'M', NULL, '/sale',     NULL,           'ShoppingCartOutlined',30,1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (500, 0, 0, '采购管理', 'M', NULL, '/purchase', NULL,           'CarOutlined',        40,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (600, 0, 0, '报表查询', 'M', NULL, '/report',   NULL,           'BarChartOutlined',   50,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (700, 0, 0, '零售管理', 'M', NULL, '/retail',   NULL,           'ShopOutlined',       60,  1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (800, 0, 0, '财务管理', 'M', NULL, '/finance',  NULL,           'AccountBookOutlined',70,1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (900, 0, 0, '仓储管理', 'M', NULL, '/warehouse',NULL,           'DatabaseOutlined',   80,  1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 2. 商品管理 / 基础资料
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (201, 0, 200, '商品类别',     'C', NULL, 'product/product-category',       'product/ProductCategoryList',      'AppstoreOutlined',      1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (202, 0, 200, '商品信息',     'C', NULL, 'product/product-info',           'product/ProductInfoList',          'ShoppingOutlined',      2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (203, 0, 200, '多单位',       'C', NULL, 'product/product-unit',           'product/ProductUnit',              'DeploymentUnitOutlined',3,1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (204, 0, 200, '商品属性',     'C', NULL, 'product/product-attribute-group','product/ProductAttributeGroupList','TagsOutlined',          4, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (205, 0, 200, '多属性',       'C', NULL, 'product/product-attribute-value','product/ProductAttributeValueList','AppstoreOutlined',      5, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (301, 0, 300, '客户信息',     'C', NULL, 'basic/customer',                 'basic/CustomerList',               'UserOutlined',          1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (302, 0, 300, '销售员',       'C', NULL, 'basic/saler',                    'basic/SalerList',                  'IdcardOutlined',        2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (303, 0, 300, '供应商',       'C', NULL, 'basic/supplier',                 'basic/SupplierList',               'ShopOutlined',          3, 1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 3. 销售管理 / 采购管理
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (401, 0, 400, '销售订单',     'C', NULL, 'sale/order',            'sale/SaleOrderList',        'ShoppingOutlined',     1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (402, 0, 400, '销售退货',     'C', NULL, 'sale/return',           'sale/SaleReturnList',       'SyncOutlined',         2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (403, 0, 400, '销售统计',     'C', NULL, 'sale/stat',             'report/SaleStatReport',     'LineChartOutlined',    3, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (404, 0, 400, '电商映射',     'C', NULL, 'sale/ecommerce-mapping','sale/EcommerceMappingList', 'ApiOutlined',          4, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (405, 0, 400, '电商同步',     'C', NULL, 'sale/ecommerce-sync',   'sale/EcommerceSyncList',    'SyncOutlined',         5, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (501, 0, 500, '请购单',       'C', NULL, 'purchase/requisition',  'purchase/PurchaseRequisitionList','FileSearchOutlined',1,1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (502, 0, 500, '采购订单',     'C', NULL, 'purchase/order',        'purchase/PurchaseOrderList','ShoppingOutlined',     2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (503, 0, 500, '采购入库',     'C', NULL, 'purchase/in',           'purchase/PurchaseInList',  'ImportOutlined',       3, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (504, 0, 500, '采购退货',     'C', NULL, 'purchase/return',       'purchase/PurchaseReturnList','ExportOutlined',      4, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (505, 0, 500, '采购统计',     'C', NULL, 'purchase/stat',         'report/PurchaseStatReport','BarChartOutlined',     5, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (506, 0, 500, '供应商对账',   'C', NULL, 'purchase/supplier-statement','report/SupplierStatementReport','TeamOutlined',6,1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 4. 报表查询 / 零售管理
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (601, 0, 600, '进销存统计',   'C', NULL, 'report/in-out',         'report/InOutStatReport',     'BarChartOutlined',  1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (701, 0, 700, '零售开单',     'C', NULL, 'retail/order',          'retail/RetailOrderList',     'ShoppingOutlined',  1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (702, 0, 700, '零售退货',     'C', NULL, 'retail/return',         'retail/RetailReturnList',    'RollbackOutlined',  2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (703, 0, 700, '零售库存',     'C', NULL, 'retail/stock',          'retail/RetailStockList',     'DatabaseOutlined',  3, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (704, 0, 700, '零售统计',     'C', NULL, 'retail/report',         'retail/RetailReport',        'LineChartOutlined', 4, 1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 5. 财务管理（10 项）
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (801, 0, 800, '账户管理',   'C', NULL, 'finance/account',      'finance/AccountList',         'IdcardOutlined',      1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (802, 0, 800, '账户流水',   'C', NULL, 'finance/flow',         'finance/FinanceFlowList',     'FileSearchOutlined',  2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (803, 0, 800, '收款单',     'C', NULL, 'finance/receipt',      'finance/ReceiptList',         'ImportOutlined',      3, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (804, 0, 800, '退款单',     'C', NULL, 'finance/refund',       'finance/RefundList',          'ExportOutlined',      4, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (805, 0, 800, '转账单',     'C', NULL, 'finance/transfer',     'finance/TransferList',        'SwapOutlined',        5, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (806, 0, 800, '其他收支',   'C', NULL, 'finance/other',        'finance/OtherBillList',       'AppstoreOutlined',    6, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (807, 0, 800, '应收管理',   'C', NULL, 'finance/receivable',   'finance/ReceivableList',      'DatabaseOutlined',    7, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (808, 0, 800, '客户对账单', 'C', NULL, 'finance/statement',    'finance/CustomerStatement',   'BarChartOutlined',    8, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (809, 0, 800, '账户统计',   'C', NULL, 'finance/account-stat', 'report/AccountStatReport',    'LineChartOutlined',   9, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (810, 0, 800, '收支类别',   'C', NULL, 'finance/inout-item',   'finance/InoutItemList',       'TagsOutlined',       10, 1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 6. 仓储管理（10 项）
-- ---------------------------------------------------------------------------
INSERT INTO `sys_menu`
  (`id`, `tenant_id`, `parent_id`, `menu_name`, `menu_type`, `perms`, `path`,
   `component`, `icon`, `sort`, `visible`, `status`, `remark`,
   `is_deleted`, `deleted_token`, `create_time`, `update_time`)
VALUES
  (901, 0, 900, '库存查询',     'C', NULL, 'warehouse/stock',            'warehouse/StockList',           'AppstoreOutlined',     1, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (902, 0, 900, '库存流水',     'C', NULL, 'warehouse/stock-flow',       'warehouse/StockFlowList',       'FileSearchOutlined',   2, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (903, 0, 900, '入库单',       'C', NULL, 'warehouse/stock-in',         'warehouse/StockInList',         'ImportOutlined',       3, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (904, 0, 900, '出库单',       'C', NULL, 'warehouse/stock-out',        'warehouse/StockOutList',        'ExportOutlined',       4, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (905, 0, 900, '调拨单',       'C', NULL, 'warehouse/transfer',         'warehouse/TransferList',        'SwapOutlined',         5, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (906, 0, 900, '盘点单',       'C', NULL, 'warehouse/check',            'warehouse/CheckList',           'CheckCircleOutlined',  6, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (907, 0, 900, '销售出库单',   'C', NULL, 'warehouse/sales-out',        'warehouse/SalesOutList',        'ExportOutlined',       7, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (908, 0, 900, '库存预警',     'C', NULL, 'warehouse/warning',          'warehouse/StockWarning',        'WarningOutlined',      8, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (909, 0, 900, '出入库汇总',   'C', NULL, 'warehouse/report',           'warehouse/InOutReport',         'BarChartOutlined',     9, 1, 1, '路由补齐', '0', '0', NOW(), NOW()),
  (910, 0, 900, '调拨明细',     'C', NULL, 'warehouse/transfer-detail',  'report/TransferDetailReport',   'SwapOutlined',        10, 1, 1, '路由补齐', '0', '0', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`), `menu_type` = VALUES(`menu_type`),
  `path` = VALUES(`path`), `component` = VALUES(`component`),
  `icon` = VALUES(`icon`), `sort` = VALUES(`sort`),
  `visible` = 1, `status` = 1, `is_deleted` = '0', `update_time` = NOW();

-- ---------------------------------------------------------------------------
-- 7. 超级管理员角色授权全部目录/菜单
--    超管本身绕过鉴权，这里补齐是为了「角色管理-分配菜单」显示一致，
--    也让非超管角色可直接复制授权模板。
-- ---------------------------------------------------------------------------
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `create_time`)
SELECT r.id, m.id, NOW()
FROM `sys_role` r
JOIN `sys_menu` m ON m.`is_deleted` = '0' AND m.`menu_type` IN ('M', 'C') AND m.`status` = 1
WHERE r.`role_code` = 'SUPER_ADMIN' AND r.`is_deleted` = '0'
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_menu` srm
    WHERE srm.`role_id` = r.id AND srm.`menu_id` = m.id
  );

COMMIT;

-- ---------------------------------------------------------------------------
-- 8. 验证：一级根项应为 10 个（首页 + 8 个业务模块 + 系统管理）
-- ---------------------------------------------------------------------------
SELECT id, parent_id, menu_name, menu_type, path, icon, sort
FROM `sys_menu`
WHERE `is_deleted` = '0' AND `menu_type` IN ('M', 'C') AND `parent_id` = 0
ORDER BY sort, id;

SELECT parent_id, COUNT(*) AS child_count
FROM `sys_menu`
WHERE `is_deleted` = '0' AND `menu_type` IN ('M', 'C') AND `parent_id` > 0
GROUP BY parent_id ORDER BY parent_id;

import { createRouter, createWebHistory, RouterView } from 'vue-router'
import {
  ApiOutlined,
  AppstoreOutlined,
  BarChartOutlined,
  CheckCircleOutlined,
  DatabaseOutlined,
  DeploymentUnitOutlined,
  FileSearchOutlined,
  HomeOutlined,
  IdcardOutlined,
  ImportOutlined,
  ExportOutlined,
  LineChartOutlined,
  RollbackOutlined,
  ShopOutlined,
  ShoppingCartOutlined,
  ShoppingOutlined,
  SwapOutlined,
  SyncOutlined,
  TagsOutlined,
  WarningOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons-vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [{
    path: '/',
    redirect: '/login',
  },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/pages/login/Login.vue'),
    },
    {
      path: '/layout',
      name: 'Layout',
      redirect: '/layout/home',
      component: () => import('@/pages/layout/Layout.vue'),
      children: [
          {
            path: 'home',
            name: 'Home',
            meta: { title: '首页', icon: HomeOutlined, showInMenu: true },
            component: () => import('@/pages/home/Home.vue'),
          },
        {
          path: 'profile',
          name: 'Profile',
          meta: { title: '个人中心', showInMenu: false },
          component: () => import('@/pages/layout/Profile.vue'),
        },
        {
          path: 'product',
          name: 'Product',
          redirect: '/layout/product/product-category',
          component: RouterView,
          meta: { title: '商品管理', icon: ShopOutlined, showInMenu: true },
          children: [
            {
              path: 'product-category',
              name: 'ProductCategory',
              meta: { title: '商品类别', icon: AppstoreOutlined, showInMenu: true },
              component: () => import('@/pages/product/ProductCategoryList.vue'),
            },
            {
              path: 'product-info',
              name: 'ProductInfo',
              meta: { title: '商品信息', icon: ShoppingOutlined, showInMenu: true },
              component: () => import('@/pages/product/ProductInfoList.vue'),
            },
            {
              path: 'product-unit',
              name: 'ProductUnit',
              meta: { title: '多单位', icon: DeploymentUnitOutlined, showInMenu: true },
              component: () => import('@/pages/product/ProductUnit.vue'),
            },
            {
              path: 'product-attribute-group',
              name: 'ProductAttributeGroup',
              meta: { title: '商品属性', icon: TagsOutlined, showInMenu: true },
              component: () => import('@/pages/product/ProductAttributeGroupList.vue'),
            },
            {
              path: 'product-attribute-value',
              name: 'ProductAttributeValue',
              meta: { title: '多属性', icon: AppstoreOutlined, showInMenu: true },
              component: () => import('@/pages/product/ProductAttributeValueList.vue'),
            },
          ],
        },
        {
          path: 'basic',
          name: 'Basic',
          redirect: '/layout/basic/customer',
          component: RouterView,
          meta: { title: '基础资料', icon: TeamOutlined, showInMenu: true },
          children: [
            {
              path: 'customer',
              name: 'Customer',
              meta: { title: '客户信息', icon: UserOutlined, showInMenu: true },
              component: () => import('@/pages/basic/CustomerList.vue'),
            },
            {
              path: 'saler',
              name: 'Saler',
              meta: { title: '销售员', icon: IdcardOutlined, showInMenu: true },
              component: () => import('@/pages/basic/SalerList.vue'),
            },
          ],
        },
        {
          path: 'sale',
          name: 'Sale',
          redirect: '/layout/sale/order',
          component: RouterView,
          meta: { title: '销售管理', icon: ShoppingCartOutlined, showInMenu: true },
          children: [
            {
              path: 'order',
              name: 'SaleOrder',
              meta: { title: '销售订单', icon: ShoppingOutlined, showInMenu: true },
              component: () => import('@/pages/sale/SaleOrderList.vue'),
            },
            {
              path: 'return',
              name: 'SaleReturn',
              meta: { title: '销售退货', icon: SyncOutlined, showInMenu: true },
              component: () => import('@/pages/sale/SaleReturnList.vue'),
            },
            {
              path: 'ecommerce-mapping',
              name: 'EcommerceMapping',
              meta: { title: '电商映射', icon: ApiOutlined, showInMenu: true },
              component: () => import('@/pages/sale/EcommerceMappingList.vue'),
            },
            {
              path: 'ecommerce-sync',
              name: 'EcommerceSync',
              meta: { title: '电商同步', icon: SyncOutlined, showInMenu: true },
              component: () => import('@/pages/sale/EcommerceSyncList.vue'),
            },
          ],
        },
        {
          path: 'retail',
          name: 'Retail',
          redirect: '/layout/retail/order',
          component: RouterView,
          meta: { title: '零售管理', icon: ShopOutlined, showInMenu: true },
          children: [
            {
              path: 'order',
              name: 'RetailOrder',
              meta: { title: '零售开单', icon: ShoppingOutlined, showInMenu: true },
              component: () => import('@/pages/retail/RetailOrderList.vue'),
            },
            {
              path: 'return',
              name: 'RetailReturn',
              meta: { title: '零售退货', icon: RollbackOutlined, showInMenu: true },
              component: () => import('@/pages/retail/RetailReturnList.vue'),
            },
            {
              path: 'stock',
              name: 'RetailStock',
              meta: { title: '零售库存', icon: DatabaseOutlined, showInMenu: true },
              component: () => import('@/pages/retail/RetailStockList.vue'),
            },
            {
              path: 'report',
              name: 'RetailReport',
              meta: { title: '零售统计', icon: LineChartOutlined, showInMenu: true },
              component: () => import('@/pages/retail/RetailReport.vue'),
            },
          ],
        },
        {
          path: 'warehouse',
          name: 'Warehouse',
          redirect: '/layout/warehouse/stock-in',
          component: RouterView,
          meta: { title: '仓储管理', icon: DatabaseOutlined, showInMenu: true },
          children: [
            {
              path: 'stock',
              name: 'WarehouseStock',
              meta: { title: '库存查询', icon: AppstoreOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/StockList.vue'),
            },
            {
              path: 'stock-flow',
              name: 'WarehouseStockFlow',
              meta: { title: '库存流水', icon: FileSearchOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/StockFlowList.vue'),
            },
            {
              path: 'stock-in',
              name: 'StockIn',
              meta: { title: '入库单', icon: ImportOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/StockInList.vue'),
            },
            {
              path: 'stock-out',
              name: 'StockOut',
              meta: { title: '出库单', icon: ExportOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/StockOutList.vue'),
            },
            {
              path: 'transfer',
              name: 'Transfer',
              meta: { title: '调拨单', icon: SwapOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/TransferList.vue'),
            },
            {
              path: 'check',
              name: 'Check',
              meta: { title: '盘点单', icon: CheckCircleOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/CheckList.vue'),
            },
            {
              path: 'sales-out',
              name: 'SalesOut',
              meta: { title: '销售出库单', icon: ExportOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/SalesOutList.vue'),
            },
            {
              path: 'warning',
              name: 'StockWarning',
              meta: { title: '库存预警', icon: WarningOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/StockWarning.vue'),
            },
            {
              path: 'report',
              name: 'WarehouseReport',
              meta: { title: '出入库汇总', icon: BarChartOutlined, showInMenu: true },
              component: () => import('@/pages/warehouse/InOutReport.vue'),
            },
          ],
        }
      ]
    },
    // 404 兜底，必须放在所有路由之后
    {
      path: '/:pathMatch(.*)*',
      name: 'NotFound',
      component: () => import('@/pages/Exp404.vue'),
    },
  ],
})

export default router

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  AccountBookOutlined,
  ApiOutlined,
  ApartmentOutlined,
  AppstoreOutlined,
  BarChartOutlined,
  BookOutlined,
  CarOutlined,
  CheckCircleOutlined,
  ClusterOutlined,
  ControlOutlined,
  DatabaseOutlined,
  DeploymentUnitOutlined,
  ExportOutlined,
  FileSearchOutlined,
  HomeOutlined,
  IdcardOutlined,
  ImportOutlined,
  LineChartOutlined,
  MenuOutlined,
  RollbackOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  ShopOutlined,
  ShoppingCartOutlined,
  ShoppingOutlined,
  SwapOutlined,
  SyncOutlined,
  TagsOutlined,
  TeamOutlined,
  UserOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'
import { getCurrentUserMenus } from '@/api/system/menu.js'

defineProps({
  menuTheme: { type: String, default: 'light' },
})

const route = useRoute()
const router = useRouter()

// 后端菜单的 icon 字段存图标名，这里按需映射，避免全量引入图标
const ICONS = {
  AccountBookOutlined,
  ApiOutlined,
  ApartmentOutlined,
  AppstoreOutlined,
  BarChartOutlined,
  BookOutlined,
  CarOutlined,
  CheckCircleOutlined,
  ClusterOutlined,
  ControlOutlined,
  DatabaseOutlined,
  DeploymentUnitOutlined,
  ExportOutlined,
  FileSearchOutlined,
  HomeOutlined,
  IdcardOutlined,
  ImportOutlined,
  LineChartOutlined,
  MenuOutlined,
  RollbackOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  ShopOutlined,
  ShoppingCartOutlined,
  ShoppingOutlined,
  SwapOutlined,
  SyncOutlined,
  TagsOutlined,
  TeamOutlined,
  UserOutlined,
  WarningOutlined,
}
const iconOf = name => ICONS[name] || AppstoreOutlined

/** 后端菜单树转 antd 菜单项：菜单 path 拼上 /layout 前缀作为跳转地址 */
function buildFromMenus(list) {
  return (list || [])
      .map(item => {
        const fullPath = item.path ? `/layout/${String(item.path).replace(/^\//, '')}` : ''
        const children = buildFromMenus(item.children)
        if (children.length) {
          return { key: fullPath || `menu-${item.id}`, title: item.menuName, icon: iconOf(item.icon), children }
        }
        return { key: fullPath || `menu-${item.id}`, title: item.menuName, icon: iconOf(item.icon) }
      })
      // 没有子菜单的目录节点不展示，避免出现点不动的空目录
      .filter(item => item.key.startsWith('/layout/') || item.children?.length)
}

/** 静态兜底菜单：直接由路由表生成，接口异常时仍能正常切换页面 */
function buildFromRoutes(children, parentPath = '/layout') {
  return (children || [])
      .filter(item => item.meta?.showInMenu)
      .map(item => {
        const fullPath = `${parentPath}/${item.path}`
        const children = buildFromRoutes(item.children, fullPath)
        if (children.length) {
          return { key: fullPath, title: item.meta.title, icon: item.meta.icon, children }
        }
        return { key: fullPath, title: item.meta.title, icon: item.meta.icon }
      })
}

const layoutRoute = router.options.routes.find(item => item.name === 'Layout')
const items = ref(buildFromRoutes(layoutRoute?.children))

const openKeys = ref([])
const selectedKeys = ref([route.path])

// 路由变化时同步选中项，并展开所在的一级分组
watch(() => route.path, path => {
  selectedKeys.value = [path]
  const segment = path.split('/')[2]
  const parent = segment ? `/layout/${segment}` : ''
  if (parent && !openKeys.value.includes(parent)) {
    openKeys.value = [parent]
  }
}, { immediate: true })

const handleMenuClick = ({ key }) => {
  if (key.startsWith('/layout/')) {
    router.push(key)
  }
}

onMounted(() => {
  // 菜单管理改动后侧边栏立即生效；接口异常时保留路由静态菜单，防止白屏
  getCurrentUserMenus().then(res => {
    const menus = res.data?.data || []
    if (menus.length) {
      items.value = buildFromMenus(menus)
    }
  }).catch(err => {
    console.log('菜单接口加载失败，使用静态菜单兜底', err)
  })
})
</script>

<template>
  <a-menu
      mode="inline"
      :theme="menuTheme"
      v-model:openKeys="openKeys"
      :selectedKeys="selectedKeys"
      style="background: transparent"
      @click="handleMenuClick"
  >
    <template v-for="item in items" :key="item.key">
      <a-sub-menu v-if="item.children?.length" :key="item.key">
        <template #icon>
          <component :is="item.icon" />
        </template>
        <template #title>{{ item.title }}</template>
        <a-menu-item v-for="child in item.children" :key="child.key">
          <component :is="child.icon" />
          <span class="menu-title">{{ child.title }}</span>
        </a-menu-item>
      </a-sub-menu>
      <a-menu-item v-else :key="item.key">
        <component :is="item.icon" />
        <span class="menu-title">{{ item.title }}</span>
      </a-menu-item>
    </template>
  </a-menu>
</template>

<style scoped>
.menu-title {
  margin-left: 2px;
}
</style>

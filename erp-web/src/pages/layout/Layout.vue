<script setup>
import { computed, ref, watch } from 'vue'
import Header from './Header.vue'
import SideMenu from '@/pages/layout/SideMenu.vue'
import Footer from '@/pages/layout/Footer.vue'
import { themePresets } from '@/component/themePresets.js'

const savedTheme = localStorage.getItem('erp-layout-theme')
const selectedTheme = ref(themePresets.some(item => item.key === savedTheme) ? savedTheme : 'light')
const currentTheme = computed(() => themePresets.find(item => item.key === selectedTheme.value))

watch(selectedTheme, value => {
  localStorage.setItem('erp-layout-theme', value)
})
</script>

<template>
    <a-layout class="app-layout" :style="{ '--erp-header-bg': currentTheme.headerColor }" >
      <a-layout-header>
        <Header v-model:theme="selectedTheme" :theme-presets="themePresets" />
      </a-layout-header>
      <a-layout class="app-main">
        <a-layout-sider width="200" :style="{ background: currentTheme.siderColor }">
          <SideMenu :menu-theme="currentTheme.menuTheme" />
        </a-layout-sider>
        <a-layout-content>
          <router-view />
        </a-layout-content>
      </a-layout>
      <a-layout-footer>
        <Footer />
      </a-layout-footer>
    </a-layout>
</template>

<style>
/* 覆盖 antd 默认 header：64px 高、#001529 深色背景、左右 50px padding。
   原先在非 scoped 样式里写 :deep() 不生效，底层深色背景会从上下和两侧露出，形成色带。 */
.ant-layout-header {
  padding: 0;
  height: 56px;
  line-height: 56px;
  background: var(--erp-header-bg);
}

/* 让内容区撑满视口高度，页脚被顶到底部；内容超高时页脚自然跟在后面 */
.app-layout {
  min-height: 100vh;
}
.app-main {
  flex: 1 1 auto;
  min-height: 0;
}
/* 内容区留出内边距，页面不再紧贴侧边栏与页头 */
.app-main .ant-layout-content {
  padding: 12px 16px 16px;
  background: #fff;
}
</style>
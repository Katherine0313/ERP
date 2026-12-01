/**
 * 布局主题预设。
 *
 * 供 Layout 与 Header 等组件共用：key 为主题唯一标识，
 * headerColor / siderColor 为头部与侧边栏背景色，menuTheme 为菜单主题。
 */
export const themePresets = [
  { key: 'light', title: '亮色模式', headerColor: '#1890ff', siderColor: '#ffffff', menuTheme: 'light' },
  { key: 'side-dark', title: '侧边暗色菜单', headerColor: '#1890ff', siderColor: '#001129', menuTheme: 'dark' },
  { key: 'header-dark', title: '顶部暗色菜单', headerColor: '#001129', siderColor: '#ffffff', menuTheme: 'light' },
  { key: 'vscode', title: 'VSCode风', headerColor: '#23272e', siderColor: '#181a1f', menuTheme: 'dark' },
  { key: 'idea', title: 'IDEA风', headerColor: '#2b2b2b', siderColor: '#3c3f41', menuTheme: 'dark' },
  { key: 'green', title: '墨绿风', headerColor: '#013a54', siderColor: '#012c40', menuTheme: 'dark' },
  { key: 'pink', title: '芭比粉', headerColor: '#b6266d', siderColor: '#8c1b52', menuTheme: 'dark' },
  { key: 'purple', title: '暗夜紫', headerColor: '#361f68', siderColor: '#27164a', menuTheme: 'dark' },
  { key: 'china', title: '中国红', headerColor: '#e60000', siderColor: '#b80000', menuTheme: 'dark' },
  { key: 'orange', title: '活力橙', headerColor: '#b1740d', siderColor: '#855a0a', menuTheme: 'dark' },
]

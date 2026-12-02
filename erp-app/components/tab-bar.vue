<template>
	<!-- 底部导航栏：整条由本组件渲染，图标用 iconfont 字体，矢量任意倍率不糊 -->
	<view class="tab-bar">
		<view
			v-for="item in tabs"
			:key="item.path"
			class="tab-bar__item"
			:class="{ 'tab-bar__item--active': item.path === currentPath }"
			@tap="switchTo(item.path)"
		>
			<text class="iconfont tab-bar__icon" :class="item.icon"></text>
			<text class="tab-bar__label">{{ item.text }}</text>
		</view>
	</view>
</template>

<script setup>
import { ref } from 'vue'

const tabs = [
	{ path: 'pages/index/index', text: '首页', icon: 'icon-shouye' },
	{ path: 'pages/application/application', text: '应用', icon: 'icon-yingyong' },
	{ path: 'pages/product/product', text: '产品', icon: 'icon-chanpin' },
	{ path: 'pages/report/report', text: '报表', icon: 'icon-baobiao' },
	{ path: 'pages/my/my', text: '我的', icon: 'icon-wode' }
]

// 当前页 route，兼容前导 / 与 .html 后缀
const pages = getCurrentPages()
const current = pages[pages.length - 1]
const normalize = (route = '') => route.replace(/^\//, '').replace(/\.html$/, '')
const currentPath = ref(normalize(current ? current.route : ''))

function switchTo(path) {
	console.log('[tab-bar] tap:', path, '| current:', currentPath.value)
	if (path === currentPath.value) return

	uni.switchTab({
		url: '/' + path,
		success: () => console.log('[tab-bar] switchTab success:', path),
		fail: (err) => {
			// custom tabBar 下部分平台 switchTab 会静默失败，回退到 reLaunch
			console.error('[tab-bar] switchTab fail:', path, err)
			uni.reLaunch({ url: '/' + path })
		}
	})
}
</script>

<style>
@import url('/static/icon/tab-bar/iconfont.css');

.tab-bar {
	position: fixed;
	left: 0;
	right: 0;
	bottom: 0;
	z-index: 999;
	display: flex;
	align-items: center;
	height: 100rpx;
	padding-bottom: env(safe-area-inset-bottom);
	box-sizing: content-box;
	background-color: #fff;
	border-top: 1px solid #e5e5e5;
}

.tab-bar__item {
	flex: 1;
	display: flex;
	flex-direction: column;
	align-items: center;
	justify-content: center;
	color: #999;
}

.tab-bar__item--active {
	color: #007aff;
}

.tab-bar__icon {
	font-size: 40rpx;
	line-height: 1.2;
}

.tab-bar__label {
	font-size: 20rpx;
	line-height: 1.4;
}
</style>

<template>
	<view class="page">
		<view>产品</view>
		<tab-bar />
	</view>
</template>

<script setup>
</script>

<style>
.page {
	min-height: 100vh;
	box-sizing: border-box;
	padding-top: var(--status-bar-height);
	padding-bottom: 100rpx;
	padding-bottom: calc(100rpx + env(safe-area-inset-bottom));
}
</style>

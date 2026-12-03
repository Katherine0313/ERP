<template>
	<view class="page">
		<view class="nav">
			<text class="nav-title">登录</text>
		</view>

		<view class="content">
			<view class="logo">
				<text class="logo-text">ERP</text>
			</view>

			<view class="form">
				<view class="form-row">
					<input class="form-input" v-model="form.account" maxlength="30" placeholder="请输入账号或手机号"
						placeholder-class="ph" />
				</view>
				<view class="form-row">
					<input class="form-input" :password="!showPassword" v-model="form.password" placeholder="请输入登录密码"
						placeholder-class="ph" />
					<view class="eye" :class="{ 'eye-off': !showPassword }" @click="showPassword = !showPassword">
					</view>
				</view>
			</view>

			<button class="submit-btn" @click="handleLogin">登录</button>

			<view class="links">
				<text class="link" @click="goRegister">没有账号？立即注册</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import {
		ref,
		reactive
	} from 'vue'
	import {
		login
	} from '/api/auth.js'
	import {
		setToken
	} from '@/utils/token.js'

	const showPassword = ref(false)

	const form = reactive({
		account: uni.getStorageSync('lastAccount') || '',
		password: ''
	})

	const toast = (title) => {
		uni.showToast({
			title,
			icon: 'none'
		})
	}

	const goRegister = () => {
		uni.reLaunch({
			url: '/pages/auth/register'
		})
	}

	// 账号密码登录；手机号验证码登录后续再加
const handleLogin = () => {
	const account = form.account.trim()
	if (!account) return toast('请输入账号或手机号')
	if (!form.password) return toast('请输入密码')

	uni.showLoading({ title: '登录中', mask: true })
	login({ account:form.account, password: form.password, platform: 'app' })
		.then(res => {
			uni.hideLoading()
			setToken(res.data.token)
			uni.setStorageSync('isLogin', true)
			uni.setStorageSync('lastAccount', account)
			toast('登录成功')
			setTimeout(() => {
				uni.reLaunch({ url: '/pages/index/index' })
			}, 500)
		})
		.catch(() => {
			// 失败提示已由 request.js 统一弹出后端 msg
			uni.hideLoading()
		})
}
</script>

<style>
	.page {
		min-height: 100vh;
		background-color: #ffffff;
	}

	.nav {
		display: flex;
		align-items: center;
		justify-content: center;
		height: 88rpx;
		padding-top: var(--status-bar-height);
		background-color: #ED7A4C;
	}

	.nav-title {
		font-size: 34rpx;
		font-weight: 600;
		color: #ffffff;
	}

	.content {
		padding: 0 32rpx;
	}

	.logo {
		display: flex;
		align-items: center;
		justify-content: center;
		margin-top: 120rpx;
	}

	.logo-text {
		font-size: 64rpx;
		font-weight: 700;
		letter-spacing: 8rpx;
		color: #ED7A4C;
	}

	.form {
		margin-top: 80rpx;
	}

	.form-row {
		position: relative;
		display: flex;
		align-items: center;
		height: 100rpx;
		border-bottom: 1rpx solid #eeeeee;
	}

	.form-input {
		flex: 1;
		height: 100%;
		font-size: 30rpx;
		color: #333333;
	}

	.ph {
		font-size: 30rpx;
		color: #bbbbbb;
	}

	.eye {
		position: absolute;
		right: 0;
		top: 50%;
		width: 40rpx;
		height: 40rpx;
		transform: translateY(-50%);
	}

	.eye::before {
		content: '';
		position: absolute;
		left: 0;
		top: 9rpx;
		width: 40rpx;
		height: 22rpx;
		box-sizing: border-box;
		border: 2rpx solid #bbbbbb;
		border-radius: 50%;
	}

	.eye::after {
		content: '';
		position: absolute;
		left: 15rpx;
		top: 14rpx;
		width: 10rpx;
		height: 10rpx;
		background-color: #bbbbbb;
		border-radius: 50%;
	}

	.eye-off::after {
		left: -3rpx;
		top: 19rpx;
		width: 46rpx;
		height: 2rpx;
		border-radius: 2rpx;
		transform: rotate(-45deg);
	}

	.submit-btn {
		height: 88rpx;
		line-height: 88rpx;
		margin: 80rpx 0 0;
		font-size: 32rpx;
		color: #ffffff;
		background-color: #ED7A4C;
		border-radius: 8rpx;
	}

	.submit-btn::after {
		border: none;
	}

	.links {
		display: flex;
		justify-content: center;
		margin-top: 32rpx;
	}

	.link {
		font-size: 26rpx;
		color: #ED7A4C;
	}
</style>
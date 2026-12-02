<template>
	<view class="page">
		<!-- 顶部导航 -->
		<view class="nav">
			<view class="nav-back" @click="goBack">
				<view class="back-arrow"></view>
			</view>
			<text class="nav-title">企业注册</text>
		</view>

		<view class="content">
			<view class="form">
				<view class="form-row">
					<input
						class="form-input"
						type="number"
						maxlength="11"
						v-model="form.phone"
						placeholder="请输入手机号"
						placeholder-class="ph"
					/>
				</view>
				<view class="form-row">
					<input
						class="form-input"
						:password="!showPassword"
						v-model="form.password"
						placeholder="请输入登录密码"
						placeholder-class="ph"
					/>
					<view class="eye" :class="{ 'eye-off': !showPassword }" @click="showPassword = !showPassword"></view>
				</view>
				<view class="form-row">
					<input
						class="form-input"
						v-model="form.company"
						placeholder="您企业的名称（必填）"
						placeholder-class="ph"
					/>
				</view>
				<view class="form-row">
					<input class="form-input" v-model="form.name" placeholder="您的姓名" placeholder-class="ph" />
				</view>
				<view class="form-row">
					<text class="form-value">简体中文</text>
				</view>
			</view>

			<button class="submit-btn" :class="{ disabled: !agree }" @click="handleRegister">注册</button>

			<view class="agreement" @click="agree = !agree">
				<view class="checkbox" :class="{ checked: agree }">
					<text v-if="agree" class="checkbox-tick">✓</text>
				</view>
				<text class="agreement-text">我已阅读并同意<text class="link">《服务协议》</text></text>
			</view>

			<view class="links">
				<text class="link" @click="goLogin">已有账号？去登录</text>
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, reactive } from 'vue'

const showPassword = ref(false)
const agree = ref(false)

const form = reactive({
	phone: '',
	password: '',
	company: '',
	name: ''
})

const goBack = () => {
	if (getCurrentPages().length > 1) {
		uni.navigateBack()
	} else {
		goLogin()
	}
}

const goLogin = () => {
	uni.reLaunch({ url: '/pages/login/login' })
}

const toast = (title) => {
	uni.showToast({ title, icon: 'none' })
}

// 暂不对接后端，仅做本地校验与占位提示
const handleRegister = () => {
	if (!agree.value) return toast('请先阅读并同意《服务协议》')
	if (!form.phone) return toast('请输入手机号')
	if (!/^1\d{10}$/.test(form.phone)) return toast('手机号格式不正确')
	if (!form.password) return toast('请输入登录密码')
	if (!form.company) return toast('请输入企业名称')
	// 占位：注册成功先回登录页，后续接后端后改为注册接口成功回调
	toast('注册成功')
	setTimeout(() => {
		uni.reLaunch({ url: '/pages/login/login' })
	}, 800)
}
</script>

<style>
.page {
	min-height: 100vh;
	background-color: #ffffff;
}

/* 顶部导航 */
.nav {
	position: relative;
	display: flex;
	align-items: center;
	justify-content: center;
	height: 88rpx;
	padding-top: var(--status-bar-height);
	background-color: #ED7A4C;
}

.nav-back {
	position: absolute;
	left: 0;
	bottom: 0;
	display: flex;
	align-items: center;
	justify-content: center;
	width: 88rpx;
	height: 88rpx;
}

.back-arrow {
	width: 20rpx;
	height: 20rpx;
	border-left: 4rpx solid #ffffff;
	border-bottom: 4rpx solid #ffffff;
	transform: rotate(45deg);
}

.nav-title {
	font-size: 34rpx;
	font-weight: 600;
	color: #ffffff;
}

.content {
	padding: 32rpx 0 60rpx;
	padding-bottom: calc(60rpx + env(safe-area-inset-bottom));
}

/* 表单 */
.form {
	margin-top: 32rpx;
	padding: 0 32rpx;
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

.form-value {
	font-size: 30rpx;
	color: #333333;
}

.ph {
	font-size: 30rpx;
	color: #bbbbbb;
}

/* 密码显隐 */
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

/* 注册按钮 */
.submit-btn {
	height: 88rpx;
	line-height: 88rpx;
	margin: 60rpx 32rpx 0;
	font-size: 32rpx;
	color: #ffffff;
	background-color: #ED7A4C;
	border-radius: 8rpx;
}

.submit-btn::after {
	border: none;
}

.submit-btn.disabled {
	background-color: #F0C3B4;
}

/* 协议 */
.agreement {
	display: flex;
	align-items: center;
	justify-content: center;
	margin-top: 28rpx;
}

.checkbox {
	display: flex;
	align-items: center;
	justify-content: center;
	width: 32rpx;
	height: 32rpx;
	margin-right: 12rpx;
	box-sizing: border-box;
	border: 2rpx solid #cccccc;
	border-radius: 4rpx;
}

.checkbox.checked {
	background-color: #ED7A4C;
	border-color: #ED7A4C;
}

.checkbox-tick {
	font-size: 20rpx;
	line-height: 1;
	color: #ffffff;
}

.agreement-text {
	font-size: 24rpx;
	color: #666666;
}

.links {
	display: flex;
	justify-content: center;
	margin-top: 24rpx;
}

.link {
	font-size: 24rpx;
	color: #ED7A4C;
}
</style>

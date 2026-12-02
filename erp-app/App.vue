<script>
	export default {
		onLaunch: function() {
			console.log('App Launch')
			// 未登录先进登录页，未注册的用户在登录页自行点“去注册”
			if (!uni.getStorageSync('isLogin')) {
				uni.reLaunch({ url: '/pages/login/login' })
			}
		},
		onShow: function() {
			console.log('App Show')
		},
		onHide: function() {
			console.log('App Hide')
		}
	}
</script>

<style>
	/*每个页面公共css */
</style>

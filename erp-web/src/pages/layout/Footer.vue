<script setup>
const year = new Date().getFullYear()
</script>

<template>
  <div class="footer">ERP 管理系统 © {{ year }} 版权所有</div>
</template>

<style scoped>
.footer {
  text-align: center;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>

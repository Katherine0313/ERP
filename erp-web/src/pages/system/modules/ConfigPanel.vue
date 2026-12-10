<template>
  <div>
    <div class="head">
      <div class="title">{{ title }}</div>
      <div class="tip">配置保存后立即生效；系统配置中的业务开关会影响库存与单据审核逻辑。</div>
    </div>

    <a-spin :spinning="loading">
      <a-form layout="vertical" class="config-form">
        <a-row :gutter="16">
          <a-col v-for="item in items" :key="item.id" :span="12">
            <a-form-item :label="item.configName">
              <a-switch v-if="item.valueType === 'BOOLEAN'" v-model:checked="item.boolValue" />
              <a-input-number v-else-if="item.valueType === 'NUMBER'" v-model:value="item.numberValue"
                              style="width: 100%" />
              <a-input v-else v-model:value="item.configValue" />
              <div class="field-help">
                <span>{{ item.configKey }}</span>
                <span v-if="item.remark"> · {{ item.remark }}</span>
              </div>
            </a-form-item>
          </a-col>
        </a-row>
        <div class="toolbar">
          <a-space>
            <a-button v-perm="savePermission" type="primary" :loading="submitting" @click="onSave">保存配置</a-button>
            <a-button @click="loadData">重置</a-button>
          </a-space>
        </div>
      </a-form>
    </a-spin>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { listPlatformConfig, listSystemConfig, savePlatformConfig, saveSystemConfig } from '@/api/system/config.js'

const props = defineProps({
  group: { type: String, required: true },
  title: { type: String, required: true },
  savePermission: { type: String, required: true },
})

const items = ref([])
const loading = ref(false)
const submitting = ref(false)

const isPlatform = () => props.group === 'PLATFORM'

const loadData = () => {
  loading.value = true
  const request = isPlatform() ? listPlatformConfig : listSystemConfig
  request().then(res => {
    items.value = (res.data.data || []).map(item => ({
      ...item,
      boolValue: item.configValue === 'true',
      numberValue: item.configValue === '' || item.configValue == null ? null : Number(item.configValue),
    }))
  }).catch(err => {
    message.error('配置加载失败，请稍后重试')
    console.log('配置加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const onSave = () => {
  submitting.value = true
  const payload = items.value.map(item => {
    let value = item.configValue
    if (item.valueType === 'BOOLEAN') {
      value = String(item.boolValue)
    } else if (item.valueType === 'NUMBER') {
      value = item.numberValue == null ? '' : String(item.numberValue)
    }
    return { id: item.id, configValue: value }
  })
  const request = isPlatform() ? savePlatformConfig : saveSystemConfig
  request(payload).then(() => {
    message.success('保存成功')
    loadData()
  }).catch(err => {
    console.log('配置保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}

onMounted(loadData)
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.title {
  font-size: 16px;
  font-weight: 600;
}

.tip {
  margin-top: 4px;
  color: #999;
  font-size: 12px;
}

.config-form {
  margin-top: 10px;
}

.field-help {
  margin-top: 4px;
  color: #999;
  font-size: 12px;
}

.toolbar {
  margin-top: 4px;
}
</style>

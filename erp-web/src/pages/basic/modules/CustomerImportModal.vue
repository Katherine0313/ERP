<template>
  <a-modal
      :visible="visible"
      title="导入客户"
      width="660px"
      :footer="null"
      @cancel="close"
  >
    <a-alert
        type="info"
        show-icon
        message="导入规则"
        description="只新增，不覆盖已有客户。客户名称必填且表内唯一；客户编号留空时由系统自动生成，填写后保留原编号，但编号或名称重复都会使该行失败。企业客户填写纳税人识别号时必须同时填写公司全称。"
        style="margin-bottom: 16px"
    />

    <div class="import-row">
      <a-upload
          :before-upload="beforeUpload"
          :show-upload-list="false"
          accept=".xlsx,.xls"
      >
        <a-button>选择 Excel 文件</a-button>
      </a-upload>
      <span v-if="file" class="file-name">{{ file.name }}</span>
      <a-button type="link" @click="onDownloadTemplate">下载模板</a-button>
    </div>

    <div class="columns-hint">
      列顺序不限制，按表头名称识别。模板列：客户名称* / 客户编号 / 客户类型 / 客户分类 / 公司全称 / 法定代表人 /
      纳税人识别号 / 客户等级 / 联系人 / 手机号码 / 联系电话 / 电子邮箱 / 传真 / 地址 / 邮政编码 /
      开户行 / 银行账号 / 期初应收 / 税率(%) / 备注 / 排序 / 状态
    </div>

    <div class="footer-actions">
      <a-space>
        <a-button @click="close">取消</a-button>
        <a-button type="primary" :loading="uploading" @click="onUpload">开始导入</a-button>
      </a-space>
    </div>

    <a-alert
        v-if="result"
        :type="result.fail > 0 ? 'warning' : 'success'"
        show-icon
        :message="`共 ${result.total} 行，成功 ${result.success} 行，失败 ${result.fail} 行`"
        :description="result.messages.join('；')"
        style="margin-top: 16px"
    />
  </a-modal>
</template>

<script setup>
import { ref } from 'vue'
import { message } from 'ant-design-vue'
import { downloadCustomerTemplate, importCustomer } from '@/api/basic/customer.js'

defineProps({ visible: { type: Boolean, default: false } })
const emit = defineEmits(['update:visible', 'imported'])

const file = ref(null)
const uploading = ref(false)
const result = ref(null)

const beforeUpload = (selected) => {
    file.value = selected
    result.value = null
    return false
}

const close = () => {
    emit('update:visible', false)
}

const onUpload = () => {
    if (!file.value) {
        message.warning('请先选择 Excel 文件')
        return
    }
    const formData = new FormData()
    formData.append('file', file.value)
    uploading.value = true
    importCustomer(formData)
        .then(res => {
            result.value = res.data.data
            message.success(`导入完成：成功 ${result.value.success} 条，失败 ${result.value.fail} 条`)
            emit('imported')
        })
        .catch(err => {
            message.error('导入失败')
            console.log('客户导入失败', err)
        })
        .finally(() => {
            uploading.value = false
        })
}

const onDownloadTemplate = () => {
    downloadCustomerTemplate()
        .then(res => {
            const blob = new Blob([res.data], {
                type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
            })
            const url = URL.createObjectURL(blob)
            const link = document.createElement('a')
            link.href = url
            link.download = '客户导入模板.xlsx'
            document.body.appendChild(link)
            link.click()
            document.body.removeChild(link)
            URL.revokeObjectURL(url)
        })
        .catch(err => {
            message.error('模板下载失败')
            console.log('客户模板下载失败', err)
        })
}
</script>

<style scoped>
.import-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.file-name {
  color: #333;
}

.columns-hint {
  margin-top: 12px;
  padding: 8px 12px;
  background: #fafafa;
  color: #666;
  font-size: 12px;
  line-height: 1.7;
}

.footer-actions {
  margin-top: 16px;
  text-align: right;
}
</style>

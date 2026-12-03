<template>
  <a-modal
      :visible="visible"
      :title="`渠道账号 · ${customerName || ''}`"
      width="760px"
      :footer="null"
      @cancel="close"
  >
    <a-alert
        type="info"
        show-icon
        message="渠道账号用于识别老客户"
        description="电商订单按「电商」渠道下的用户 ID 自动关联客户；门店和手工单可用卡号或手机号绑定。一个渠道账号只能绑定一个客户，解绑后新订单不再自动关联。"
        style="margin-bottom: 16px"
    />

    <a-form layout="inline" class="add-row">
      <a-form-item>
        <a-select v-model:value="form.channel" style="width: 110px"
                  :options="CUSTOMER_CHANNEL.map(item => ({ value: item.value, label: item.label }))" />
      </a-form-item>
      <a-form-item>
        <a-input v-model:value="form.channelAccount" placeholder="渠道账号（用户ID / 卡号 / 手机号）"
                 :maxlength="128" style="width: 260px" />
      </a-form-item>
      <a-form-item>
        <a-input v-model:value="form.channelAccountName" placeholder="渠道侧名称（选填）"
                 :maxlength="100" style="width: 180px" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :loading="saving" :disabled="!form.channelAccount"
                  @click="onAdd">
          新增绑定
        </a-button>
      </a-form-item>
    </a-form>

    <a-table :dataSource="rows" :columns="columns" :loading="loading" :pagination="false"
             row-key="id" size="middle" bordered>
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'channel'">
          <a-tag :color="colorOf(CUSTOMER_CHANNEL, record.channel)">
            {{ labelOf(CUSTOMER_CHANNEL, record.channel) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onToggle(record)">
            {{ record.enabled ? '停用' : '启用' }}
          </a-button>
          <a-popconfirm title="解绑后该账号的新订单将不再自动关联此客户，确定解绑？"
                        ok-text="解绑" cancel-text="取消" @confirm="onDelete(record)">
            <a-button type="link" size="small" danger>解绑</a-button>
          </a-popconfirm>
        </template>
      </template>
    </a-table>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import {
  addCustomerChannel,
  deleteCustomerChannel,
  listCustomerChannel,
  updateCustomerChannelStatus,
} from '@/api/basic/customerChannel.js'
import { CUSTOMER_CHANNEL, colorOf, labelOf } from '@/utils/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  customerId: { type: [Number, String], default: null },
  customerName: { type: String, default: '' },
})
const emit = defineEmits(['update:visible'])

const columns = [
  { title: '渠道', dataIndex: 'channel', key: 'channel', width: 90, align: 'center' },
  { title: '渠道账号', dataIndex: 'channelAccount', key: 'channelAccount', ellipsis: true },
  { title: '渠道侧名称', dataIndex: 'channelAccountName', key: 'channelAccountName', width: 150, ellipsis: true },
  { title: '备注', dataIndex: 'remark', key: 'remark', width: 140, ellipsis: true },
  { title: '状态', dataIndex: 'enabled', key: 'enabled', width: 80, align: 'center' },
  { title: '操作', key: 'action', width: 130, align: 'center' },
]

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const form = reactive({ channel: 'ECOMMERCE', channelAccount: '', channelAccountName: '' })

const close = () => emit('update:visible', false)

const loadData = () => {
  if (!props.customerId) {
    rows.value = []
    return
  }
  loading.value = true
  listCustomerChannel(props.customerId)
      .then(res => {
        rows.value = res.data.data || []
      })
      .catch(err => {
        message.error('渠道账号加载失败')
        console.log('客户渠道账号加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

watch(() => props.visible, (visible) => {
  if (visible) {
    form.channel = 'ECOMMERCE'
    form.channelAccount = ''
    form.channelAccountName = ''
    loadData()
  }
})

const onAdd = () => {
  if (!form.channelAccount || !form.channelAccount.trim()) {
    message.warning('请填写渠道账号')
    return
  }
  saving.value = true
  addCustomerChannel(props.customerId, {
    channel: form.channel,
    channelAccount: form.channelAccount.trim(),
    channelAccountName: (form.channelAccountName || '').trim(),
  })
      .then(() => {
        message.success('绑定成功')
        form.channelAccount = ''
        form.channelAccountName = ''
        loadData()
      })
      .catch(err => {
        console.log('渠道账号绑定失败', err)
      })
      .finally(() => {
        saving.value = false
      })
}

const onToggle = (record) => {
  updateCustomerChannelStatus(props.customerId, record.id, !record.enabled)
      .then(() => {
        message.success(record.enabled ? '已停用' : '已启用')
        loadData()
      })
      .catch(err => {
        console.log('渠道账号状态修改失败', err)
      })
}

const onDelete = (record) => {
  deleteCustomerChannel(props.customerId, record.id)
      .then(() => {
        message.success('已解绑')
        loadData()
      })
      .catch(err => {
        console.log('渠道账号解绑失败', err)
      })
}
</script>

<style scoped>
.add-row {
  margin-bottom: 12px;
}
</style>

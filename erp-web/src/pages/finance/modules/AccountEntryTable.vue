<template>
  <div>
    <div class="entry-toolbar">
      <span class="entry-title">账户分录</span>
      <a-button v-if="!isTransfer" type="primary" size="small" @click="addRow">添加账户</a-button>
    </div>

    <a-table
        :data-source="rows"
        :columns="columns"
        :pagination="false"
        :row-key="rowKey"
        size="small"
        bordered
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'accountId'">
          <a-select
              v-model:value="record.accountId"
              show-search
              option-filter-prop="label"
              placeholder="请选择账户"
              :options="accountSelectOptions"
              style="width: 100%"
              @change="touch"
          />
        </template>
        <template v-else-if="column.key === 'direction'">
          <a-tag :color="directionOf(record, index).color">
            {{ directionOf(record, index).text }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'amount'">
          <a-input-number
              v-model:value="record.amount"
              :min="0.01"
              :precision="2"
              style="width: 100%"
              placeholder="金额"
              @update:value="value => onAmountChange(record, value)"
          />
        </template>
        <template v-else-if="column.key === 'remark'">
          <a-input
              v-model:value="record.remark"
              :maxlength="500"
              placeholder="分录备注"
              @update:value="touch"
          />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" danger @click="removeRow(index)">删除</a-button>
        </template>
      </template>
    </a-table>

    <div class="entry-summary">
      <template v-if="isTransfer">
        <span>转出合计：{{ formatAmount(outTotal) }}</span>
        <span>转入合计：{{ formatAmount(inTotal) }}</span>
        <span>差额：{{ formatAmount(round2(outTotal - inTotal)) }}</span>
      </template>
      <span v-else>分录合计：{{ formatAmount(totalAmount) }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { message } from 'ant-design-vue'
import { FINANCE_DIRECTION } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  billType: { type: String, required: true },
  accountOptions: { type: Array, default: () => [] },
})

const emit = defineEmits(['update:modelValue'])
let rowSeq = 0

const rows = computed(() => props.modelValue)
const isTransfer = computed(() => props.billType === 'TRANSFER')
const columns = computed(() => {
  const result = [
    { title: '账户', dataIndex: 'accountId', key: 'accountId' },
    { title: '方向', dataIndex: 'direction', key: 'direction' },
    { title: '金额', dataIndex: 'amount', key: 'amount' },
    { title: '备注', dataIndex: 'remark', key: 'remark' },
  ]
  if (!isTransfer.value) {
    result.push({ title: '操作', key: 'action' })
  }
  return result
})

const accountSelectOptions = computed(() => props.accountOptions.map(item => ({
  value: item.id,
  label: item.accountName || item.name || `账户 ${item.id}`,
})))

const rowKey = row => row._key || row.id
const round2 = value => Math.round((Number(value) + Number.EPSILON) * 100) / 100
const fixedDirection = () => {
  if (props.billType === 'RECEIPT' || props.billType === 'OTHER_IN') return 'IN'
  if (props.billType === 'REFUND' || props.billType === 'OTHER_OUT') return 'OUT'
  return null
}
const directionValue = (record, index) => {
  if (isTransfer.value) return index === 0 ? 'OUT' : 'IN'
  return fixedDirection() || record.direction
}
const directionOf = (record, index) => {
  const value = directionValue(record, index)
  return FINANCE_DIRECTION[value] || { text: value || '-', color: 'default' }
}

const createRow = () => {
  rowSeq += 1
  return {
    _key: `entry_${rowSeq}`,
    accountId: undefined,
    direction: fixedDirection() || (rows.value.length === 0 ? 'OUT' : 'IN'),
    amount: null,
    remark: '',
  }
}

const touch = () => {
  emit('update:modelValue', rows.value)
}
const addRow = () => {
  emit('update:modelValue', [...rows.value, createRow()])
}
const removeRow = index => {
  emit('update:modelValue', rows.value.filter((_, rowIndex) => rowIndex !== index))
}
const onAmountChange = (record, value) => {
  record.amount = value
  if (isTransfer.value) {
    rows.value.forEach(row => {
      row.amount = value
    })
  }
  touch()
}

const sum = direction => round2(rows.value.reduce((total, row, index) => {
  if (direction && directionValue(row, index) !== direction) return total
  return total + Number(row.amount || 0)
}, 0))
const totalAmount = computed(() => sum())
const outTotal = computed(() => sum('OUT'))
const inTotal = computed(() => sum('IN'))

const getEntries = () => rows.value.map((row, index) => ({
  accountId: row.accountId,
  direction: directionValue(row, index),
  amount: row.amount === null || row.amount === undefined ? null : Number(row.amount),
  remark: row.remark || '',
}))

const validate = () => {
  if (isTransfer.value && rows.value.length !== 2) {
    message.warning('转账必须且只能有一条转出和一条转入分录')
    return false
  }
  if (!isTransfer.value && rows.value.length === 0) {
    message.warning('请至少添加一条账户分录')
    return false
  }
  for (let index = 0; index < rows.value.length; index++) {
    const row = rows.value[index]
    if (!row.accountId) {
      message.warning(`第 ${index + 1} 行请选择账户`)
      return false
    }
    const amount = Number(row.amount)
    if (row.amount === null || row.amount === undefined || !Number.isFinite(amount) || amount < 0.01) {
      message.warning(`第 ${index + 1} 行金额必须不小于 0.01`)
      return false
    }
  }
  if (isTransfer.value) {
    if (rows.value[0].accountId === rows.value[1].accountId) {
      message.warning('转出账户与转入账户不能相同')
      return false
    }
    if (Number(rows.value[0].amount).toFixed(2) !== Number(rows.value[1].amount).toFixed(2)) {
      message.warning('转出与转入金额必须相同')
      return false
    }
  }
  return true
}

defineExpose({ validate, getEntries })
</script>

<style scoped>
.entry-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 0;
}

.entry-title {
  font-weight: 500;
}

.entry-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  margin-top: 12px;
  padding: 10px 12px;
  background: #fafafa;
  border-radius: 4px;
}
</style>

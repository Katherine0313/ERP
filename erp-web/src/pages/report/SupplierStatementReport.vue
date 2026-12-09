<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="supplierId" show-search option-filter-prop="label"
                    placeholder="请选择供应商" style="width: 240px" :options="supplierOptions" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="range" style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadData">
            <SearchOutlined />
            查询
          </a-button>
        </a-form-item>
      </a-form>
    </div>

    <a-row :gutter="16" class="stat-row">
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="期初应付" :value="statement.openingPayable || 0" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="本期入库" :value="statement.periodInAmount || 0" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="本期退货" :value="statement.periodReturnAmount || 0" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="期末应付" :value="statement.closingPayable || 0" :precision="2" />
        </a-card>
      </a-col>
    </a-row>

    <a-table :dataSource="statement.records || []" :columns="columns" :loading="loading"
             :pagination="false" row-key="rowKey" size="middle" bordered>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'bizDate'">{{ formatDate(record.bizDate) }}</template>
        <template v-if="column.key === 'bizType'">
          <a-tag :color="record.bizType === 'PURCHASE_IN' ? 'blue' : 'orange'">
            {{ record.bizType === 'PURCHASE_IN' ? '采购入库' : '采购退货' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'inAmount' || column.key === 'returnAmount'
                        || column.key === 'paidAmount' || column.key === 'balance'">
          {{ formatAmount(record[column.key]) }}
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { reportSupplierStatement } from '@/api/report/purchase.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { formatAmount } from '@/utils/number.js'

const loading = ref(false)
const supplierId = ref(undefined)
const range = ref([dayjs().subtract(29, 'day'), dayjs()])
const supplierOptions = ref([])
const statement = ref({})

const columns = [
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '类型', dataIndex: 'bizType', key: 'bizType' },
  { title: '单号', dataIndex: 'bizNo', key: 'bizNo' },
  { title: '入库金额', dataIndex: 'inAmount', key: 'inAmount' },
  { title: '退货金额', dataIndex: 'returnAmount', key: 'returnAmount' },
  { title: '付款金额', dataIndex: 'paidAmount', key: 'paidAmount' },
  { title: '余额', dataIndex: 'balance', key: 'balance' },
]

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const loadData = () => {
  if (!supplierId.value) {
    message.warning('请先选择供应商')
    return
  }
  loading.value = true
  reportSupplierStatement({
    supplierId: supplierId.value,
    startDate: range.value?.[0]?.format('YYYY-MM-DD'),
    endDate: range.value?.[1]?.format('YYYY-MM-DD'),
  }).then(res => {
    const data = res.data.data || {}
    const rows = data.records || []
    rows.forEach((row, index) => {
      row.rowKey = `${row.bizType}-${row.bizId}-${index}`
    })
    statement.value = { ...data, records: rows }
  }).catch(err => {
    console.log('供应商对账加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

onMounted(() => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.name }))
  }).catch(err => console.log('供应商下拉加载失败', err))
})
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.stat-row {
  margin-bottom: 12px;
}
</style>

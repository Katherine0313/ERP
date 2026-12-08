<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="query.depotId" allow-clear placeholder="全部仓库" style="width: 160px"
                    :options="depotOptions" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="query.keyword" placeholder="SKU / 条码 / 商品名" allow-clear
                   style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.onlyStock" allow-clear placeholder="全部库存" style="width: 120px"
                    :options="[{value:true,label:'仅看有库存'},{value:false,label:'仅看零库存'}]" />
        </a-form-item>
        <a-form-item>
          <a-checkbox v-model:checked="onlyWarning">仅看预警</a-checkbox>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch"><SearchOutlined />搜索</a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
      <div class="toolbar">
        <a-space wrap>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1500 }" row-key="skuId" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'qty'">
          <span :class="{ 'warning-text': isWarning(record) }">{{ formatQuantity(record.qty) }}</span>
        </template>
        <template v-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
        <template v-if="column.key === 'avgCost'">{{ formatAmount(record.avgCost) }}</template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="openPolicy(record)">上下限</a-button>
          <a-button type="link" size="small" @click="openAdjust(record)">调整</a-button>
        </template>
      </template>
    </a-table>

    <a-modal v-model:visible="policyVisible" title="设置库存上下限" @ok="submitPolicy" :confirm-loading="submitting">
      <a-form layout="vertical">
        <a-form-item label="商品">{{ policyForm.productName }}</a-form-item>
        <a-form-item label="下限数量">
          <a-input-number v-model:value="policyForm.lowQty" :min="0" :precision="4" style="width: 100%" />
        </a-form-item>
        <a-form-item label="上限数量">
          <a-input-number v-model:value="policyForm.highQty" :min="0" :precision="4" style="width: 100%" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:visible="adjustVisible" title="库存调整" @ok="submitAdjust" :confirm-loading="submitting">
      <a-form layout="vertical">
        <a-form-item label="商品">{{ adjustForm.productName }}</a-form-item>
        <a-form-item label="调整后数量">
          <a-input-number v-model:value="adjustForm.targetQty" :min="0" :precision="4" style="width: 100%" />
        </a-form-item>
        <a-form-item label="调整原因">
          <a-input v-model:value="adjustForm.reason" :maxlength="255" placeholder="选填" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import {
  adjustWarehouseStock,
  pageWarehouseStock,
  setWarehouseStockPolicy,
} from '@/api/warehouse/stock.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const data = ref([])
const loading = ref(false)
const onlyWarning = ref(false)
const depotOptions = ref([])
const pagination = ref({ current: 1, pageSize: 20, total: 0, showSizeChanger: true,
  showTotal: total => `共 ${total} 条` })

const query = reactive({ depotId: undefined, keyword: '', onlyStock: undefined })

const columns = [
  { title: '序号', key: 'index', width: 60, align: 'center' },
  { title: '仓库', dataIndex: 'depotName', key: 'depotName', width: 130 },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode', width: 150 },
  { title: '商品', dataIndex: 'productName', key: 'productName', width: 200 },
  { title: '单位', dataIndex: 'unitName', key: 'unitName', width: 80 },
  { title: '库存数量', dataIndex: 'qty', key: 'qty', width: 120 },
  { title: '库存金额', dataIndex: 'amount', key: 'amount', width: 130 },
  { title: '移动均价', dataIndex: 'avgCost', key: 'avgCost', width: 120 },
  { title: '下限', dataIndex: 'lowQty', key: 'lowQty', width: 100 },
  { title: '上限', dataIndex: 'highQty', key: 'highQty', width: 100 },
  { title: '操作', key: 'action', width: 150, align: 'center' },
]

const isWarning = (row) =>
    (row.lowQty != null && Number(row.qty) < Number(row.lowQty))
    || (row.highQty != null && Number(row.qty) > Number(row.highQty))

const loadData = () => {
  loading.value = true
  pageWarehouseStock({
    depotId: query.depotId,
    keyword: query.keyword,
    onlyStock: query.onlyStock,
    onlyWarning: onlyWarning.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('库存结存加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}
const handleReset = () => {
  query.depotId = undefined
  query.keyword = ''
  query.onlyStock = undefined
  onlyWarning.value = false
  handleSearch()
}
const handleTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

const submitting = ref(false)
const policyVisible = ref(false)
const policyForm = reactive({ depotId: null, skuId: null, productName: '', lowQty: null, highQty: null })
const openPolicy = (row) => {
  Object.assign(policyForm, {
    depotId: row.depotId, skuId: row.skuId, productName: row.productName,
    lowQty: row.lowQty == null ? null : Number(row.lowQty),
    highQty: row.highQty == null ? null : Number(row.highQty),
  })
  policyVisible.value = true
}
const submitPolicy = () => {
  submitting.value = true
  setWarehouseStockPolicy({
    depotId: policyForm.depotId, skuId: policyForm.skuId,
    lowQty: policyForm.lowQty, highQty: policyForm.highQty,
  }).then(() => {
    message.success('上下限已保存')
    policyVisible.value = false
    loadData()
  }).catch(err => {
    console.log('上下限保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}

const adjustVisible = ref(false)
const adjustForm = reactive({ depotId: null, skuId: null, productName: '', targetQty: null, reason: '' })
const openAdjust = (row) => {
  Object.assign(adjustForm, {
    depotId: row.depotId, skuId: row.skuId, productName: row.productName,
    targetQty: Number(row.qty || 0), reason: '',
  })
  adjustVisible.value = true
}
const submitAdjust = () => {
  if (adjustForm.targetQty == null || Number(adjustForm.targetQty) < 0) {
    message.warning('请输入有效的调整后数量')
    return
  }
  submitting.value = true
  adjustWarehouseStock({
    depotId: adjustForm.depotId, skuId: adjustForm.skuId,
    targetQty: adjustForm.targetQty, reason: adjustForm.reason,
  }).then(() => {
    message.success('库存已调整')
    adjustVisible.value = false
    loadData()
  }).catch(err => {
    console.log('库存调整失败', err)
  }).finally(() => {
    submitting.value = false
  })
}

onMounted(() => {
  listDepotOptions({ enabled: true }).then(res => {
    depotOptions.value = (res.data.data || []).map(item => ({
      value: item.id, label: item.depotName,
    }))
  })
  loadData()
})
</script>

<style scoped>
.head { margin: 10px 0; }
.toolbar { margin-top: 10px; }
.warning-text { color: #cf1322; font-weight: 600; }
</style>

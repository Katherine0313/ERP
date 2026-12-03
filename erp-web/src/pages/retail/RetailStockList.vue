<template>
  <div class="page-wrap">
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="SKU / 条码 / 商品关键字" allow-clear style="width: 260px" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">
            <SearchOutlined />
            搜索
          </a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
      <div class="toolbar">
        <a-tooltip :title="openingTip">
          <a-button type="primary" :disabled="openingDone" @click="onOpening">期初录入</a-button>
        </a-tooltip>
        <span class="tip-text">{{ openingTip }}</span>
      </div>
    </div>

    <!-- 库存列表 -->
    <a-table class="title" :dataSource="stocks" :columns="columns" :loading="loading"
             :pagination="pagination" row-key="skuId" size="middle" bordered @change="onTableChange">
      <template #bodyCell="{column, record}">
        <template v-if="column.dataIndex === 'qty'">{{ fmtQty(record.qty) }}</template>
        <template v-if="column.dataIndex === 'amount' || column.dataIndex === 'avgCost'">
          {{ fmtAmt(record[column.dataIndex]) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onAdjustRow(record)">调整</a-button>
          <a-button type="link" size="small" @click="onFlow(record)">流水</a-button>
        </template>
      </template>
    </a-table>

    <!-- 调整弹窗 -->
    <a-modal v-model:open="adjustVisible" :title="adjustMode === 'OPENING' ? '期初录入' : '调整库存'"
             width="720px" :mask-closable="false">
      <a-form layout="inline" style="margin-bottom: 12px">
        <span style="font-weight: 600">当前仓库：默认仓库 (depotId=0)</span>
      </a-form>

      <!-- 期初：全 SKU 批量录入 -->
      <div v-if="adjustMode === 'OPENING'">
        <a-alert type="info" show-icon style="margin-bottom: 8px">
          期初录入会为所有 SKU 创建库存行；已存在的 SKU 不会重复创建。
        </a-alert>
        <a-table :data-source="allSkus" :pagination="false" row-key="skuId" size="small" bordered>
          <a-table-column title="SKU" data-index="skuCode" width="130" />
          <a-table-column title="商品" data-index="productName" width="150" />
          <a-table-column title="期初数量" width="140">
            <template #bodyCell="{record}">
              <a-input-number v-model:value="record._openingQty" :min="0" :precision="4" :step="1" style="width: 100%" />
            </template>
          </a-table-column>
          <a-table-column title="期初金额" width="160">
            <template #bodyCell="{record}">
              <a-input-number v-model:value="record._openingAmount" :min="0" :precision="2" :step="1"
                              style="width: 100%" placeholder="按均价自动算" />
            </template>
          </a-table-column>
        </a-table>
        <div style="text-align: right; margin-top: 8px">
          <a-button type="primary" @click="submitOpening">保存期初</a-button>
        </div>
      </div>

      <!-- 调整：单 SKU 调整 -->
      <div v-else-if="adjustingItem">
        <a-descriptions :column="2" bordered size="small" style="margin-bottom: 12px">
          <a-descriptions-item label="SKU">{{ adjustingItem.skuCode }}</a-descriptions-item>
          <a-descriptions-item label="商品">{{ adjustingItem.productName }}</a-descriptions-item>
          <a-descriptions-item label="当前库存">{{ fmtQty(adjustingItem.qty) }}</a-descriptions-item>
          <a-descriptions-item label="当前均价">{{ fmtAmt(adjustingItem.avgCost) }}</a-descriptions-item>
        </a-descriptions>
        <a-radio-group v-model:value="entryMode" style="margin-bottom: 12px">
          <a-radio-button value="ABSOLUTE">按调整后录入</a-radio-button>
          <a-radio-button value="DELTA">按增减量录入</a-radio-button>
        </a-radio-group>
        <a-form layout="inline">
          <a-form-item :label="entryMode === 'DELTA' ? '增减数量' : '调整后数量'">
            <a-input-number v-model:value="adjustingItem._newQty" :min="entryMode === 'DELTA' ? undefined : 0"
                            :precision="4" :step="1" />
          </a-form-item>
          <a-form-item :label="entryMode === 'DELTA' ? '增减金额' : '调整后金额'" style="margin-left: 16px">
            <a-input-number v-model:value="adjustingItem._newAmount" :min="entryMode === 'DELTA' ? undefined : 0"
                            :precision="2" :step="1" placeholder="按均价自动算" />
          </a-form-item>
          <a-form-item style="margin-left: 16px">
            <a-button @click="fillAmountByAvgCost">按均价算</a-button>
          </a-form-item>
        </a-form>
        <div style="text-align: right; margin-top: 12px">
          <a-button @click="adjustVisible = false">取消</a-button>
          <a-button type="primary" @click="submitAdjust">保存调整</a-button>
        </div>
      </div>
    </a-modal>

    <RetailStockFlowDrawer v-model:visible="flowVisible" :sku-id="flowSku?.skuId" :sku-code="flowSku?.skuCode || ''" />
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { adjustRetailStock, listRetailStock } from '@/api/retail/stock.js'
import RetailStockFlowDrawer from './modules/RetailStockFlowDrawer.vue'

const loading = ref(false)
const keyword = ref('')
const stocks = ref([])
const allSkus = ref([])   // 全部 SKU（供期初批量录入）
const openingDone = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)

const pagination = computed(() => ({
  current: pageNum.value,
  pageSize: pageSize.value,
  total: total.value,
  showSizeChanger: true,
  showQuickJumper: true,
  pageSizeOptions: ['10', '20', '50', '100'],
  showTotal: (t) => `共 ${t} 条`,
}))

const onTableChange = (pag) => {
  pageNum.value = pag.current
  pageSize.value = pag.pageSize
  load()
}

// 加载库存列表（分页）
const load = () => {
  loading.value = true
  listRetailStock({
    depotId: 0,
    skuKeyword: keyword.value || undefined,
    pageNum: pageNum.value,
    pageSize: pageSize.value,
  })
      .then(res => {
        const data = res.data.data || {}
        stocks.value = data.rows || []
        total.value = Number(data.total || 0)
        openingDone.value = !!data.openingDone
      })
      .catch(err => {
        console.log('库存列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}
// 加载全部 SKU（期初录入用，逐页拉取避免遗漏）
const loadAllSkus = async () => {
  const size = 100
  const all = []
  let page = 1
  let count = 0
  try {
    do {
      const res = await listRetailStock({ depotId: 0, skuKeyword: '', pageNum: page, pageSize: size })
      const data = res.data.data || {}
      count = Number(data.total || 0)
      const rows = data.rows || []
      all.push(...rows)
      if (!rows.length) break
      page++
    } while (all.length < count)
    allSkus.value = all
  } catch (err) {
    console.log('SKU 列表加载失败', err)
  }
}

const columns = [
  {
    title: 'SKU编码',
    dataIndex: 'skuCode',
    width: 140
  },
  {
    title: '条码',
    dataIndex: 'barCode',
    width: 140
  },
  {
    title: '商品',
    dataIndex: 'productName',
    width: 200
  },
  {
    title: '库存数量',
    dataIndex: 'qty',
    width: 120,
    align: 'right'
  },
  {
    title: '库存金额',
    dataIndex: 'amount',
    width: 120,
    align: 'right'
  },
  {
    title: '移动均价',
    dataIndex: 'avgCost',
    width: 120,
    align: 'right'
  },
  {
    title: '操作',
    key: 'action',
    width: 150,
    align: 'center'
  },
]

const openingTip = computed(() => openingDone.value
    ? '本门店已完成期初，请使用调整'
    : '库存表为空时才能期初，调整每行可单独点右侧按钮')
// 格式化函数
const fmtAmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtQty = (v) => (v == null ? '0' : Number(v).toFixed(4))

// 搜索重置
const handleSearch = () => {
  pageNum.value = 1
  load()
}
const handleReset = () => {
  keyword.value = ''
  pageNum.value = 1
  load()
}

// ====================== 调整弹窗 =====================
const adjustVisible = ref(false)
const adjustingItem = ref(null)   // 单 SKU 调整：调整哪个
const adjustMode = ref('ADJUST')  // OPENING / ADJUST
const entryMode = ref('ABSOLUTE') // ABSOLUTE / DELTA

const onAdjustRow = (record) => {
  adjustingItem.value = record
  adjustingItem.value._newQty = null
  adjustingItem.value._newAmount = null
  adjustMode.value = 'ADJUST'
  entryMode.value = 'ABSOLUTE'
  adjustVisible.value = true
}
const onOpening = () => {
  if (openingDone.value) {
    message.warning('本门店已完成期初，请使用调整')
    return
  }
  adjustMode.value = 'OPENING'
  adjustingItem.value = null
  loadAllSkus().then(() => {
    adjustVisible.value = true
  })
}
// 统一提交调整 / 期初
const doAdjust = (payload, mode) => {
  return adjustRetailStock({ depotId: 0, bizType: adjustMode.value, adjustMode: mode, items: payload })
      .then(() => {
        message.success(adjustMode.value === 'OPENING' ? '期初录入成功' : '调整成功')
        adjustVisible.value = false
        load()
      })
      .catch(err => {
        message.error('保存失败')
        console.log('库存调整失败', err)
      })
}
const submitOpening = () => {
  const payload = allSkus.value
      .filter(s => s._openingQty != null && Number(s._openingQty) > 0)
      .map(s => ({
        skuId: s.skuId,
        targetQty: Number(s._openingQty),
        targetAmount: s._openingAmount != null ? Number(s._openingAmount) : null,
      }))
  if (!payload.length) {
    message.warning('请至少录入一个 SKU 的期初数量')
    return
  }
  doAdjust(payload, 'ABSOLUTE')
}
const submitAdjust = () => {
  if (adjustingItem.value._newQty == null) {
    message.warning('请录入调整数量')
    return
  }
  const payload = [{
    skuId: adjustingItem.value.skuId,
    targetQty: Number(adjustingItem.value._newQty),
    targetAmount: adjustingItem.value._newAmount != null
        ? Number(adjustingItem.value._newAmount) : null,
  }]
  doAdjust(payload, entryMode.value)
}
const fillAmountByAvgCost = () => {
  adjustingItem.value._newAmount = (Number(adjustingItem.value._newQty) || 0) * Number(adjustingItem.value.avgCost || 0)
}

// 库存流水抽屉
const flowVisible = ref(false)
const flowSku = ref(null)
const onFlow = (record) => {
  flowSku.value = record
  flowVisible.value = true
}

onMounted(() => {
  load()
})
</script>
<style scoped>
.page-wrap {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.head {
  margin: 10px 0;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
}

.toolbar {
  margin-top: 10px;
}

.tip-text {
  margin-left: 12px;
  color: #888;
  font-size: 12px;
}

/*表头*/
.title {
  border-radius: 15px;
  /* 不能再用 overflow:hidden：表格需要横向滚动，裁剪会挡住滚动区 */
  overflow: visible;
}

.title :deep(.ant-table-container) {
  border-radius: 15px;
  overflow: hidden;
}

/*行元素*/
.title :deep(.ant-table-tbody > tr > td) {
  font-size: 14px;
  text-align: center;
}
</style>

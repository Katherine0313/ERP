<script setup>
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { adjustRetailStock, listRetailStock } from '@/api/retail/stock.js'
import RetailStockFlowDrawer from './modules/RetailStockFlowDrawer.vue'

const loading = ref(false)
const keyword = ref('')
const stocks = ref([])
const allSkus = ref([])   // 全部 SKU（供期初批量录入）
const openingDone = ref(false)

async function load() {
    loading.value = true
    try {
        const res = await listRetailStock({ depotId: 0, skuKeyword: keyword.value || undefined })
        const data = res.data.data || {}
        stocks.value = data.rows || []
        openingDone.value = !!data.openingDone
    } finally { loading.value = false }
}

async function loadAllSkus() {
    try {
        const res = await listRetailStock({ depotId: 0, skuKeyword: '' })
        allSkus.value = (res.data.data || {}).rows || []
    } catch (_) {}
}

const columns = [
    { title: 'SKU编码', dataIndex: 'skuCode', width: 140 },
    { title: '条码', dataIndex: 'barCode', width: 140 },
    { title: '商品', dataIndex: 'productName', width: 200 },
    { title: '库存数量', dataIndex: 'qty', width: 120, align: 'right' },
    { title: '库存金额', dataIndex: 'amount', width: 120, align: 'right' },
    { title: '移动均价', dataIndex: 'avgCost', width: 120, align: 'right' },
    { title: '操作', key: 'action', width: 150, align: 'center' },
]

const openingTip = computed(() => openingDone.value
    ? '本门店已完成期初，请使用调整'
    : '库存表为空时才能期初，调整每行可单独点右侧按钮')

function fmtAmt(v) { return v == null ? '0.00' : Number(v).toFixed(2) }
function fmtQty(v) { return v == null ? '0' : Number(v).toFixed(4) }

const adjustVisible = ref(false)
const adjustingItem = ref(null)   // 单 SKU 调整：调整哪个
const adjustMode = ref('ADJUST')  // OPENING / ADJUST
const entryMode = ref('ABSOLUTE') // ABSOLUTE / DELTA

function onAdjustRow(r) {
    adjustingItem.value = r
    adjustingItem.value._newQty = null
    adjustingItem.value._newAmount = null
    adjustMode.value = 'ADJUST'
    entryMode.value = 'ABSOLUTE'
    adjustVisible.value = true
}
async function onOpening() {
    if (openingDone.value) { message.warning('本门店已完成期初，请使用调整'); return }
    adjustMode.value = 'OPENING'
    adjustingItem.value = null
    await loadAllSkus()
    adjustVisible.value = true
}

async function doAdjust(payload, mode) {
    await adjustRetailStock({ depotId: 0, bizType: adjustMode.value, adjustMode: mode, items: payload })
    message.success(adjustMode.value === 'OPENING' ? '期初录入成功' : '调整成功')
    adjustVisible.value = false
    await load()
}

async function submitOpening() {
    const payload = allSkus.value
        .filter(s => s._openingQty != null && Number(s._openingQty) > 0)
        .map(s => ({
            skuId: s.skuId,
            targetQty: Number(s._openingQty),
            targetAmount: s._openingAmount != null ? Number(s._openingAmount) : null,
        }))
    if (!payload.length) { message.warning('请至少录入一个 SKU 的期初数量'); return }
    await doAdjust(payload, 'ABSOLUTE')
}

async function submitAdjust() {
    if (adjustingItem.value._newQty == null) { message.warning('请录入调整数量'); return }
    const payload = [{
        skuId: adjustingItem.value.skuId,
        targetQty: Number(adjustingItem.value._newQty),
        targetAmount: adjustingItem.value._newAmount != null
            ? Number(adjustingItem.value._newAmount) : null,
    }]
    await doAdjust(payload, entryMode.value)
}

// 库存流水抽屉
const flowVisible = ref(false)
const flowSku = ref(null)
function onFlow(r) {
    flowSku.value = r
    flowVisible.value = true
}

onMounted(() => { load() })
</script>

<template>
  <div class="page-wrap">
    <a-card :bordered="false" class="filter-card">
      <a-form :model="{ keyword }" layout="inline" class="filter-form">
        <a-form-item label="SKU/条码/商品">
          <a-input v-model:value="keyword" allow-clear placeholder="关键字" style="width: 260px"/>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="load">查询</a-button>
          <a-button style="margin-left:8px" @click="() => { keyword = ''; load() }">重置</a-button>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card :bordered="false">
      <div class="toolbar">
        <a-tooltip :title="openingTip">
          <a-button type="primary" :disabled="openingDone" @click="onOpening">期初录入</a-button>
        </a-tooltip>
        <span style="margin-left:12px;color:#888;font-size:12px">{{ openingTip }}</span>
      </div>
      <a-table :columns="columns" :data-source="stocks" :loading="loading"
               :pagination="false" row-key="skuId" bordered size="middle">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'qty'">{{ fmtQty(record.qty) }}</template>
          <template v-else-if="column.dataIndex === 'amount' || column.dataIndex === 'avgCost'">{{ fmtAmt(record[column.dataIndex]) }}</template>
          <template v-else-if="column.key === 'action'">
            <a-button type="link" size="small" @click="onAdjustRow(record)">调整</a-button>
            <a-button type="link" size="small" @click="onFlow(record)">流水</a-button>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 调整弹窗 -->
    <a-modal v-model:open="adjustVisible"
             :title="adjustMode === 'OPENING' ? '期初录入' : '调整库存'"
             width="720px" :mask-closable="false">
      <a-form layout="inline" style="margin-bottom:12px">
        <span style="font-weight:600">当前仓库：默认仓库 (depotId=0)</span>
      </a-form>

      <!-- 期初：全 SKU 批量录入 -->
      <div v-if="adjustMode === 'OPENING'">
        <a-alert type="info" show-icon style="margin-bottom:8px">期初录入会为所有 SKU 创建库存行；已存在的 SKU 不会重复创建。</a-alert>
        <a-table :data-source="allSkus" :pagination="false" row-key="skuId" size="small" bordered>
          <a-table-column title="SKU" data-index="skuCode" width="130"/>
          <a-table-column title="商品" data-index="productName" width="150"/>
          <a-table-column title="期初数量" width="140">
            <template #bodyCell="{ record }">
              <a-input-number v-model:value="record._openingQty" :min="0" :precision="4" :step="1" style="width:100%"/>
            </template>
          </a-table-column>
          <a-table-column title="期初金额" width="160">
            <template #bodyCell="{ record }">
              <a-input-number v-model:value="record._openingAmount" :min="0" :precision="2" :step="1" style="width:100%" placeholder="按均价自动算"/>
            </template>
          </a-table-column>
        </a-table>
        <div style="text-align:right;margin-top:8px">
          <a-button type="primary" @click="submitOpening">保存期初</a-button>
        </div>
      </div>

      <!-- 调整：单 SKU 调整 -->
      <div v-else-if="adjustingItem">
        <a-descriptions :column="2" bordered size="small" style="margin-bottom:12px">
          <a-descriptions-item label="SKU">{{ adjustingItem.skuCode }}</a-descriptions-item>
          <a-descriptions-item label="商品">{{ adjustingItem.productName }}</a-descriptions-item>
          <a-descriptions-item label="当前库存">{{ fmtQty(adjustingItem.qty) }}</a-descriptions-item>
          <a-descriptions-item label="当前均价">{{ fmtAmt(adjustingItem.avgCost) }}</a-descriptions-item>
        </a-descriptions>
        <a-radio-group v-model:value="entryMode" style="margin-bottom:12px">
          <a-radio-button value="ABSOLUTE">按调整后录入</a-radio-button>
          <a-radio-button value="DELTA">按增减量录入</a-radio-button>
        </a-radio-group>
        <a-form layout="inline">
          <a-form-item :label="entryMode === 'DELTA' ? '增减数量' : '调整后数量'">
            <a-input-number v-model:value="adjustingItem._newQty"
                            :min="entryMode === 'DELTA' ? undefined : 0"
                            :precision="4" :step="1"/>
          </a-form-item>
          <a-form-item :label="entryMode === 'DELTA' ? '增减金额' : '调整后金额'" style="margin-left:16px">
            <a-input-number v-model:value="adjustingItem._newAmount"
                            :min="entryMode === 'DELTA' ? undefined : 0"
                            :precision="2" :step="1" placeholder="按均价自动算"/>
          </a-form-item>
          <a-form-item style="margin-left:16px">
            <a-button @click="() => { adjustingItem._newAmount = (Number(adjustingItem._newQty) || 0) * Number(adjustingItem.avgCost || 0) }">按均价算</a-button>
          </a-form-item>
        </a-form>
        <div style="text-align:right;margin-top:12px">
          <a-button @click="adjustVisible = false">取消</a-button>
          <a-button type="primary" @click="submitAdjust">保存调整</a-button>
        </div>
      </div>
    </a-modal>

    <RetailStockFlowDrawer v-model:visible="flowVisible"
                           :sku-id="flowSku?.skuId"
                           :sku-code="flowSku?.skuCode || ''"/>
  </div>
</template>

<style scoped>
.page-wrap { padding:16px; display:flex; flex-direction:column; gap:12px; }
.filter-form { display:flex; flex-wrap:wrap; }
.toolbar { margin-bottom:12px; }
</style>

<template>
  <a-modal :visible="visible" title="零售小票打印预览" :width="paperSize === '80mm' ? 420 : 900"
           :footer="null" @cancel="close">
    <div class="print-toolbar">
      <span class="paper-switch">
        版式：
        <a-radio-group v-model:value="paperSize" size="small">
          <a-radio-button value="80mm">80mm 热敏</a-radio-button>
          <a-radio-button value="A4">A4</a-radio-button>
        </a-radio-group>
      </span>
      <a-button type="primary" @click="doPrint">打印</a-button>
      <a-button @click="close">关闭</a-button>
    </div>

    <a-spin :spinning="loading">
      <!-- ====== 80mm 热敏小票 ====== -->
      <div v-if="detail && paperSize === '80mm'" id="receipt-80" class="receipt-80">
        <div class="r80-company">{{ COMPANY_NAME }}</div>
        <div class="r80-title">零售小票</div>
        <div class="r80-divider">--------------------------------</div>
        <div class="r80-row"><span>单号：</span><span>{{ detail.orderNo }}</span></div>
        <div class="r80-row"><span>时间：</span><span>{{ fDate(detail.bizDate, true) }}</span></div>
        <div class="r80-row"><span>收银员：</span><span>{{ detail.salerName || '-' }}</span></div>
        <div class="r80-row"><span>收款：</span><span>{{ RETAIL_PAY_METHOD[detail.payMethod] || detail.payMethod }}</span></div>
        <div v-if="detail.transactionNo" class="r80-row"><span>流水：</span><span>{{ detail.transactionNo }}</span></div>
        <div class="r80-divider">--------------------------------</div>
        <div class="r80-table">
          <div class="r80-head">
            <span class="r80-col-name">商品</span>
            <span class="r80-col-qty">数量</span>
            <span class="r80-col-amt">金额</span>
          </div>
          <template v-for="it in items" :key="it.id">
            <div class="r80-row-item-name">{{ it.productName }} <span class="r80-spec" v-if="it.specText">{{ it.specText }}</span></div>
            <div class="r80-row-line">
              <span class="r80-col-name"></span>
              <span class="r80-col-qty">{{ fQty(it.qty) }}{{ it.unitName }}</span>
              <span class="r80-col-amt">{{ fAmt(it.amount) }}</span>
            </div>
          </template>
        </div>
        <div class="r80-divider">--------------------------------</div>
        <div class="r80-summary">
          <div class="r80-row"><span>件数：</span><span>{{ fQty(detail.totalQty) }}</span></div>
          <div class="r80-row"><span>商品合计：</span><span>{{ fAmt(detail.totalAmount) }}</span></div>
          <div class="r80-row"><span>优惠：</span><span>-{{ fAmt(detail.discountAmount) }}</span></div>
          <div class="r80-row r80-strong"><span>应收：</span><span>{{ fAmt(detail.receivableAmount) }}</span></div>
          <div class="r80-row"><span>实收：</span><span>{{ fAmt(detail.paidAmount) }}</span></div>
          <div v-if="detail.changeAmount && Number(detail.changeAmount) > 0" class="r80-row"><span>找零：</span><span>{{ fAmt(detail.changeAmount) }}</span></div>
        </div>
        <div v-if="detail.remark" class="r80-divider">--------------------------------</div>
        <div v-if="detail.remark" class="r80-row"><span>备注：</span><span>{{ detail.remark }}</span></div>
        <div class="r80-divider">--------------------------------</div>
        <div class="r80-foot">感谢惠顾</div>
      </div>

      <!-- ====== A4 正式单据 ====== -->
      <div v-if="detail && paperSize === 'A4'" id="receipt-a4" class="sheet-a4">
        <div class="s-company">{{ COMPANY_NAME }}</div>
        <div class="s-title">零售销售单</div>
        <div class="s-meta">
          <span>单号：{{ detail.orderNo }}</span>
          <span>业务日期：{{ fDate(detail.bizDate) }}</span>
          <span>状态：{{ detail.status === '1' ? '已审核' : detail.status === '2' ? '已作废' : '草稿' }}</span>
        </div>
        <div class="s-meta">
          <span>收银员：{{ detail.salerName || '-' }}</span>
          <span>收款方式：{{ RETAIL_PAY_METHOD[detail.payMethod] || detail.payMethod }}</span>
          <span v-if="detail.transactionNo">流水号：{{ detail.transactionNo }}</span>
        </div>
        <table class="s-table">
          <thead>
            <tr>
              <th style="width:5%">序号</th>
              <th style="width:20%">商品名称</th>
              <th style="width:17%">规格</th>
              <th style="width:6%">单位</th>
              <th style="width:8%">数量</th>
              <th style="width:8%">单价</th>
              <th style="width:10%">金额</th>
              <th style="width:7%">优惠</th>
              <th style="width:7%">成本价</th>
              <th style="width:8%">成本额</th>
              <th style="width:4%">备注</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(it, idx) in items" :key="it.id">
              <td class="c">{{ idx + 1 }}</td>
              <td>{{ it.productName }}</td>
              <td>{{ it.specText || '-' }}</td>
              <td class="c">{{ it.unitName }}</td>
              <td class="r">{{ fQty(it.qty) }}</td>
              <td class="r">{{ fAmt(it.price) }}</td>
              <td class="r">{{ fAmt(it.amount) }}</td>
              <td class="r">{{ fAmt(it.discountAmount) }}</td>
              <td class="r">{{ fAmt(it.costPrice) }}</td>
              <td class="r">{{ fAmt(it.costAmount) }}</td>
              <td>{{ it.remark || '' }}</td>
            </tr>
            <tr v-if="!items.length"><td colspan="11" class="c">无明细</td></tr>
          </tbody>
          <tfoot>
            <tr>
              <td colspan="4" class="r b">合计</td>
              <td class="r b">{{ fQty(detail.totalQty) }}</td>
              <td></td>
              <td class="r b">{{ fAmt(detail.totalAmount) }}</td>
              <td class="r b">{{ fAmt(detail.discountAmount) }}</td>
              <td></td>
              <td class="r b">{{ fAmt(detail.costAmount) }}</td>
              <td></td>
            </tr>
          </tfoot>
        </table>
        <div class="s-summary">
          <span>应收：<strong>{{ fAmt(detail.receivableAmount) }}</strong></span>
          <span>实收：<strong>{{ fAmt(detail.paidAmount) }}</strong></span>
          <span v-if="detail.changeAmount && Number(detail.changeAmount) > 0">找零：{{ fAmt(detail.changeAmount) }}</span>
        </div>
        <div v-if="detail.remark" class="s-remark">备注：{{ detail.remark }}</div>
      </div>
    </a-spin>
  </a-modal>
</template>

<script setup>
import { ref, watch } from 'vue'
import dayjs from 'dayjs'
import { getRetailOrder } from '@/api/retail/order.js'
import { RETAIL_PAY_METHOD } from '@/utils/dict.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    orderId: { type: [Number, String], default: null },
})
const emit = defineEmits(['update:visible'])

const COMPANY_NAME = import.meta.env.VITE_COMPANY_NAME || '公司名称'

const loading = ref(false)
const detail = ref(null)
const items = ref([])
const paperSize = ref('80mm')

const loadDetail = (id) => {
    loading.value = true
    getRetailOrder(id)
        .then(res => {
            detail.value = res.data.data
            items.value = res.data.data.items || []
        })
        .catch(err => {
            console.log('零售单详情加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

watch(() => props.visible, (v) => {
    if (!v) return
    if (props.orderId) loadDetail(props.orderId)
})

const close = () => emit('update:visible', false)
const doPrint = () => window.print()

const fAmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fQty = (v) => (v == null ? '0' : String(Math.round(Number(v))))
const fDate = (v, withTime = false) => {
    if (!v) return '-'
    return withTime ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : dayjs(v).format('YYYY-MM-DD')
}
</script>

<style scoped>
.print-toolbar { display:flex; justify-content:flex-end; gap:8px; margin-bottom:12px; align-items:center; }
.paper-switch { margin-right:auto; }

/* 80mm 小票 */
.receipt-80 { width: 76mm; padding: 4mm; margin: 0 auto; font-size: 12px; font-family: 'SimSun', serif; color:#000; }
.r80-company { text-align:center; font-size:14px; font-weight:600; letter-spacing:1px; }
.r80-title { text-align:center; font-size:18px; font-weight:700; letter-spacing:4px; margin:4px 0; }
.r80-divider { text-align:center; color:#333; margin:4px 0; font-size:11px; letter-spacing:-1px; }
.r80-row { display:flex; justify-content:space-between; padding:1px 0; }
.r80-strong { font-weight:700; }
.r80-table { margin-top:4px; }
.r80-head { display:flex; padding:2px 0; border-bottom:1px dashed #000; font-weight:600; }
.r80-col-name { flex: 1; }
.r80-col-qty { width: 70px; text-align:right; }
.r80-col-amt { width: 70px; text-align:right; }
.r80-row-item-name { padding-top: 2px; font-size: 12px; line-height:1.3; word-break:break-all; }
.r80-spec { color: #555; font-size: 11px; }
.r80-row-line { display:flex; }
.r80-summary { margin-top:4px; }
.r80-foot { text-align:center; margin-top:6px; font-weight:600; }

/* A4 */
.sheet-a4 { width: 210mm; min-height:297mm; padding:12mm; margin:0 auto; box-sizing:border-box; background:#fff; color:#000; font-size:12px; }
.s-company { text-align:center; font-size:15px; font-weight:600; letter-spacing:2px; }
.s-title { text-align:center; font-size:20px; font-weight:700; letter-spacing:6px; margin:6px 0 10px; }
.s-meta { display:flex; justify-content:space-between; gap:12px; margin-bottom:4px; }
.s-table { width:100%; border-collapse:collapse; margin-top:6px; table-layout:fixed; }
.s-table th, .s-table td { border:1px solid #000; padding:3px 4px; font-size:11px; line-height:1.35; word-break:break-word; overflow-wrap:anywhere; }
.s-table th { font-weight:600; text-align:center; }
.c { text-align:center; }
.r { text-align:right; }
.b { font-weight:600; }
.s-summary { display:flex; justify-content:flex-end; gap:18px; margin-top:8px; }
.s-remark { margin-top:6px; }
</style>

<!-- 打印专用样式（全局，不能 scoped） -->
<style>
@page { margin: 0; }
@media print {
  body * { visibility: hidden; }
  #receipt-80, #receipt-80 * { visibility: visible; }
  #receipt-a4, #receipt-a4 * { visibility: visible; }
  #receipt-80 {
    position: fixed; left: 0; top: 0; width: 76mm; padding: 4mm; margin: 0;
    box-shadow: none;
  }
  #receipt-a4 {
    position: fixed; left: 0; top: 0; width: 210mm; min-height: 297mm;
    margin: 0; box-shadow: none;
  }
  .ant-modal-mask, .ant-modal-wrap { background: transparent !important; }
  .ant-modal, .ant-modal-content, .ant-modal-body {
    max-width: none !important; overflow: visible !important;
    padding: 0 !important; margin: 0 !important;
  }
  @page :first { margin: 0; }
}
</style>

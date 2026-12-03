<template>
  <a-modal
      :visible="visible"
      title="销售退货单打印预览"
      width="900px"
      :footer="null"
      @cancel="close"
  >
    <div class="print-toolbar">
      <a-button type="primary" @click="doPrint">打印</a-button>
      <a-button @click="close">关闭</a-button>
    </div>
    <a-spin :spinning="loading">
      <div v-if="detail" id="return-print-area" class="print-sheet">
        <div class="sheet-company">{{ COMPANY_NAME }}</div>
        <div class="sheet-title">销售退货单</div>
        <div class="sheet-meta">
          <span>退货单号：{{ detail.returnNo }}</span>
          <span>源订单号：{{ detail.sourceOrderNo }}</span>
          <span>业务日期：{{ detail.bizDate ? String(detail.bizDate).slice(0, 10) : '-' }}</span>
        </div>
        <div class="sheet-meta">
          <span>客户：{{ detail.customerName || '-' }}</span>
          <span>销售员：{{ detail.salerName || '-' }}</span>
          <span>状态：{{ statusText(detail.status) }}</span>
        </div>
        <table class="sheet-table">
          <thead>
            <tr>
              <th style="width: 3%">序号</th>
              <th style="width: 17%">商品名称</th>
              <th style="width: 17%">规格</th>
              <th style="width: 5%">单位</th>
              <th style="width: 6%">数量</th>
              <th style="width: 8%">单价</th>
              <th style="width: 8%">金额</th>
              <th style="width: 5%">税率</th>
              <th style="width: 8%">税额</th>
              <th style="width: 9%">价税合计</th>
              <th style="width: 7%">优惠分摊</th>
              <th style="width: 7%">备注</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, index) in detail.items || []" :key="item.id">
              <td class="center">{{ index + 1 }}</td>
              <td>{{ item.productName || '-' }}</td>
              <td>{{ item.specText || '-' }}</td>
              <td class="center">{{ item.unitName || '-' }}</td>
              <td class="right">{{ formatQuantity(item.qty) }}</td>
              <td class="right">{{ formatAmount(item.price) }}</td>
              <td class="right">{{ formatAmount(item.amount) }}</td>
              <td class="right">{{ formatTaxRate(item.taxRate) }}</td>
              <td class="right">{{ formatAmount(item.taxAmount) }}</td>
              <td class="right">{{ formatAmount(item.taxTotalAmount) }}</td>
              <td class="right">{{ formatAmount(item.discountAmount) }}</td>
              <td>{{ item.remark || '' }}</td>
            </tr>
            <tr v-if="!(detail.items || []).length">
              <td colspan="12" class="center">无退货明细</td>
            </tr>
          </tbody>
          <tfoot>
            <tr>
              <td colspan="4" class="right">合计</td>
              <td class="right">{{ formatQuantity(detail.totalQty) }}</td>
              <td></td>
              <td class="right">{{ formatAmount(detail.totalAmount) }}</td>
              <td></td>
              <td class="right">{{ formatAmount(detail.taxAmount) }}</td>
              <td class="right">{{ formatAmount(detail.totalTaxAmount) }}</td>
              <td class="right">{{ formatAmount(detail.discountAmount) }}</td>
              <td></td>
            </tr>
          </tfoot>
        </table>
        <div class="sheet-summary">
          <span>价税合计：{{ formatAmount(detail.totalTaxAmount) }}</span>
          <span>优惠：{{ formatAmount(detail.discountAmount) }}</span>
          <span>退还费用：{{ formatAmount(detail.feeAmount) }}</span>
          <span class="strong">应退合计：{{ formatAmount(detail.finalAmount) }}</span>
        </div>
        <div class="sheet-uppercase">
          应退金额大写：{{ toChineseAmount(detail.finalAmount) }}
        </div>
        <div v-if="detail.remark" class="sheet-remark">备注：{{ detail.remark }}</div>
      </div>
    </a-spin>
  </a-modal>
</template>

<script setup>
import { ref, watch } from 'vue'
import { getSaleReturn } from '@/api/sale/return.js'
import { formatAmount, formatQuantity, formatTaxRate } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    returnId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible'])

const COMPANY_NAME = import.meta.env.VITE_COMPANY_NAME || '公司名称'

const loading = ref(false)
const detail = ref(null)

const DIGITS = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九']
const UNITS = ['', '十', '百', '千']
const SECTIONS = ['', '万', '亿', '万亿']

const fourToChinese = (value) => {
    const str = String(value).padStart(4, '0')
    let result = ''
    let zero = false
    for (let i = 0; i < 4; i += 1) {
        const digit = Number(str[i])
        if (digit === 0) {
            if (result) {
                zero = true
            }
        } else {
            if (zero) {
                result += '零'
                zero = false
            }
            result += DIGITS[digit] + UNITS[3 - i]
        }
    }
    return result
}

const intToChinese = (value) => {
    if (value === 0) {
        return '零'
    }
    const sections = []
    let rest = value
    while (rest > 0) {
        sections.push(rest % 10000)
        rest = Math.floor(rest / 10000)
    }
    let result = ''
    for (let i = sections.length - 1; i >= 0; i -= 1) {
        const section = sections[i]
        if (section === 0) {
            if (result && !result.endsWith('零')) {
                result += '零'
            }
            continue
        }
        if (result && section < 1000 && !result.endsWith('零')) {
            result += '零'
        }
        result += fourToChinese(section) + SECTIONS[i]
    }
    return result.replace(/零+$/, '') || '零'
}

const toChineseAmount = (value) => {
    let num = Number(value || 0)
    if (!Number.isFinite(num)) {
        return ''
    }
    const negative = num < 0
    num = Math.abs(num)
    let integer = Math.floor(num)
    let decimal = Math.round((num - integer) * 100)
    if (decimal >= 100) {
        integer += 1
        decimal = 0
    }
    let result = `${intToChinese(integer)}元`
    if (decimal === 0) {
        result += '整'
    } else {
        const jiao = Math.floor(decimal / 10)
        const fen = decimal % 10
        if (jiao > 0) {
            result += `${DIGITS[jiao]}角`
        } else if (fen > 0) {
            result += '零'
        }
        if (fen > 0) {
            result += `${DIGITS[fen]}分`
        }
    }
    return `${negative ? '负' : ''}${result}`
}

const statusText = (status) => {
    if (status === '1') {
        return '已审核'
    }
    if (status === '2') {
        return '已作废'
    }
    return '草稿'
}

const loadDetail = (id) => {
    loading.value = true
    getSaleReturn(id)
        .then(res => {
            detail.value = res.data.data
        })
        .catch(err => {
            console.log('销售退货单详情加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

watch(() => props.visible, visible => {
    if (!visible) {
        return
    }
    detail.value = null
    if (props.returnId) {
        loadDetail(props.returnId)
    }
})

const close = () => {
    emit('update:visible', false)
}

const doPrint = () => {
    window.print()
}
</script>

<style scoped>
.print-toolbar {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-bottom: 12px;
}

.print-sheet {
  width: 210mm;
  min-height: 297mm;
  padding: 12mm;
  margin: 0 auto;
  box-sizing: border-box;
  background: #fff;
  color: #000;
  font-size: 12px;
}

.sheet-company {
  text-align: center;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
}

.sheet-title {
  text-align: center;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 6px;
  margin: 6px 0 10px;
}

.sheet-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 4px;
}

.sheet-table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 6px;
  table-layout: fixed;
}

.sheet-table th,
.sheet-table td {
  border: 1px solid #000;
  padding: 3px 4px;
  font-size: 11px;
  line-height: 1.35;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.sheet-table th {
  font-weight: 600;
  text-align: center;
}

.center {
  text-align: center;
}

.right {
  text-align: right;
}

.sheet-summary {
  display: flex;
  justify-content: flex-end;
  gap: 18px;
  margin-top: 8px;
}

.sheet-summary .strong {
  font-weight: 700;
}

.sheet-uppercase {
  margin-top: 6px;
  font-weight: 600;
}

.sheet-remark {
  margin-top: 6px;
}
</style>

<style>
@page {
  size: A4 portrait;
  margin: 0;
}

@media print {
  body * {
    visibility: hidden;
  }

  #return-print-area,
  #return-print-area * {
    visibility: visible;
  }

  #return-print-area {
    position: fixed;
    left: 0;
    top: 0;
    width: 210mm;
    min-height: 297mm;
    margin: 0;
    box-shadow: none;
  }

  .ant-modal-mask,
  .ant-modal-wrap {
    background: transparent !important;
  }

  .ant-modal,
  .ant-modal-content,
  .ant-modal-body {
    max-width: none !important;
    overflow: visible !important;
    padding: 0 !important;
    margin: 0 !important;
  }
}
</style>

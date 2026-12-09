<template>
  <a-modal
      :visible="visible"
      :title="`审核${FINANCE_BILL_TYPE[billType] || '资金单'}`"
      :width="needSettlement ? 1100 : 620"
      :confirm-loading="submitting"
      :ok-button-props="{ disabled: loading }"
      ok-text="确认审核"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <template v-if="bill.id">
        <a-descriptions bordered size="small" :column="2" class="audit-head">
          <a-descriptions-item label="单号">{{ bill.billNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="业务日期">{{ formatDateTime(bill.bizDate) }}</a-descriptions-item>
          <a-descriptions-item v-if="needSettlement" label="客户">
            {{ bill.customerName || bill.customerId || '-' }}
          </a-descriptions-item>
          <a-descriptions-item label="单据金额">{{ formatAmount(bill.totalAmount) }}</a-descriptions-item>
          <a-descriptions-item label="备注" :span="2">{{ bill.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <SettlementTable
            v-if="needSettlement"
            ref="settlementTableRef"
            :bill-type="billType"
            :customer-id="bill.customerId"
            :total-amount="bill.totalAmount"
        />
        <a-alert
            v-else
            type="warning"
            show-icon
            message="审核后将生成不可变账户流水，已审核单据只能通过冲销更正。请确认账户分录和金额无误。"
        />
      </template>
      <a-empty v-else-if="!loading" description="暂无资金单数据" />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { auditFinanceBill, getFinanceBill } from '@/api/finance/bill.js'
import { FINANCE_BILL_TYPE } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'
import SettlementTable from './SettlementTable.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billId: { type: [Number, String], default: null },
  billType: { type: String, required: true },
})

const emit = defineEmits(['update:visible', 'audited'])
const settlementTableRef = ref()
const loading = ref(false)
const submitting = ref(false)
const detail = ref(null)

const bill = computed(() => detail.value?.bill || detail.value || {})
const needSettlement = computed(() => props.billType === 'RECEIPT' || props.billType === 'REFUND')
const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

watch(() => props.visible, visible => {
  if (!visible) return
  detail.value = null
  if (!props.billId) return
  loading.value = true
  getFinanceBill(props.billId)
      .then(res => {
        detail.value = res.data.data || {}
      })
      .catch(err => {
        console.log('待审核资金单加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = async () => {
  if (!bill.value.id) return
  let settlements = []
  if (needSettlement.value) {
    if (!settlementTableRef.value?.validate()) return
    settlements = settlementTableRef.value.getSettlements()
  }
  submitting.value = true
  try {
    await auditFinanceBill(props.billId, { settlements })
    message.success('审核成功')
    emit('audited')
    close()
  } catch (err) {
    console.log('资金单审核失败', err)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.audit-head {
  margin-bottom: 16px;
}
</style>

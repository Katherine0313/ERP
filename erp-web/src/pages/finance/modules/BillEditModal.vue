<template>
  <a-modal
      :visible="visible"
      :title="title"
      width="1080px"
      :confirm-loading="submitting"
      :ok-button-props="{ disabled: loading }"
      ok-text="保存草稿"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-row :gutter="16">
          <a-col v-if="isCustomerBill" :span="8">
            <a-form-item label="客户" name="customerId">
              <a-select
                  v-model:value="form.customerId"
                  show-search
                  option-filter-prop="label"
                  placeholder="请选择客户"
                  :options="customerSelectOptions"
              />
            </a-form-item>
          </a-col>
          <a-col v-if="isOtherBill" :span="8">
            <a-form-item label="收支类别" name="inoutItemId">
              <a-select
                  v-model:value="form.inoutItemId"
                  show-search
                  option-filter-prop="label"
                  placeholder="请选择收支类别"
                  :options="inoutItemSelectOptions"
              />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="业务日期" name="bizDate">
              <a-date-picker
                  v-model:value="form.bizDate"
                  show-time
                  format="YYYY-MM-DD HH:mm:ss"
                  style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="isCustomerBill || isOtherBill ? 8 : 16">
            <a-form-item label="备注" name="remark">
              <a-input v-model:value="form.remark" :maxlength="500" placeholder="单据备注" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>

      <AccountEntryTable
          ref="entryTableRef"
          v-model="entries"
          :bill-type="billType"
          :account-options="accountOptions"
      />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { addFinanceBill, getFinanceBill, updateFinanceBill } from '@/api/finance/bill.js'
import { listFinanceAccount } from '@/api/finance/account.js'
import { listFinanceInoutItem } from '@/api/finance/inout-item.js'
import { listCustomer } from '@/api/basic/customer.js'
import { FINANCE_BILL_TYPE } from '@/utils/dict.js'
import AccountEntryTable from './AccountEntryTable.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billId: { type: [Number, String], default: null },
  billType: { type: String, required: true },
  initialCustomerId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])
const formRef = ref()
const entryTableRef = ref()
const loading = ref(false)
const submitting = ref(false)
const accountOptions = ref([])
const customerOptions = ref([])
const inoutItemOptions = ref([])
const entries = ref([])
let clientRequestId = ''

const form = reactive({
  bizDate: null,
  customerId: undefined,
  inoutItemId: undefined,
  remark: '',
})

const isCustomerBill = computed(() => props.billType === 'RECEIPT' || props.billType === 'REFUND')
const isOtherBill = computed(() => props.billType === 'OTHER_IN' || props.billType === 'OTHER_OUT')
const title = computed(() => `${props.billId ? '修改' : '新增'}${FINANCE_BILL_TYPE[props.billType] || '资金单'}`)
const formRules = computed(() => ({
  bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
  customerId: isCustomerBill.value
      ? [{ required: true, message: '请选择客户', trigger: 'change' }]
      : [],
  inoutItemId: isOtherBill.value
      ? [{ required: true, message: '请选择收支类别', trigger: 'change' }]
      : [],
}))
const customerSelectOptions = computed(() => customerOptions.value.map(item => ({
  value: item.id,
  label: item.customerNo ? `${item.name}（${item.customerNo}）` : item.name,
})))
const inoutItemSelectOptions = computed(() => inoutItemOptions.value
    .filter(item => !item.direction || item.direction === (props.billType === 'OTHER_IN' ? 'IN' : 'OUT'))
    .map(item => ({ value: item.id, label: item.itemName || item.name })))

const newRequestId = () => {
  if (globalThis.crypto?.randomUUID) return `finance-${globalThis.crypto.randomUUID()}`
  return `finance-${Date.now()}-${Math.random().toString(36).slice(2)}`
}
const defaultDirection = index => {
  if (props.billType === 'TRANSFER') return index === 0 ? 'OUT' : 'IN'
  return props.billType === 'RECEIPT' || props.billType === 'OTHER_IN' ? 'IN' : 'OUT'
}
const createEntry = (index = 0) => ({
  _key: `entry_${Date.now()}_${index}_${Math.random().toString(36).slice(2, 7)}`,
  accountId: undefined,
  direction: defaultDirection(index),
  amount: null,
  remark: '',
})
const resetForm = () => {
  Object.assign(form, {
    bizDate: dayjs(),
    customerId: props.initialCustomerId || undefined,
    inoutItemId: undefined,
    remark: '',
  })
  entries.value = props.billType === 'TRANSFER' ? [createEntry(0), createEntry(1)] : [createEntry()]
  clientRequestId = newRequestId()
  nextTick(() => formRef.value?.clearValidate())
}

const loadOptions = () => {
  const requests = [listFinanceAccount({ status: '1' })]
  if (isCustomerBill.value) requests.push(listCustomer())
  if (isOtherBill.value) {
    requests.push(listFinanceInoutItem({
      status: '1',
      direction: props.billType === 'OTHER_IN' ? 'IN' : 'OUT',
    }))
  }
  return Promise.all(requests).then(results => {
    accountOptions.value = results[0].data.data || []
    let resultIndex = 1
    if (isCustomerBill.value) {
      customerOptions.value = results[resultIndex++].data.data || []
    }
    if (isOtherBill.value) {
      inoutItemOptions.value = results[resultIndex].data.data || []
    }
  })
}

const loadDetail = () => {
  if (!props.billId) return Promise.resolve()
  return getFinanceBill(props.billId).then(res => {
    const data = res.data.data || {}
    const bill = data.bill || data
    Object.assign(form, {
      bizDate: bill.bizDate ? dayjs(bill.bizDate) : null,
      customerId: bill.customerId || undefined,
      inoutItemId: bill.inoutItemId || undefined,
      remark: bill.remark || '',
    })
    clientRequestId = bill.clientRequestId || clientRequestId
    const sourceEntries = [...(data.entries || [])]
    if (props.billType === 'TRANSFER') {
      sourceEntries.sort((a, b) => (a.direction === 'OUT' ? -1 : 1) - (b.direction === 'OUT' ? -1 : 1))
    }
    entries.value = sourceEntries.map((item, index) => ({
      _key: `entry_${item.id || index}`,
      accountId: item.accountId,
      direction: defaultDirection(index),
      amount: item.amount === null || item.amount === undefined ? null : Number(item.amount),
      remark: item.remark || '',
    }))
    nextTick(() => formRef.value?.clearValidate())
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  loading.value = true
  loadOptions()
      .then(loadDetail)
      .catch(err => {
        console.log('资金单编辑数据加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch (err) {
    return
  }
  if (!entryTableRef.value?.validate()) return
  const payload = {
    billType: props.billType,
    bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
    customerId: isCustomerBill.value ? form.customerId : null,
    inoutItemId: isOtherBill.value ? form.inoutItemId : null,
    remark: form.remark || '',
    clientRequestId,
    entries: entryTableRef.value.getEntries(),
  }
  submitting.value = true
  try {
    if (props.billId) {
      await updateFinanceBill(props.billId, payload)
    } else {
      await addFinanceBill(payload)
    }
    message.success(props.billId ? '修改成功' : '新增成功')
    if (!props.billId) clientRequestId = newRequestId()
    emit('saved')
    close()
  } catch (err) {
    console.log('资金单保存失败', err)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <a-modal
      :visible="visible"
      :title="customerId ? '修改客户' : '新增客户'"
      width="980px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-tabs v-model:activeKey="activeTab">
        <!-- ============ 基本信息 ============ -->
        <a-tab-pane key="basic" tab="基本信息">
          <a-row :gutter="16">
            <a-col :span="8">
              <a-form-item label="客户类型" name="customerType">
                <a-radio-group v-model:value="form.customerType" @change="onCustomerTypeChange">
                  <a-radio value="1">企业客户</a-radio>
                  <a-radio value="2">个人客户</a-radio>
                </a-radio-group>
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="客户名称" name="name">
                <a-input v-model:value="form.name" placeholder="企业填简称，个人填姓名" :maxlength="100" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="客户编号">
                <a-input
                    :value="customerId ? form.customerNo : '保存后自动生成'"
                    disabled
                />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="客户分类" name="customerCategory">
                <a-select
                    v-model:value="form.customerCategory"
                    :options="CUSTOMER_CATEGORY.map(item => ({ value: item.value, label: item.label }))"
                />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="客户等级" name="customerLevel">
                <a-select
                    v-model:value="form.customerLevel"
                    :options="CUSTOMER_LEVEL.map(item => ({ value: item.value, label: item.label }))"
                />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="联系人" name="contacts">
                <a-input v-model:value="form.contacts" :maxlength="50" />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="手机号码" name="mobile">
                <a-input v-model:value="form.mobile" :maxlength="30" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="联系电话" name="phone">
                <a-input v-model:value="form.phone" :maxlength="30" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="电子邮箱" name="email">
                <a-input v-model:value="form.email" :maxlength="100" />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="传真" name="fax">
                <a-input v-model:value="form.fax" :maxlength="30" />
              </a-form-item>
            </a-col>
            <a-col :span="16">
              <a-form-item label="地址" name="address">
                <a-textarea v-model:value="form.address" :rows="2" :maxlength="255" />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="邮政编码" name="postCode">
                <a-input v-model:value="form.postCode" :maxlength="10" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="开户行" name="bankName">
                <a-input v-model:value="form.bankName" :maxlength="100" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="银行账号" name="accountNumber">
                <a-input v-model:value="form.accountNumber" :maxlength="50" />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="排序" name="sort">
                <a-input-number v-model:value="form.sort" :min="0" :precision="0"
                                placeholder="留空自动排到最后" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="期初应收" name="beginNeedGet">
                <a-input-number
                    v-model:value="form.beginNeedGet"
                    :min="0"
                    :precision="2"
                    style="width: 100%"
                />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="税率" name="taxRate">
                <a-input-number
                    v-model:value="form.taxRate"
                    :min="0"
                    :max="100"
                    :precision="TAX_RATE_PRECISION"
                    addon-after="%"
                    style="width: 100%"
                />
              </a-form-item>
            </a-col>

            <a-col :span="8">
              <a-form-item label="状态" name="enabled">
                <a-switch v-model:checked="form.enabled" checked-children="启用" un-checked-children="停用" />
              </a-form-item>
            </a-col>

            <a-col :span="24">
              <a-form-item label="备注" name="remark">
                <a-textarea v-model:value="form.remark" :rows="3" :maxlength="500" show-count />
              </a-form-item>
            </a-col>
          </a-row>
        </a-tab-pane>

        <!-- ============ 企业信息 ============ -->
        <a-tab-pane v-if="form.customerType === '1'" key="company" tab="企业信息">
          <a-row :gutter="16">
            <a-col :span="16">
              <a-form-item label="公司全称" name="companyName">
                <a-input
                    v-model:value="form.companyName"
                    placeholder="开票抬头，填写税号时必填"
                    :maxlength="200"
                />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="法定代表人" name="legalPerson">
                <a-input v-model:value="form.legalPerson" :maxlength="50" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="纳税人识别号" name="taxNum">
                <a-input
                    :value="form.taxNum"
                    placeholder="18位统一社会信用代码"
                    :maxlength="18"
                    @input="onTaxNumInput"
                />
              </a-form-item>
            </a-col>
          </a-row>
        </a-tab-pane>
      </a-tabs>
    </a-form>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { message, Modal } from 'ant-design-vue'
import { addCustomer, getCustomer, updateCustomer } from '@/api/basic/customer.js'
import { CUSTOMER_CATEGORY, CUSTOMER_LEVEL } from '@/utils/dict.js'
import { TAX_RATE_PRECISION } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    customerId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const TAX_NUM_PATTERN = /^[0-9A-HJ-NPQRTUWXY]{2}\d{6}[0-9A-HJ-NPQRTUWXY]{10}$/

const formRef = ref()
const activeTab = ref('basic')
const submitting = ref(false)

const emptyForm = () => {
    return {
        customerNo: '',
        customerType: '1',
        name: '',
        customerCategory: 'RETAIL',
        customerLevel: '普通',
        contacts: '',
        mobile: '',
        phone: '',
        fax: '',
        email: '',
        address: '',
        postCode: '',
        bankName: '',
        accountNumber: '',
        beginNeedGet: 0,
        taxRate: 0,
        sort: null,
        enabled: true,
        remark: '',
        companyName: '',
        legalPerson: '',
        taxNum: '',
    }
}

const form = reactive(emptyForm())

const formRules = {
    name: [
        { required: true, message: '请输入客户名称', trigger: 'blur' },
        { max: 100, message: '客户名称不能超过100个字符', trigger: 'blur' },
    ],
    companyName: [{
        validator: (rule, value, callback) => {
            if (form.customerType === '1' && form.taxNum && !value) {
                callback('已填写纳税人识别号，必须同时填写公司全称（开票抬头）')
                return
            }
            callback()
        },
        trigger: 'blur',
    }],
    taxNum: [{
        validator: (rule, value, callback) => {
            if (value && !TAX_NUM_PATTERN.test(value)) {
                callback('纳税人识别号格式不正确（应为18位统一社会信用代码）')
                return
            }
            callback()
        },
        trigger: 'blur',
    }],
    email: [{ type: 'email', message: '电子邮箱格式不正确', trigger: 'blur' }],
}

const resetForm = () => {
    Object.assign(form, emptyForm())
    activeTab.value = 'basic'
    formRef.value?.clearValidate()
}

const loadDetail = (id) => {
    getCustomer(id)
        .then(res => {
            const data = res.data.data
            Object.assign(form, {
                customerNo: data.customerNo || '',
                customerType: data.customerType || '1',
                name: data.name || '',
                customerCategory: data.customerCategory || 'RETAIL',
                customerLevel: data.customerLevel || '普通',
                contacts: data.contacts || '',
                mobile: data.mobile || '',
                phone: data.phone || '',
                fax: data.fax || '',
                email: data.email || '',
                address: data.address || '',
                postCode: data.postCode || '',
                bankName: data.bankName || '',
                accountNumber: data.accountNumber || '',
                beginNeedGet: data.beginNeedGet ?? 0,
                taxRate: data.taxRate ?? 0,
                sort: data.sort ?? null,
                enabled: data.enabled !== false,
                remark: data.remark || '',
                companyName: data.companyName || '',
                legalPerson: data.legalPerson || '',
                taxNum: data.taxNum || '',
            })
            formRef.value?.clearValidate()
        })
        .catch(err => {
            console.log('客户详情加载失败', err)
        })
}

watch(() => props.visible, visible => {
    if (!visible) {
        return
    }
    resetForm()
    if (props.customerId) {
        loadDetail(props.customerId)
    }
})

const onTaxNumInput = (event) => {
    form.taxNum = (event.target.value || '').toUpperCase()
}

const onCustomerTypeChange = () => {
    if (form.customerType !== '2') {
        return
    }
    Modal.confirm({
        title: '切换为个人客户',
        content: '切换后公司全称、法定代表人、纳税人识别号将被清空，确定继续吗？',
        okText: '继续',
        cancelText: '取消',
        okType: 'danger',
        onOk() {
            form.companyName = ''
            form.legalPerson = ''
            form.taxNum = ''
        },
        onCancel() {
            form.customerType = '1'
        },
    })
}

const close = () => {
    emit('update:visible', false)
}

// 提交：先校验表单，再按新增/修改走对应接口
const onSubmit = () => {
    formRef.value.validate()
        .then(() => {
            const isCompany = form.customerType === '1'
            const payload = {
                customerType: form.customerType,
                name: (form.name || '').trim(),
                customerCategory: form.customerCategory,
                companyName: isCompany ? form.companyName : '',
                legalPerson: isCompany ? form.legalPerson : '',
                taxNum: isCompany ? form.taxNum : '',
                customerLevel: form.customerLevel,
                contacts: form.contacts,
                mobile: form.mobile,
                phone: form.phone,
                fax: form.fax,
                email: form.email,
                bankName: form.bankName,
                accountNumber: form.accountNumber,
                address: form.address,
                postCode: form.postCode,
                beginNeedGet: form.beginNeedGet ?? 0,
                taxRate: form.taxRate ?? 0,
                sort: form.sort ?? null,
                enabled: form.enabled,
                remark: form.remark,
            }
            submitting.value = true
            return props.customerId
                ? updateCustomer(props.customerId, payload)
                : addCustomer(payload)
        })
        .then(() => {
            message.success(props.customerId ? '修改成功' : '新增成功')
            emit('saved')
            close()
        })
        .catch(err => {
            // 表单校验失败时不提示，只处理接口错误
            if (err && err.errorFields) return
            // 400 的业务提示已由 request 拦截器统一弹出，这里不再重复
            if (err && err.response && err.response.status === 400) return
            message.error('保存失败')
            console.log('客户保存失败', err)
        })
        .finally(() => {
            submitting.value = false
        })
}
</script>

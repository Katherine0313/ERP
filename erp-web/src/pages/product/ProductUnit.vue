<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="请输入单位名称" allow-clear style="width: 200px" />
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
        <a-space>
          <a-button type="primary" @click="onCreate">新增</a-button>
          <a-button @click="onBatchEnable">启用</a-button>
          <a-button @click="onBatchDisable">禁用</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <!-- 单位列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :row-selection="rowSelection" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'type'">
          <a-tag :color="record.isBasic === '1' ? 'blue' : 'default'">
            {{ record.isBasic === '1' ? '基础单位' : '副单位' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'ratio'">
          <span v-if="record.isBasic === '1'">1</span>
          <span v-else>1 {{ record.name }} = {{ formatQuantity(record.ratio) }} {{ record.groupName || '基础单位' }}</span>
        </template>
        <template v-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button type="link" size="small" @click="onToggleStatus(record)">
            {{ record.enabled ? '停用' : '启用' }}
          </a-button>
          <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>

    <!-- 新增/修改弹窗 -->
    <a-modal v-model:visible="modalVisible" :title="isEdit ? '修改单位' : '新增单位'"
             :confirm-loading="modalLoading" ok-text="确定" cancel-text="取消" @ok="onSubmit">
      <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-form-item label="单位名称" name="name">
          <a-input v-model:value="form.name" placeholder="如 个 / 箱 / 托" allow-clear />
        </a-form-item>
        <a-form-item label="单位类型">
          <a-select v-model:value="form.isBasic" :disabled="isEdit"
                    :options="[{ value: true, label: '基础单位' }, { value: false, label: '副单位' }]" />
        </a-form-item>
        <template v-if="!form.isBasic">
          <a-form-item label="所属基础单位" name="groupId">
            <a-select v-model:value="form.groupId" placeholder="请选择基础单位" show-search
                      :options="basicOptions.map(item => ({ value: item.id, label: item.name }))" />
          </a-form-item>
          <a-form-item label="换算比例" name="ratio">
            <a-input-number v-model:value="form.ratio" :min="1" :precision="0" placeholder="1 副单位 = ? 基础单位" style="width: 100%" />
          </a-form-item>
        </template>
        <a-form-item label="排序" name="sort">
          <a-input-number v-model:value="form.sort" :min="0" :precision="0"
                          placeholder="留空自动排到最后" style="width: 100%" />
        </a-form-item>
        <a-form-item label="状态">
          <a-switch v-model:checked="form.enabled" checked-children="启用" un-checked-children="停用" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import {
  addUnit,
  batchUnitStatus,
  deleteUnit,
  listBasicUnit,
  pageUnit,
  updateUnit,
  updateUnitStatus,
} from '@/api/product/unit.js'
import { formatQuantity } from '@/utils/number.js'

// 基础单位下拉（新增副单位用）
const basicOptions = ref([])
const loadBasicOptions = () => {
  listBasicUnit().then(res => {
    basicOptions.value = res.data.data
  })
}

const data = ref([])
const loading = ref(false)
// 分页状态（后端真分页：每次只请求当前页）
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})
// 查询条件
const keyword = ref('')

// 组装查询参数
const buildQuery = () => ({
  keyword: keyword.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

// 加载单位数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageUnit(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('单位列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

// 列表和基础单位下拉一起刷新
const reload = () => {
  loadData()
  loadBasicOptions()
}

// 分页/每页条数变化时重新请求当前页
const handleTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

// 搜索事件：重置回第一页再查
const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}
// 重置事件：清空查询条件并回到第一页
const handleReset = () => {
  keyword.value = ''
  handleSearch()
}

// 勾选列
const selectedRowKeys = ref([])
const rowSelection = {
  selectedRowKeys,
  onChange(keys) {
    selectedRowKeys.value = keys
  },
}

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '单位名称',
    dataIndex: 'name',
    key: 'name',
    width: 140
  },
  {
    title: '类型',
    key: 'type',
    width: 110,
    align: 'center'
  },
  {
    title: '所属基础单位',
    dataIndex: 'groupName',
    key: 'groupName',
    width: 140
  },
  {
    title: '换算比例',
    key: 'ratio',
    width: 180
  },
  {
    title: '排序',
    dataIndex: 'sort',
    key: 'sort',
    width: 90
  },
  {
    title: '状态',
    key: 'enabled',
    width: 100,
    align: 'center'
  },
  {
    title: '操作',
    key: 'action',
    width: 220,
    align: 'center'
  },
]

// ====================== 弹窗表单 =====================
const modalVisible = ref(false)
const modalLoading = ref(false)
const isEdit = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  name: '',
  isBasic: true,
  groupId: undefined,
  ratio: null,
  sort: null,
  enabled: true,
})
const formRules = {
  name: [{ required: true, message: '请输入单位名称', trigger: 'blur' }],
  groupId: [{ required: true, message: '请选择所属基础单位', trigger: 'change' }],
  ratio: [{ required: true, message: '请输入换算比例', trigger: 'blur' }],
  sort: [{ type: 'number', min: 0, message: '排序值不能小于0', trigger: 'change' }],
}

const onCreate = () => {
  isEdit.value = false
  form.id = null
  form.name = ''
  form.isBasic = true
  form.groupId = undefined
  form.ratio = null
  form.sort = null
  form.enabled = true
  modalVisible.value = true
}
const onEdit = (record) => {
  isEdit.value = true
  form.id = record.id
  form.name = record.name
  form.isBasic = record.isBasic === '1'
  form.groupId = form.isBasic ? undefined : (record.groupId || undefined)
  form.ratio = record.ratio
  form.sort = record.sort ?? null
  form.enabled = record.enabled
  modalVisible.value = true
}
// 提交：先校验表单，再按新增/修改走对应接口
const onSubmit = () => {
  formRef.value.validate()
      .then(() => {
        modalLoading.value = true
        const payload = {
          name: form.name.trim(),
          isBasic: form.isBasic,
          groupId: form.isBasic ? 0 : form.groupId,
          ratio: form.isBasic ? 1 : form.ratio,
          sort: form.sort ?? null,
          enabled: form.enabled,
        }
        return isEdit.value
            ? updateUnit(form.id, payload)
            : addUnit(payload)
      })
      .then(() => {
        message.success(isEdit.value ? '修改成功' : '新增成功')
        modalVisible.value = false
        reload()
      })
      .catch(err => {
        // 表单校验失败时不提示，只处理接口错误
        if (err && err.errorFields) return
        // 400 的业务提示已由 request 拦截器统一弹出，这里不再重复
        if (err && err.response && err.response.status === 400) return
        message.error('操作失败')
        console.log('单位提交失败', err)
      })
      .finally(() => {
        modalLoading.value = false
      })
}

const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除单位「${record.name}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteUnit(record.id)
          .then(() => {
            message.success('删除成功')
            reload()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('单位删除失败', err)
          })
    },
  })
}

const onToggleStatus = (record) => {
  const target = !record.enabled
  updateUnitStatus(record.id, target)
      .then(() => {
        message.success(target ? '已启用' : '已停用')
        reload()
      })
      .catch(err => {
        message.error('状态更新失败')
        console.log('单位状态更新失败', err)
      })
}

// ====================== 批量启停 =====================
const requireSelection = () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请先选择要操作的单位')
    return false
  }
  return true
}
const onBatchEnable = () => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  batchUnitStatus(selectedRowKeys.value, true)
      .then(() => {
        message.success(`已启用 ${count} 个单位`)
        afterBatch()
      })
      .catch(err => {
        message.error('批量启用失败')
        console.log('单位批量启用失败', err)
      })
}
const onBatchDisable = () => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  batchUnitStatus(selectedRowKeys.value, false)
      .then(() => {
        message.success(`已停用 ${count} 个单位`)
        afterBatch()
      })
      .catch(err => {
        message.error('批量停用失败')
        console.log('单位批量停用失败', err)
      })
}
const afterBatch = () => {
  selectedRowKeys.value = []
  reload()
}

onMounted(() => {
  loadBasicOptions()
  loadData()
})
</script>
<style scoped>
.head {
  margin: 10px 0;
}

.toolbar {
  margin-top: 10px;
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

/* 操作列 - 防止按钮换行叠加 */
.title :deep(.ant-table-tbody > tr > td:last-child) {
  white-space: nowrap;
}
</style>

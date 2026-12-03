<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="groupId" placeholder="全部属性组" allow-clear show-search style="width: 160px"
                    :options="groupOptions.map(item => ({ value: item.id, label: item.name }))" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="请输入属性值" allow-clear style="width: 180px" />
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
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <!-- 属性值列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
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

    <!-- 新增/修改弹窗（ant-design-vue 3.x 用 visible，不是 4.x 的 open） -->
    <a-modal v-model:visible="modalVisible" :title="isEdit ? '修改属性值' : '新增属性值'"
             :confirm-loading="modalLoading" ok-text="确定" cancel-text="取消" @ok="onSubmit">
      <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-form-item label="所属属性组" name="groupId">
          <a-select v-model:value="form.groupId" placeholder="请选择所属属性组" show-search
                    :options="groupOptions.map(item => ({ value: item.id, label: item.name }))" />
        </a-form-item>
        <a-form-item label="属性值" name="value">
          <a-input v-model:value="form.value" placeholder="如 黑色 / Pro / 256G" allow-clear />
        </a-form-item>
        <a-form-item label="排序" name="sort">
          <a-input-number v-model:value="form.sort" :min="0" :precision="0"
                          placeholder="留空自动排到同组最后" style="width: 100%" />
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
  addAttributeValue,
  deleteAttributeValue,
  pageAttributeValue,
  updateAttributeValue,
  updateAttributeValueStatus,
} from '@/api/product/attributeValue.js'
import { listAttributeGroup } from '@/api/product/attributeGroup.js'

// 属性组下拉选项
const groupOptions = ref([])
const loadGroupOptions = () => {
  listAttributeGroup().then(res => {
    groupOptions.value = res.data.data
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
const groupId = ref(undefined)

// 组装查询参数
const buildQuery = () => ({
  keyword: keyword.value,
  groupId: groupId.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

// 加载属性值数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageAttributeValue(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('属性值列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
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
  groupId.value = undefined
  handleSearch()
}

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '属性组',
    dataIndex: 'groupName',
    key: 'groupName',
    width: 140
  },
  {
    title: '属性值',
    dataIndex: 'value',
    key: 'value'
  },
  {
    title: '排序',
    dataIndex: 'sort',
    key: 'sort',
    width: 100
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
    width: 240,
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
  groupId: undefined,
  value: '',
  sort: null,
  enabled: true,
})
const formRules = {
  groupId: [{ required: true, message: '请选择所属属性组', trigger: 'change' }],
  value: [{ required: true, message: '请输入属性值', trigger: 'blur' }],
  sort: [{ type: 'number', min: 0, message: '排序值不能小于0', trigger: 'change' }],
}

// 打开新增弹窗
const onCreate = () => {
  isEdit.value = false
  form.id = null
  form.groupId = groupId.value
  form.value = ''
  form.sort = null
  form.enabled = true
  modalVisible.value = true
}
// 打开修改弹窗
const onEdit = (record) => {
  isEdit.value = true
  form.id = record.id
  form.groupId = record.groupId
  form.value = record.value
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
          groupId: form.groupId,
          value: form.value.trim(),
          sort: form.sort ?? null,
          enabled: form.enabled,
        }
        return isEdit.value
            ? updateAttributeValue(form.id, payload)
            : addAttributeValue(payload)
      })
      .then(() => {
        message.success(isEdit.value ? '修改成功' : '新增成功')
        modalVisible.value = false
        loadData()
      })
      .catch(err => {
        // 表单校验失败时不提示，只处理接口错误
        if (err && err.errorFields) return
        // 400 的业务提示已由 request 拦截器统一弹出，这里不再重复
        if (err && err.response && err.response.status === 400) return
        message.error('操作失败')
        console.log('属性值提交失败', err)
      })
      .finally(() => {
        modalLoading.value = false
      })
}

// 删除
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除属性值「${record.value}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteAttributeValue(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('属性值删除失败', err)
          })
    },
  })
}

// 启用/停用
const onToggleStatus = (record) => {
  const target = !record.enabled
  updateAttributeValueStatus(record.id, target)
      .then(() => {
        message.success(target ? '已启用' : '已停用')
        loadData()
      })
      .catch(err => {
        message.error('状态更新失败')
        console.log('属性值状态更新失败', err)
      })
}

// 初始加载
onMounted(() => {
  loadGroupOptions()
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

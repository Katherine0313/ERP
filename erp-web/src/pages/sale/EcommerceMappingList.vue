<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
    createMapping,
    deleteMapping,
    listMappingOptions,
    pageMapping,
    updateMapping,
} from '@/api/sale/ecommerce.js'
import { useListPage } from '@/composables/useListPage.js'

const ENTITY_TYPES = [
    { value: 'CUSTOMER', label: '客户' },
    { value: 'PRODUCT', label: '商品' },
    { value: 'SKU', label: 'SKU' },
]

const ENTITY_TYPE_MAP = Object.fromEntries(ENTITY_TYPES.map(item => [item.value, item.label]))

function fetchPage(params) {
    return pageMapping(params)
}

const queryWithDefaults = { entityType: undefined, sourceKey: '' }
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(fetchPage, queryWithDefaults)

const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '映射类型', dataIndex: 'entityType', key: 'entityType', width: 100, align: 'center' },
    { title: '电商侧标识', dataIndex: 'sourceKey', key: 'sourceKey', width: 220 },
    { title: 'ERP实体', dataIndex: 'erpName', key: 'erpName' },
    { title: 'ERP ID', dataIndex: 'erpId', key: 'erpId', width: 90, align: 'center' },
    { title: '启用', dataIndex: 'enabled', key: 'enabled', width: 80, align: 'center' },
    { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 165 },
    { title: '操作', key: 'action', width: 140, align: 'center' },
]

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

// ---------------- 新增 / 编辑 ----------------
const modalVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({
    entityType: 'CUSTOMER',
    sourceKey: '',
    erpId: undefined,
    enabled: true,
})

const entityOptions = ref([])
const optionLoading = ref(false)

const title = computed(() => (editingId.value ? '编辑映射' : '新增映射'))

async function loadOptions(keyword) {
    if (!form.entityType) {
        entityOptions.value = []
        return
    }
    optionLoading.value = true
    try {
        const res = await listMappingOptions({ entityType: form.entityType, keyword })
        entityOptions.value = res.data.data || []
    } finally {
        optionLoading.value = false
    }
}

function onEntityTypeChange() {
    form.erpId = undefined
    loadOptions()
}

function onOpenCreate() {
    editingId.value = null
    form.entityType = 'CUSTOMER'
    form.sourceKey = ''
    form.erpId = undefined
    form.enabled = true
    modalVisible.value = true
    loadOptions()
}

function onEdit(record) {
    editingId.value = record.id
    form.entityType = record.entityType
    form.sourceKey = record.sourceKey
    form.erpId = record.erpId
    form.enabled = record.enabled
    modalVisible.value = true
    loadOptions()
}

async function onSave() {
    if (!form.entityType || !form.sourceKey?.trim() || !form.erpId) {
        message.warning('请完整填写映射类型、电商标识和 ERP 实体')
        return
    }
    saving.value = true
    try {
        const payload = {
            entityType: form.entityType,
            sourceKey: form.sourceKey.trim(),
            erpId: form.erpId,
            enabled: form.enabled,
        }
        if (editingId.value) {
            await updateMapping(editingId.value, payload)
            message.success('映射已更新')
        } else {
            await createMapping(payload)
            message.success('映射已新增')
        }
        modalVisible.value = false
        await load()
    } finally {
        saving.value = false
    }
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定删除映射「${record.sourceKey}」吗？删除后相关电商订单将进入待映射状态。`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteMapping(record.id)
            message.success('删除成功')
            await load()
        },
    })
}

onMounted(() => {
    load()
})
</script>

<template>
  <a-card :bordered="false">
    <a-form :model="query" layout="inline" @finish="handleSearch">
      <a-form-item label="映射类型">
        <a-select
            v-model:value="query.entityType"
            allow-clear
            placeholder="全部类型"
            style="width: 140px"
            :options="ENTITY_TYPES"
        />
      </a-form-item>
      <a-form-item label="电商侧标识">
        <a-input v-model:value="query.sourceKey" placeholder="客户ID / 商品ID / SKU编码" allow-clear style="width: 220px" />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </a-space>
      </a-form-item>
    </a-form>

    <div class="toolbar">
      <a-space wrap>
        <a-button type="primary" @click="onOpenCreate">新增映射</a-button>
        <a-button @click="load">刷新</a-button>
      </a-space>
    </div>

    <a-table
        :columns="columns"
        :data-source="records"
        :loading="loading"
        :pagination="false"
        row-key="id"
        size="middle"
        bordered
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pageNum - 1) * pageSize + index + 1 }}
        </template>
        <template v-else-if="column.key === 'entityType'">
          <a-tag>{{ ENTITY_TYPE_MAP[record.entityType] || record.entityType }}</a-tag>
        </template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '启用' : '停用' }}</a-tag>
        </template>
        <template v-else-if="column.key === 'updateTime'">
          {{ formatDateTime(record.updateTime) }}
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="onEdit(record)">编辑</a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <div class="pager">
      <a-pagination
          :current="pageNum"
          :page-size="pageSize"
          :total="total"
          :page-size-options="['10', '20', '50', '100']"
          show-size-changer
          show-quick-jumper
          :show-total="(t) => `共 ${t} 条`"
          @change="handlePageChange"
      />
    </div>

    <a-modal v-model:visible="modalVisible" :title="title" :confirm-loading="saving" @ok="onSave">
      <a-form :model="form" layout="vertical">
        <a-form-item label="映射类型" required>
          <a-select v-model:value="form.entityType" :options="ENTITY_TYPES" @change="onEntityTypeChange" />
        </a-form-item>
        <a-form-item label="电商侧标识" required>
          <a-input v-model:value="form.sourceKey" placeholder="客户ID / 商品ID / SKU编码" allow-clear />
        </a-form-item>
        <a-form-item label="ERP实体" required>
          <a-select
              v-model:value="form.erpId"
              show-search
              allow-clear
              :filter-option="false"
              :loading="optionLoading"
              :options="entityOptions.map(item => ({ value: item.id, label: item.label }))"
              placeholder="输入关键字搜索"
              @search="loadOptions"
          />
        </a-form-item>
        <a-form-item label="启用">
          <a-switch v-model:checked="form.enabled" />
        </a-form-item>
      </a-form>
    </a-modal>
  </a-card>
</template>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  text-align: right;
}
</style>

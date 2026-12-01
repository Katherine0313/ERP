<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import { deleteSaler, pageSaler, updateSalerStatus } from '@/api/basic/saler.js'
import { useListPage } from '@/composables/useListPage.js'
import SalerModal from './modules/SalerModal.vue'

// ---------------- 列表 ----------------
const queryWithDefaults = {
    keyword: '',
    enabled: undefined,
}
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(pageSaler, queryWithDefaults)

const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '姓名', dataIndex: 'name', key: 'name', width: 160 },
    { title: '手机号', dataIndex: 'mobile', key: 'mobile', width: 140 },
    { title: '电子邮箱', dataIndex: 'email', key: 'email', width: 200 },
    { title: '排序', dataIndex: 'sort', key: 'sort', width: 80, align: 'center' },
    { title: '状态', dataIndex: 'enabled', key: 'enabled', width: 90, align: 'center' },
    { title: '备注', dataIndex: 'remark', key: 'remark' },
    { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
    { title: '操作', key: 'action', width: 190, align: 'center' },
]

// ---------------- 新增 / 修改弹窗 ----------------
const modalVisible = ref(false)
const editingId = ref(null)

function onCreate() {
    editingId.value = null
    modalVisible.value = true
}

function onEdit(record) {
    editingId.value = record.id
    modalVisible.value = true
}

function onSaved() {
    modalVisible.value = false
    load()
}

// ---------------- 单条操作 ----------------
async function onToggleStatus(record) {
    const target = !record.enabled
    await updateSalerStatus(record.id, target)
    message.success(target ? '已启用' : '已停用')
    await load()
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定要删除销售员「${record.name}」吗？（软删除，可在数据库恢复）`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteSaler(record.id)
            message.success('删除成功')
            await load()
        },
    })
}

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

onMounted(() => {
    load()
})
</script>

<template>
  <a-card :bordered="false">
    <!-- 查询区 -->
    <a-form :model="query" layout="inline" @finish="handleSearch">
      <a-form-item label="关键字">
        <a-input
            v-model:value="query.keyword"
            placeholder="姓名 / 手机号 / 邮箱"
            allow-clear
            style="width: 240px"
        />
      </a-form-item>
      <a-form-item label="状态">
        <a-select
            v-model:value="query.enabled"
            placeholder="全部状态"
            allow-clear
            style="width: 120px"
            :options="[{ value: true, label: '启用' }, { value: false, label: '停用' }]"
        />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </a-space>
      </a-form-item>
    </a-form>

    <!-- 工具栏 -->
    <div class="toolbar">
      <a-space wrap>
        <a-button type="primary" @click="onCreate">新增销售员</a-button>
        <a-button @click="load">刷新</a-button>
      </a-space>
    </div>

    <!-- 表格 -->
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

        <template v-else-if="column.key === 'name'">
          <span class="saler-name">{{ record.name }}</span>
        </template>

        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
            <a-button type="link" size="small" @click="onToggleStatus(record)">
              {{ record.enabled ? '停用' : '启用' }}
            </a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <!-- 分页 -->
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

    <SalerModal
        v-model:visible="modalVisible"
        :saler-id="editingId"
        @saved="onSaved"
    />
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

.saler-name {
  font-weight: 500;
}
</style>

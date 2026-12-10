<template>
  <a-row :gutter="16">
    <a-col :xs="24" :md="10" :xl="9">
      <a-card size="small" title="字典类型" :bodyStyle="{ padding: '12px' }">
        <template #extra>
          <a-button v-perm="'system:dict:add'" type="primary" @click="onCreateType">新增类型</a-button>
        </template>
        <div class="type-toolbar">
          <a-input-search v-model:value="typeKeyword" placeholder="字典名称 / 编码" allow-clear
                          @search="handleTypeSearch" />
        </div>
        <a-table :dataSource="types" :columns="typeColumns" :loading="typeLoading"
                 :pagination="typePagination" row-key="id" size="middle" bordered
                 :scroll="{ x: 400 }" :customRow="typeRowProps" :rowClassName="rowClassName"
                 @change="handleTypeTableChange">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'dictName'">
              <div class="dict-name">{{ record.dictName }}</div>
              <div class="dict-sub">{{ record.dictType }}</div>
            </template>
            <template v-if="column.key === 'status'">
              <a-tag :color="record.status === 1 ? 'success' : 'default'">
                {{ record.status === 1 ? '正常' : '停用' }}
              </a-tag>
            </template>
            <template v-if="column.key === 'action'">
              <a-button v-perm="'system:dict:edit'" type="link" size="small" @click="onEditType(record)">修改</a-button>
              <a-button v-perm="'system:dict:del'" type="link" size="small" danger @click="onDeleteType(record)">删除</a-button>
            </template>
          </template>
        </a-table>
      </a-card>
    </a-col>

    <a-col :xs="24" :md="14" :xl="15">
      <a-card size="small" :bodyStyle="{ padding: '12px' }">
        <template #title>
          字典项
          <span v-if="selectedType" class="panel-sub">{{ selectedType.dictName }}（{{ selectedType.dictType }}）</span>
        </template>
        <template #extra>
          <a-space>
            <a-button v-perm="'system:dict:add'" type="primary" :disabled="!selectedType"
                      @click="onCreateData">新增字典项</a-button>
            <a-button :disabled="!selectedType" @click="loadDataList">刷新</a-button>
          </a-space>
        </template>

        <a-empty v-if="!selectedType" description="请在左侧选择一个字典类型" class="dict-empty" />
        <a-table v-else :dataSource="dataList" :columns="dataColumns" :loading="dataLoading"
                 :pagination="false" row-key="id" size="middle" bordered :scroll="{ x: 720 }">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'dictLabel'">
              <div class="dict-name">{{ record.dictLabel }}</div>
              <div v-if="record.remark" class="dict-sub">{{ record.remark }}</div>
            </template>
            <template v-if="column.key === 'dictValue'">
              <a-tag v-if="record.listClass" :color="record.listClass">{{ record.dictValue }}</a-tag>
              <span v-else>{{ record.dictValue }}</span>
            </template>
            <template v-if="column.key === 'isDefault'">
              <a-tag v-if="record.isDefault === 1" color="blue">默认</a-tag>
              <span v-else>-</span>
            </template>
            <template v-if="column.key === 'status'">
              <a-tag :color="record.status === 1 ? 'success' : 'default'">
                {{ record.status === 1 ? '正常' : '停用' }}
              </a-tag>
            </template>
            <template v-if="column.key === 'action'">
              <a-button v-perm="'system:dict:edit'" type="link" size="small" @click="onEditData(record)">修改</a-button>
              <a-button v-perm="'system:dict:del'" type="link" size="small" danger @click="onDeleteData(record)">删除</a-button>
            </template>
          </template>
        </a-table>
      </a-card>
    </a-col>
  </a-row>

  <DictTypeModal v-model:visible="typeModalVisible" :type-id="editingTypeId" @saved="onTypeSaved" />
  <DictDataModal v-model:visible="dataModalVisible" :dict-type="selectedType?.dictType"
                 :data-id="editingDataId" @saved="onDataSaved" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { message, Modal } from 'ant-design-vue'
import { deleteDictData, deleteDictType, listDictData, pageDictType } from '@/api/system/dict.js'
import { createPagination } from '@/utils/pagination.js'
import DictTypeModal from './modules/DictTypeModal.vue'
import DictDataModal from './modules/DictDataModal.vue'

const types = ref([])
const typeLoading = ref(false)
const typeKeyword = ref('')
const typePagination = createPagination({ pageSize: 10 })
const selectedType = ref(null)

const dataList = ref([])
const dataLoading = ref(false)

const typeColumns = [
  { title: '字典名称', dataIndex: 'dictName', key: 'dictName' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const dataColumns = [
  { title: '显示文本', dataIndex: 'dictLabel', key: 'dictLabel' },
  { title: '实际值', dataIndex: 'dictValue', key: 'dictValue' },
  { title: '排序', dataIndex: 'dictSort', key: 'dictSort' },
  { title: '默认', dataIndex: 'isDefault', key: 'isDefault' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const typeRowProps = record => ({
  onClick: () => {
    selectedType.value = record
    loadDataList()
  },
  style: { cursor: 'pointer' },
})

const rowClassName = record => record.id === selectedType.value?.id ? 'dict-row-active' : ''

const loadTypes = () => {
  typeLoading.value = true
  pageDictType({
    keyword: typeKeyword.value,
    pageNum: typePagination.value.current,
    pageSize: typePagination.value.pageSize,
  }).then(res => {
    types.value = res.data.data.records || []
    typePagination.value.total = res.data.data.total
    // 当前选中的类型已经不在列表里时，清空右侧
    if (selectedType.value && !types.value.some(item => item.id === selectedType.value.id)) {
      selectedType.value = null
      dataList.value = []
    }
  }).catch(err => {
    message.error('字典类型加载失败，请稍后重试')
    console.log('字典类型加载失败', err)
  }).finally(() => {
    typeLoading.value = false
  })
}

const handleTypeSearch = () => {
  typePagination.value.current = 1
  loadTypes()
}

const handleTypeTableChange = pag => {
  typePagination.value.current = pag.current
  typePagination.value.pageSize = pag.pageSize
  loadTypes()
}

const loadDataList = () => {
  if (!selectedType.value) return
  dataLoading.value = true
  listDictData(selectedType.value.dictType).then(res => {
    dataList.value = res.data.data || []
  }).catch(err => {
    message.error('字典项加载失败，请稍后重试')
    console.log('字典项加载失败', err)
  }).finally(() => {
    dataLoading.value = false
  })
}

const typeModalVisible = ref(false)
const editingTypeId = ref(null)
const onCreateType = () => {
  editingTypeId.value = null
  typeModalVisible.value = true
}
const onEditType = record => {
  editingTypeId.value = record.id
  typeModalVisible.value = true
}
const onTypeSaved = () => {
  typeModalVisible.value = false
  loadTypes()
}

const onDeleteType = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除字典类型「${record.dictName}」吗？其下的字典项会一并删除。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteDictType(record.id).then(() => {
        message.success('删除成功')
        if (selectedType.value?.id === record.id) {
          selectedType.value = null
          dataList.value = []
        }
        loadTypes()
      }).catch(err => {
        console.log('字典类型删除失败', err)
      })
    },
  })
}

const dataModalVisible = ref(false)
const editingDataId = ref(null)
const onCreateData = () => {
  editingDataId.value = null
  dataModalVisible.value = true
}
const onEditData = record => {
  editingDataId.value = record.id
  dataModalVisible.value = true
}
const onDataSaved = () => {
  dataModalVisible.value = false
  loadDataList()
}

const onDeleteData = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除字典项「${record.dictLabel}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteDictData(record.id).then(() => {
        message.success('删除成功')
        loadDataList()
      }).catch(err => {
        console.log('字典项删除失败', err)
      })
    },
  })
}

onMounted(loadTypes)
</script>

<style scoped>
.dict-name {
  font-weight: 500;
}

.dict-sub {
  color: #999;
  font-size: 12px;
}

.panel-sub {
  margin-left: 6px;
  color: #999;
  font-size: 12px;
  font-weight: normal;
}

.dict-empty {
  padding: 48px 0;
}

.type-toolbar {
  margin-bottom: 10px;
}

:deep(.dict-row-active) > td {
  background: #e6f4ff;
}
</style>

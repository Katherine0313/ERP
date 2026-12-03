<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="名称 / 编码 / 助记码" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="PRODUCT_STATUS.map(item => ({ value: item.value, label: item.label }))" />
        </a-form-item>
        <a-form-item>
          <CategoryTreeSelect v-model:value="categoryId" :tree-data="categoryTree" placeholder="全部类目"
                              width="180px" />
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
        <a-space wrap>
          <a-button type="primary" @click="onCreate">新增商品</a-button>
          <a-button danger :disabled="selectedRowKeys.length === 0" @click="onBatchDelete">批量删除</a-button>
          <a-button @click="importVisible = true">导入</a-button>
          <a-button @click="onExport">导出 Excel</a-button>
          <a-button @click="onBatchEnable">启用</a-button>
          <a-button @click="onBatchDisable">禁用</a-button>
          <a-button @click="onBatchEdit">批量编辑</a-button>
          <a-button @click="onBatchStock">修正库存</a-button>
          <a-button @click="onBatchCost">修正成本</a-button>
          <a-popover trigger="click" placement="bottomRight">
            <template #content>
              <div class="column-setting">
                <div class="column-setting-title">显示的列</div>
                <a-checkbox-group v-model:value="visibleColumnKeys"
                                  :options="allColumns.map(item => ({ label: item.title, value: item.key }))"
                                  @change="onColumnChange" />
              </div>
            </template>
            <a-button>列设置 ▾</a-button>
          </a-popover>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <ProductInfoModal v-model:visible="modalVisible" :product-id="editingId" :category-tree="categoryTree"
                      @saved="onSaved" />
    <ProductImportModal v-model:visible="importVisible" @imported="onImported" />
    <ProductBatchEditModal v-model:visible="batchEditVisible" :ids="selectedRowKeys" :category-tree="categoryTree"
                           @saved="onBatchSaved" />
    <ProductBatchNumberModal v-model:visible="numberModalVisible" :ids="selectedRowKeys" :mode="numberMode"
                             @saved="onBatchSaved" />

    <!-- 商品列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :row-selection="rowSelection" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'name'">
          <div class="product-name">{{ record.name }}</div>
          <div v-if="record.mnemonic" class="product-sub">{{ record.mnemonic }}</div>
        </template>
        <template v-if="['purchasePrice', 'retailPrice', 'salePrice', 'lowPrice'].includes(column.key)">
          {{ formatAmount(record[column.dataIndex]) }}
        </template>
        <template v-if="column.key === 'stockQuantity'">
          {{ formatQuantity(record.stockQuantity) }}
        </template>
        <template v-if="column.key === 'costPrice'">
          {{ formatAmount(record.costPrice) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="statusColor(record.status)">{{ statusLabel(record.status) }}</a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button type="link" size="small" @click="onToggleStatus(record)">
            {{ record.status === '1' ? '下架' : '上架' }}
          </a-button>
          <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import {
  batchProductStatus,
  deleteProduct,
  exportProduct,
  pageProduct,
  updateProductStatus,
} from '@/api/product/product.js'
import { treeCategory } from '@/api/product/category.js'
import CategoryTreeSelect from '@/component/CategoryTreeSelect.vue'
import { PRODUCT_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import ProductInfoModal from './modules/ProductInfoModal.vue'
import ProductImportModal from './modules/ProductImportModal.vue'
import ProductBatchEditModal from './modules/ProductBatchEditModal.vue'
import ProductBatchNumberModal from './modules/ProductBatchNumberModal.vue'

// 类目树
const categoryTree = ref([])
const loadCategoryTree = () => {
  treeCategory().then(res => {
    categoryTree.value = res.data.data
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
const status = ref(undefined)
const categoryId = ref(undefined)

// 组装查询参数：导出时不带分页
const buildQuery = (withPage = true) => {
  const params = {
    keyword: keyword.value,
    status: status.value,
    categoryId: categoryId.value,
  }
  if (withPage) {
    params.pageNum = pagination.value.current
    params.pageSize = pagination.value.pageSize
  }
  return params
}

// 加载商品数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageProduct(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('商品列表加载失败', err)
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
  status.value = undefined
  categoryId.value = undefined
  handleSearch()
}

// 可勾选的全部数据列（选择列由 rowSelection 提供，操作列固定显示）
const allColumns = [
  {
    title: '商品编码',
    dataIndex: 'productNo',
    key: 'productNo',
    width: 130
  },
  {
    title: '商品名称',
    key: 'name',
    width: 200
  },
  {
    title: '类目',
    dataIndex: 'categoryName',
    key: 'categoryName',
    width: 130
  },
  {
    title: '默认单位',
    dataIndex: 'unitName',
    key: 'unitName',
    width: 100
  },
  {
    title: '规格数',
    dataIndex: 'skuCount',
    key: 'skuCount',
    width: 80,
    align: 'center'
  },
  {
    title: '采购价',
    dataIndex: 'purchasePrice',
    key: 'purchasePrice',
    width: 100,
    align: 'right'
  },
  {
    title: '零售价',
    dataIndex: 'retailPrice',
    key: 'retailPrice',
    width: 100,
    align: 'right'
  },
  {
    title: '销售价',
    dataIndex: 'salePrice',
    key: 'salePrice',
    width: 100,
    align: 'right'
  },
  {
    title: '最低售价',
    dataIndex: 'lowPrice',
    key: 'lowPrice',
    width: 100,
    align: 'right'
  },
  {
    title: '库存数量',
    dataIndex: 'stockQuantity',
    key: 'stockQuantity',
    width: 100,
    align: 'right'
  },
  {
    title: '成本价',
    dataIndex: 'costPrice',
    key: 'costPrice',
    width: 100,
    align: 'right'
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 90,
    align: 'center'
  },
]
const allColumnKeys = allColumns.map(item => item.key)

// 列设置：勾选要显示的列，选择结果持久化到 localStorage
const COLUMN_STORAGE_KEY = 'erp_product_columns'
const visibleColumnKeys = ref([...allColumnKeys])
const loadColumnSetting = () => {
  const saved = localStorage.getItem(COLUMN_STORAGE_KEY)
  if (!saved) return
  try {
    const keys = JSON.parse(saved)
    if (Array.isArray(keys) && keys.length > 0) {
      visibleColumnKeys.value = keys.filter(key => allColumnKeys.includes(key))
    }
  } catch (error) {
    // 配置损坏时忽略，用默认列
  }
}
const onColumnChange = (checkedKeys) => {
  visibleColumnKeys.value = checkedKeys
  localStorage.setItem(COLUMN_STORAGE_KEY, JSON.stringify(checkedKeys))
}
const columns = computed(() => {
  const chosen = allColumns.filter(item => visibleColumnKeys.value.includes(item.key))
  return [...chosen, {
    title: '操作',
    key: 'action',
    width: 200,
    align: 'center'
  }]
})

// ====================== 勾选 =====================
const selectedRowKeys = ref([])
const rowSelection = {
  selectedRowKeys,
  onChange(keys) {
    selectedRowKeys.value = keys
  },
}

// ====================== 新增 / 修改弹窗 =====================
const modalVisible = ref(false)
const editingId = ref(null)
const onCreate = () => {
  editingId.value = null
  modalVisible.value = true
}
const onEdit = (record) => {
  editingId.value = record.id
  modalVisible.value = true
}
const onSaved = () => {
  modalVisible.value = false
  selectedRowKeys.value = []
  loadData()
}

// ====================== 批量操作 =====================
const importVisible = ref(false)
const batchEditVisible = ref(false)
const numberModalVisible = ref(false)
const numberMode = ref('stock')
const requireSelection = () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请先选择商品')
    return false
  }
  return true
}
const onBatchSaved = () => {
  selectedRowKeys.value = []
  loadData()
}
const onBatchEnable = () => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  batchProductStatus(selectedRowKeys.value, '1')
      .then(() => {
        message.success(`已启用 ${count} 个商品`)
        onBatchSaved()
      })
      .catch(err => {
        message.error('批量启用失败')
        console.log('商品批量启用失败', err)
      })
}
const onBatchDisable = () => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  batchProductStatus(selectedRowKeys.value, '2')
      .then(() => {
        message.success(`已停用 ${count} 个商品`)
        onBatchSaved()
      })
      .catch(err => {
        message.error('批量停用失败')
        console.log('商品批量停用失败', err)
      })
}
const onBatchEdit = () => {
  if (requireSelection()) batchEditVisible.value = true
}
const onBatchStock = () => {
  if (!requireSelection()) return
  numberMode.value = 'stock'
  numberModalVisible.value = true
}
const onBatchCost = () => {
  if (!requireSelection()) return
  numberMode.value = 'cost'
  numberModalVisible.value = true
}
const onImported = () => {
  onBatchSaved()
}

// ====================== 单条操作 =====================
const onToggleStatus = (record) => {
  const target = record.status === '1' ? '2' : '1'
  updateProductStatus(record.id, target)
      .then(() => {
        message.success(target === '1' ? '已上架' : '已下架')
        loadData()
      })
      .catch(err => {
        message.error('状态更新失败')
        console.log('商品状态更新失败', err)
      })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除商品「${record.name}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteProduct(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('商品删除失败', err)
          })
    },
  })
}
const onBatchDelete = () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请先选择要删除的商品')
    return
  }
  const count = selectedRowKeys.value.length
  Modal.confirm({
    title: '批量删除确认',
    content: `确定要删除选中的 ${count} 个商品吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      Promise.all(selectedRowKeys.value.map(id => deleteProduct(id)))
          .then(() => {
            selectedRowKeys.value = []
            message.success(`已删除 ${count} 个商品`)
            loadData()
          })
          .catch(err => {
            message.error('批量删除失败')
            console.log('商品批量删除失败', err)
          })
    },
  })
}

// 导出
const onExport = () => {
  exportProduct(buildQuery(false))
      .then(res => {
        const blob = new Blob([res.data], {
          type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        })
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = '商品信息.xlsx'
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        URL.revokeObjectURL(url)
        message.success('导出成功')
      })
      .catch(err => {
        message.error('导出失败')
        console.log('商品导出失败', err)
      })
}

// 状态字典：取色与取文案
const statusColor = (status) => {
  for (const item of PRODUCT_STATUS) {
    if (item.value === status) return item.color
  }
  return 'default'
}
const statusLabel = (status) => {
  for (const item of PRODUCT_STATUS) {
    if (item.value === status) return item.label
  }
  return '-'
}

onMounted(() => {
  loadCategoryTree()
  loadColumnSetting()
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

.product-name {
  font-weight: 500;
}

.product-sub {
  color: #999;
  font-size: 12px;
}

.column-setting-title {
  font-weight: 500;
  margin-bottom: 8px;
}

.column-setting :deep(.ant-checkbox-wrapper) {
  display: flex;
  margin-bottom: 4px;
}
</style>

<template>
  <div class="page-container">
    <el-page-header @back="goBack" content="盘点单详情" />

    <el-descriptions v-if="orderInfo" :column="3" border class="order-info">
      <el-descriptions-item label="盘点单号">{{ orderInfo.orderNo }}</el-descriptions-item>
      <el-descriptions-item label="盘点类型">
        {{ stocktakeTypeMap[orderInfo.stocktakeType] || orderInfo.stocktakeType }}
      </el-descriptions-item>
      <el-descriptions-item label="盘点方式">
        {{ stocktakeMethodMap[orderInfo.stocktakeMethod] || orderInfo.stocktakeMethod }}
      </el-descriptions-item>
      <el-descriptions-item label="仓库">{{ orderInfo.warehouseId }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="statusTagType(orderInfo.status)">
          {{ statusMap[orderInfo.status] || orderInfo.status }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ orderInfo.createdAt }}</el-descriptions-item>
    </el-descriptions>

    <div class="action-bar" v-if="orderInfo">
      <el-button
        type="primary"
        @click="handleCount"
        v-if="orderInfo.status === 'NEW' || orderInfo.status === 'COUNTING'"
      >
        录入盘点
      </el-button>
      <el-button
        type="warning"
        @click="handleReview"
        v-if="orderInfo.status === 'PENDING_REVIEW'"
      >
        复核
      </el-button>
      <el-button
        type="success"
        @click="handleAdjust"
        v-if="orderInfo.status === 'REVIEWED'"
      >
        调整库存
      </el-button>
    </div>

    <el-table :data="orderItems" border stripe class="items-table">
      <el-table-column prop="locationId" label="库位" width="150" />
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="batchNo" label="批次号" width="140" />
      <el-table-column prop="systemQty" label="系统数量" width="100" />
      <el-table-column prop="actualQty" label="实盘数量" width="100">
        <template #default="{ row }">
          <span :class="row.actualQty !== null && row.actualQty !== row.systemQty ? 'text-danger' : ''">
            {{ row.actualQty ?? '-' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="diffQty" label="差异数量" width="100">
        <template #default="{ row }">
          <span v-if="row.diffQty !== null" :class="row.diffQty !== 0 ? 'text-danger' : 'text-success'">
            {{ row.diffQty > 0 ? '+' : '' }}{{ row.diffQty }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="countDialogVisible" title="录入盘点数量" width="600px" destroy-on-close>
      <el-table :data="countItems" border size="small">
        <el-table-column prop="locationId" label="库位" width="120" />
        <el-table-column prop="skuId" label="SKU" width="120" />
        <el-table-column prop="systemQty" label="系统数量" width="100" />
        <el-table-column label="实盘数量" width="140">
          <template #default="{ row }">
            <el-input-number v-model="row.actualQty" :min="0" size="small" />
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="countDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCount">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrder, countItems as countItemsApi, reviewOrder, adjustInventory } from '@/api/stocktake'

const route = useRoute()
const router = useRouter()

const statusMap: Record<string, string> = {
  NEW: '新建',
  COUNTING: '盘点中',
  PENDING_REVIEW: '待复核',
  REVIEWED: '已复核',
  ADJUSTED: '已调整',
  COMPLETED: '已完成'
}

const stocktakeTypeMap: Record<string, string> = {
  FULL: '全盘',
  SAMPLE: '抽盘',
  DYNAMIC: '动态盘'
}

const stocktakeMethodMap: Record<string, string> = {
  OPEN: '明盘',
  BLIND: '盲盘'
}

const statusTagType = (status: string) => {
  const map: Record<string, string> = {
    NEW: 'info',
    COUNTING: 'warning',
    PENDING_REVIEW: 'warning',
    REVIEWED: '',
    ADJUSTED: 'success',
    COMPLETED: 'success'
  }
  return map[status] || 'info'
}

const orderInfo = ref<any>(null)
const orderItems = ref<any[]>([])
const countDialogVisible = ref(false)
const countItems = ref<any[]>([])

const fetchOrder = async () => {
  const id = route.params.id as string
  const res = await getOrder(id)
  orderInfo.value = res.data
  orderItems.value = res.data.items || []
}

const goBack = () => {
  router.push('/stocktakes')
}

const handleCount = () => {
  countItems.value = orderItems.value.map(item => ({
    ...item,
    actualQty: item.actualQty ?? 0
  }))
  countDialogVisible.value = true
}

const submitCount = async () => {
  const items = countItems.value.map(item => ({
    itemId: item.id,
    actualQty: item.actualQty
  }))
  await countItemsApi({
    orderId: orderInfo.value.id,
    items
  })
  ElMessage.success('盘点数据提交成功')
  countDialogVisible.value = false
  fetchOrder()
}

const handleReview = () => {
  ElMessageBox.confirm('确认复核该盘点单吗？', '提示', { type: 'info' })
    .then(async () => {
      await reviewOrder(orderInfo.value.id)
      ElMessage.success('复核成功')
      fetchOrder()
    })
    .catch(() => {})
}

const handleAdjust = () => {
  ElMessageBox.confirm('确认根据盘点结果调整库存吗？', '提示', { type: 'warning' })
    .then(async () => {
      await adjustInventory(orderInfo.value.id)
      ElMessage.success('库存调整成功')
      fetchOrder()
    })
    .catch(() => {})
}

onMounted(() => {
  fetchOrder()
})
</script>

<style scoped>
.page-container {
  padding: 20px;
}
.order-info {
  margin-top: 20px;
}
.action-bar {
  margin: 16px 0;
  display: flex;
  gap: 8px;
}
.items-table {
  margin-top: 16px;
}
.text-danger {
  color: #f56c6c;
  font-weight: bold;
}
.text-success {
  color: #67c23a;
  font-weight: bold;
}
</style>

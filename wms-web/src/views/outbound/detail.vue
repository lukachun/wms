<template>
  <div class="page-container">
    <el-page-header @back="goBack" content="出库单详情" />

    <el-descriptions v-if="orderInfo" :column="3" border class="order-info">
      <el-descriptions-item label="出库单号">{{ orderInfo.orderNo }}</el-descriptions-item>
      <el-descriptions-item label="业务类型">{{ orderInfo.bizType }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="statusTagType(orderInfo.status)">
          {{ statusMap[orderInfo.status] || orderInfo.status }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="仓库">{{ orderInfo.warehouseId }}</el-descriptions-item>
      <el-descriptions-item label="客户">{{ orderInfo.customerId }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ orderInfo.createdAt }}</el-descriptions-item>
      <el-descriptions-item label="备注" :span="3">{{ orderInfo.remark || '-' }}</el-descriptions-item>
    </el-descriptions>

    <div class="action-bar" v-if="orderInfo">
      <el-button
        type="primary"
        @click="handleAllocate"
        v-if="orderInfo.status === 'NEW'"
      >
        分配库存
      </el-button>
      <el-button
        type="success"
        @click="handleShip"
        v-if="orderInfo.status === 'PICKED'"
      >
        确认发货
      </el-button>
      <el-button
        type="danger"
        @click="handleCancel"
        v-if="orderInfo.status === 'NEW' || orderInfo.status === 'ALLOCATED'"
      >
        取消订单
      </el-button>
    </div>

    <el-table :data="orderItems" border stripe class="items-table">
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="requiredQty" label="需求数量" width="120" />
      <el-table-column prop="allocatedQty" label="分配数量" width="120" />
      <el-table-column prop="pickedQty" label="拣货数量" width="120" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrder, allocateOrder, shipOrder, cancelOrder } from '@/api/outbound'

const route = useRoute()
const router = useRouter()

const statusMap: Record<string, string> = {
  NEW: '新建',
  ALLOCATED: '已分配',
  PICKING: '拣货中',
  PICKED: '已拣货',
  SHIPPED: '已发货',
  CANCELLED: '已取消'
}

const statusTagType = (status: string) => {
  const map: Record<string, string> = {
    NEW: 'info',
    ALLOCATED: 'warning',
    PICKING: 'warning',
    PICKED: '',
    SHIPPED: 'success',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const orderInfo = ref<any>(null)
const orderItems = ref<any[]>([])

const fetchOrder = async () => {
  const id = route.params.id as string
  const res = await getOrder(id)
  orderInfo.value = res.data
  orderItems.value = res.data.items || []
}

const goBack = () => {
  router.push('/outbound-orders')
}

const handleAllocate = () => {
  ElMessageBox.confirm('确认分配库存吗？', '提示', { type: 'info' })
    .then(async () => {
      await allocateOrder(orderInfo.value.id)
      ElMessage.success('分配成功')
      fetchOrder()
    })
    .catch(() => {})
}

const handleShip = () => {
  ElMessageBox.confirm('确认发货吗？', '提示', { type: 'info' })
    .then(async () => {
      await shipOrder(orderInfo.value.id)
      ElMessage.success('发货成功')
      fetchOrder()
    })
    .catch(() => {})
}

const handleCancel = () => {
  ElMessageBox.confirm('确认取消该出库单吗？', '提示', { type: 'warning' })
    .then(async () => {
      await cancelOrder(orderInfo.value.id)
      ElMessage.success('取消成功')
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
</style>

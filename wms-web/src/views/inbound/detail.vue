<template>
  <div class="page-container">
    <el-page-header @back="goBack" content="入库单详情" />

    <el-descriptions v-if="orderInfo" :column="3" border class="order-info">
      <el-descriptions-item label="入库单号">{{ orderInfo.orderNo }}</el-descriptions-item>
      <el-descriptions-item label="业务类型">{{ orderInfo.bizType }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="statusTagType(orderInfo.status)">
          {{ statusMap[orderInfo.status] || orderInfo.status }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="仓库">{{ orderInfo.warehouseId }}</el-descriptions-item>
      <el-descriptions-item label="供应商">{{ orderInfo.supplierId }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ orderInfo.createdAt }}</el-descriptions-item>
      <el-descriptions-item label="备注" :span="3">{{ orderInfo.remark || '-' }}</el-descriptions-item>
    </el-descriptions>

    <div class="action-bar" v-if="orderInfo">
      <el-button
        type="danger"
        @click="handleCancel"
        v-if="orderInfo.status === 'NEW'"
      >
        取消订单
      </el-button>
    </div>

    <el-table :data="orderItems" border stripe class="items-table">
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="expectedQty" label="预期数量" width="120" />
      <el-table-column prop="receivedQty" label="已收货数量" width="120" />
      <el-table-column prop="putawayQty" label="已上架数量" width="120" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            @click="handleReceive(row)"
            v-if="row.status !== 'COMPLETED' && orderInfo?.status !== 'CANCELLED'"
          >
            收货
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="receiveDialogVisible" title="收货确认" width="400px" destroy-on-close>
      <el-form ref="receiveFormRef" :model="receiveForm" :rules="receiveRules" label-width="100px">
        <el-form-item label="收货数量" prop="qty">
          <el-input-number v-model="receiveForm.qty" :min="1" />
        </el-form-item>
        <el-form-item label="批次号" prop="batchNo">
          <el-input v-model="receiveForm.batchNo" placeholder="请输入批次号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receiveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReceive">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { getOrder, receiveOrder, cancelOrder } from '@/api/inbound'

const route = useRoute()
const router = useRouter()

const statusMap: Record<string, string> = {
  NEW: '新建',
  PARTIAL_RECEIVED: '部分收货',
  RECEIVED: '已收货',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

const statusTagType = (status: string) => {
  const map: Record<string, string> = {
    NEW: 'info',
    PARTIAL_RECEIVED: 'warning',
    RECEIVED: 'success',
    COMPLETED: 'success',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const orderInfo = ref<any>(null)
const orderItems = ref<any[]>([])
const receiveDialogVisible = ref(false)
const receiveFormRef = ref<FormInstance>()
const currentItem = ref<any>(null)

const receiveForm = reactive({
  qty: 1,
  batchNo: ''
})

const receiveRules: FormRules = {
  qty: [{ required: true, message: '请输入收货数量', trigger: 'blur' }]
}

const fetchOrder = async () => {
  const id = route.params.id as string
  const res = await getOrder(id)
  orderInfo.value = res.data
  orderItems.value = res.data.items || []
}

const goBack = () => {
  router.push('/inbound-orders')
}

const handleReceive = (row: any) => {
  currentItem.value = row
  receiveForm.qty = 1
  receiveForm.batchNo = row.batchNo || ''
  receiveDialogVisible.value = true
}

const submitReceive = async () => {
  await receiveFormRef.value?.validate()
  await receiveOrder({
    orderId: orderInfo.value.id,
    itemId: currentItem.value.id,
    qty: receiveForm.qty,
    batchNo: receiveForm.batchNo
  })
  ElMessage.success('收货成功')
  receiveDialogVisible.value = false
  fetchOrder()
}

const handleCancel = () => {
  ElMessageBox.confirm('确认取消该入库单吗？', '提示', { type: 'warning' })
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

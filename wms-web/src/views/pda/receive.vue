<template>
  <div class="pda-page">
    <div class="pda-header">
      <h2>PDA 收货</h2>
    </div>

    <div class="pda-input-section">
      <el-input
        v-model="orderNo"
        placeholder="请扫描或输入入库单号"
        size="large"
        clearable
        @keyup.enter="loadOrder"
      >
        <template #append>
          <el-button @click="loadOrder" type="primary">查询</el-button>
        </template>
      </el-input>
    </div>

    <div v-if="orderInfo" class="pda-order-info">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="入库单号">{{ orderInfo.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag size="small">{{ orderInfo.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="供应商">{{ orderInfo.supplierId }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div v-if="orderItems.length > 0" class="pda-items">
      <div
        v-for="(item, index) in orderItems"
        :key="index"
        class="pda-item-card"
        @click="selectItem(item)"
      >
        <div class="item-info">
          <div class="item-sku">SKU: {{ item.skuId }}</div>
          <div class="item-qty">
            预期: {{ item.expectedQty }} | 已收: {{ item.receivedQty || 0 }}
          </div>
        </div>
        <div class="item-status">
          <el-tag :type="item.status === 'COMPLETED' ? 'success' : 'warning'" size="small">
            {{ item.status }}
          </el-tag>
        </div>
      </div>
    </div>

    <el-dialog
      v-model="receiveDialogVisible"
      title="确认收货"
      width="90%"
      :close-on-click-modal="false"
    >
      <el-form label-width="80px">
        <el-form-item label="SKU">
          <span>{{ currentItem?.skuId }}</span>
        </el-form-item>
        <el-form-item label="收货数量">
          <el-input-number
            v-model="receiveQty"
            :min="1"
            size="large"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="batchNo" placeholder="请输入批次号" size="large" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="large" @click="receiveDialogVisible = false">取消</el-button>
        <el-button size="large" type="primary" @click="submitReceive" :loading="submitting">
          确认收货
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrder, receiveOrder } from '@/api/inbound'

const orderNo = ref('')
const orderInfo = ref<any>(null)
const orderItems = ref<any[]>([])
const receiveDialogVisible = ref(false)
const currentItem = ref<any>(null)
const receiveQty = ref(1)
const batchNo = ref('')
const submitting = ref(false)

const loadOrder = async () => {
  if (!orderNo.value) {
    ElMessage.warning('请输入入库单号')
    return
  }
  try {
    const res = await getOrder(orderNo.value)
    orderInfo.value = res.data
    orderItems.value = res.data.items || []
  } catch {
    ElMessage.error('未找到该入库单')
    orderInfo.value = null
    orderItems.value = []
  }
}

const selectItem = (item: any) => {
  if (item.status === 'COMPLETED') {
    ElMessage.info('该明细已完成收货')
    return
  }
  currentItem.value = item
  receiveQty.value = item.expectedQty - (item.receivedQty || 0)
  batchNo.value = item.batchNo || ''
  receiveDialogVisible.value = true
}

const submitReceive = async () => {
  if (receiveQty.value <= 0) {
    ElMessage.warning('收货数量必须大于0')
    return
  }
  submitting.value = true
  try {
    await receiveOrder({
      orderId: orderInfo.value.id,
      itemId: currentItem.value.id,
      qty: receiveQty.value,
      batchNo: batchNo.value
    })
    ElMessage.success('收货成功')
    receiveDialogVisible.value = false
    loadOrder()
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.pda-page {
  padding: 16px;
  max-width: 500px;
  margin: 0 auto;
}
.pda-header {
  text-align: center;
  margin-bottom: 20px;
}
.pda-header h2 {
  font-size: 20px;
  color: #303133;
}
.pda-input-section {
  margin-bottom: 20px;
}
.pda-order-info {
  margin-bottom: 20px;
}
.pda-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.pda-item-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.pda-item-card:active {
  background-color: #ecf5ff;
  border-color: #409eff;
}
.item-sku {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}
.item-qty {
  font-size: 14px;
  color: #909399;
  margin-top: 4px;
}
</style>

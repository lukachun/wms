<template>
  <div class="pda-page">
    <div class="pda-header">
      <h2>PDA 盘点</h2>
    </div>

    <div class="pda-input-section">
      <el-input
        v-model="orderNo"
        placeholder="请扫描或输入盘点单号"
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
        <el-descriptions-item label="盘点单号">{{ orderInfo.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="仓库">{{ orderInfo.warehouseId }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag size="small">{{ orderInfo.status }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </div>

    <div v-if="orderItems.length > 0" class="pda-items">
      <div class="items-header">
        <span>盘点明细 ({{ orderItems.length }} 项)</span>
      </div>

      <div
        v-for="(item, index) in orderItems"
        :key="index"
        class="pda-item-card"
      >
        <div class="item-info">
          <div class="item-location">库位: {{ item.locationId }}</div>
          <div class="item-sku">SKU: {{ item.skuId }}</div>
          <div class="item-batch" v-if="item.batchNo">批次: {{ item.batchNo }}</div>
          <div class="item-system-qty" v-if="orderInfo?.stocktakeMethod === 'OPEN'">
            系统数量: {{ item.systemQty }}
          </div>
        </div>
        <div class="item-input">
          <el-input-number
            v-model="item.actualQty"
            :min="0"
            size="default"
            controls-position="right"
          />
        </div>
      </div>

      <div class="pda-submit-section">
        <el-button
          type="primary"
          size="large"
          style="width: 100%; height: 50px; font-size: 18px"
          @click="submitCount"
          :loading="submitting"
        >
          提交盘点结果
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrder, countItems } from '@/api/stocktake'

const orderNo = ref('')
const orderInfo = ref<any>(null)
const orderItems = ref<any[]>([])
const submitting = ref(false)

const loadOrder = async () => {
  if (!orderNo.value) {
    ElMessage.warning('请输入盘点单号')
    return
  }
  try {
    const res = await getOrder(orderNo.value)
    orderInfo.value = res.data
    orderItems.value = (res.data.items || []).map((item: any) => ({
      ...item,
      actualQty: item.actualQty ?? 0
    }))
  } catch {
    ElMessage.error('未找到该盘点单')
    orderInfo.value = null
    orderItems.value = []
  }
}

const submitCount = async () => {
  submitting.value = true
  try {
    const items = orderItems.value.map(item => ({
      itemId: item.id,
      actualQty: item.actualQty
    }))
    await countItems({
      orderId: orderInfo.value.id,
      items
    })
    ElMessage.success('盘点数据提交成功')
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
.items-header {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  padding: 8px 0;
  border-bottom: 1px solid #e4e7ed;
}
.pda-item-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
}
.item-location {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.item-sku {
  font-size: 13px;
  color: #606266;
  margin-top: 2px;
}
.item-batch {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.item-system-qty {
  font-size: 12px;
  color: #409eff;
  margin-top: 2px;
}
.item-input {
  flex-shrink: 0;
  margin-left: 12px;
}
.pda-submit-section {
  margin-top: 20px;
  padding-bottom: 20px;
}
</style>

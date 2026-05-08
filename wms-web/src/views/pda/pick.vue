<template>
  <div class="pda-page">
    <div class="pda-header">
      <h2>PDA 拣货</h2>
    </div>

    <div class="pda-input-section">
      <el-input
        v-model="taskId"
        placeholder="请扫描或输入拣货任务ID"
        size="large"
        clearable
        @keyup.enter="loadTask"
      >
        <template #append>
          <el-button @click="loadTask" type="primary">查询</el-button>
        </template>
      </el-input>
    </div>

    <div v-if="taskInfo" class="pda-task-info">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="任务ID">{{ taskInfo.id }}</el-descriptions-item>
        <el-descriptions-item label="出库单ID">{{ taskInfo.orderId }}</el-descriptions-item>
        <el-descriptions-item label="SKU">{{ taskInfo.skuId }}</el-descriptions-item>
        <el-descriptions-item label="库位">{{ taskInfo.locationId }}</el-descriptions-item>
        <el-descriptions-item label="需求数量">
          <span class="highlight-qty">{{ taskInfo.requiredQty }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="已拣数量">{{ taskInfo.pickedQty || 0 }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="taskInfo.status === 'COMPLETED' ? 'success' : 'warning'">
            {{ taskInfo.status === 'COMPLETED' ? '已完成' : '待拣货' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <div v-if="taskInfo.status !== 'COMPLETED'" class="pda-action-section">
        <el-form label-width="80px">
          <el-form-item label="拣货数量">
            <el-input-number
              v-model="pickedQty"
              :min="1"
              :max="taskInfo.requiredQty"
              size="large"
              style="width: 100%"
            />
          </el-form-item>
        </el-form>
        <el-button
          type="primary"
          size="large"
          style="width: 100%; height: 50px; font-size: 18px"
          @click="confirmPickTask"
          :loading="submitting"
        >
          确认拣货
        </el-button>
      </div>

      <div v-else class="pda-completed">
        <el-result icon="success" title="该任务已完成" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listPickTasks, confirmPick } from '@/api/outbound'

const taskId = ref('')
const taskInfo = ref<any>(null)
const pickedQty = ref(1)
const submitting = ref(false)

const loadTask = async () => {
  if (!taskId.value) {
    ElMessage.warning('请输入拣货任务ID')
    return
  }
  try {
    const res = await listPickTasks({ id: taskId.value })
    if (res.data.records && res.data.records.length > 0) {
      taskInfo.value = res.data.records[0]
      pickedQty.value = taskInfo.value.requiredQty - (taskInfo.value.pickedQty || 0)
    } else {
      ElMessage.error('未找到该拣货任务')
      taskInfo.value = null
    }
  } catch {
    ElMessage.error('查询失败')
    taskInfo.value = null
  }
}

const confirmPickTask = async () => {
  if (pickedQty.value <= 0) {
    ElMessage.warning('拣货数量必须大于0')
    return
  }
  submitting.value = true
  try {
    await confirmPick({
      taskId: taskInfo.value.id,
      pickedQty: pickedQty.value
    })
    ElMessage.success('拣货确认成功')
    loadTask()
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
.pda-task-info {
  margin-top: 16px;
}
.pda-action-section {
  margin-top: 20px;
}
.pda-completed {
  margin-top: 20px;
}
.highlight-qty {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}
</style>

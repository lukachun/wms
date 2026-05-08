<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <el-icon><Box /></el-icon>
              <span>库存总量</span>
            </div>
          </template>
          <div class="stat-value">{{ stats.totalInventory }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <el-icon><Download /></el-icon>
              <span>今日入库</span>
            </div>
          </template>
          <div class="stat-value">{{ stats.todayInbound }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <el-icon><Upload /></el-icon>
              <span>今日出库</span>
            </div>
          </template>
          <div class="stat-value">{{ stats.todayOutbound }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <el-icon><Document /></el-icon>
              <span>待盘点</span>
            </div>
          </template>
          <div class="stat-value">{{ stats.pendingStocktake }}</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const stats = reactive({
  totalInventory: 12580,
  todayInbound: 326,
  todayOutbound: 218,
  pendingStocktake: 5,
})
</script>

<style scoped>
.dashboard {
  padding: 20px 0;
}

.stat-card {
  text-align: center;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #606266;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
}
</style>

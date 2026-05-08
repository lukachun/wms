<template>
  <div class="pda-layout">
    <div class="pda-content">
      <router-view />
    </div>
    <div class="pda-nav">
      <router-link to="/pda/receive" class="nav-item" active-class="active">
        <el-icon><Download /></el-icon>
        <span>收货</span>
      </router-link>
      <router-link to="/pda/putaway" class="nav-item" active-class="active">
        <el-icon><Top /></el-icon>
        <span>上架</span>
      </router-link>
      <router-link to="/pda/pick" class="nav-item" active-class="active">
        <el-icon><Finished /></el-icon>
        <span>拣货</span>
      </router-link>
      <router-link to="/pda/stocktake" class="nav-item" active-class="active">
        <el-icon><Document /></el-icon>
        <span>盘点</span>
      </router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.pda-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.pda-content {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.pda-nav {
  display: flex;
  border-top: 1px solid #e6e6e6;
  background: #fff;
  padding: 8px 0;
}

.nav-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  text-decoration: none;
  color: #909399;
  font-size: 12px;
}

.nav-item.active {
  color: #409eff;
}
</style>

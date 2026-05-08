<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="SKU">
          <el-select v-model="queryParams.skuId" placeholder="请选择SKU" clearable filterable>
            <el-option
              v-for="item in skuOptions"
              :key="item.id"
              :label="`${item.skuCode} - ${item.skuName}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="业务类型">
          <el-select v-model="queryParams.bizType" placeholder="请选择业务类型" clearable>
            <el-option label="入库" value="INBOUND" />
            <el-option label="出库" value="OUTBOUND" />
            <el-option label="冻结" value="FREEZE" />
            <el-option label="解冻" value="UNFREEZE" />
            <el-option label="调整" value="ADJUST" />
            <el-option label="盘点" value="STOCKTAKE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="bizType" label="业务类型" width="120">
        <template #default="{ row }">
          <el-tag size="small">{{ bizTypeMap[row.bizType] || row.bizType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="bizNo" label="业务单号" width="180" />
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="locationId" label="库位" width="150" />
      <el-table-column prop="changeQty" label="变动数量" width="120">
        <template #default="{ row }">
          <span :class="row.changeQty > 0 ? 'text-success' : 'text-danger'">
            {{ row.changeQty > 0 ? '+' : '' }}{{ row.changeQty }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="beforeQty" label="变动前数量" width="120" />
      <el-table-column prop="afterQty" label="变动后数量" width="120" />
      <el-table-column prop="operateTime" label="操作时间" width="180" />
    </el-table>

    <el-pagination
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :page-sizes="[10, 20, 50, 100]"
      :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="fetchData"
      @current-change="fetchData"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { listTransactions } from '@/api/inventory'
import { skuApi } from '@/api/master'

const bizTypeMap: Record<string, string> = {
  INBOUND: '入库',
  OUTBOUND: '出库',
  FREEZE: '冻结',
  UNFREEZE: '解冻',
  ADJUST: '调整',
  STOCKTAKE: '盘点'
}

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const skuOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  skuId: undefined as number | undefined,
  bizType: ''
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listTransactions(queryParams)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const fetchSkuOptions = async () => {
  const res = await skuApi.list({ page: 1, size: 1000 })
  skuOptions.value = res.data.records
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.skuId = undefined
  queryParams.bizType = ''
  handleSearch()
}

onMounted(() => {
  fetchData()
  fetchSkuOptions()
})
</script>

<style scoped>
.page-container {
  padding: 20px;
}
.search-bar {
  margin-bottom: 16px;
}
.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.text-success {
  color: #67c23a;
  font-weight: bold;
}
.text-danger {
  color: #f56c6c;
  font-weight: bold;
}
</style>

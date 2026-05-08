<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="盘点单号">
          <el-input v-model="queryParams.orderNo" placeholder="请输入盘点单号" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
            <el-option label="新建" value="NEW" />
            <el-option label="盘点中" value="COUNTING" />
            <el-option label="待复核" value="PENDING_REVIEW" />
            <el-option label="已复核" value="REVIEWED" />
            <el-option label="已调整" value="ADJUSTED" />
            <el-option label="已完成" value="COMPLETED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="handleAdd">新增盘点单</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe @row-click="handleRowClick">
      <el-table-column prop="orderNo" label="盘点单号" width="180" />
      <el-table-column prop="warehouseId" label="仓库" width="150" />
      <el-table-column prop="stocktakeType" label="盘点类型" width="120">
        <template #default="{ row }">
          {{ stocktakeTypeMap[row.stocktakeType] || row.stocktakeType }}
        </template>
      </el-table-column>
      <el-table-column prop="stocktakeMethod" label="盘点方式" width="120">
        <template #default="{ row }">
          {{ stocktakeMethodMap[row.stocktakeMethod] || row.stocktakeMethod }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)">
            {{ statusMap[row.status] || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click.stop="handleView(row)">查看</el-button>
        </template>
      </el-table-column>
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

    <el-dialog v-model="dialogVisible" title="新增盘点单" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="仓库" prop="warehouseId">
          <el-select v-model="formData.warehouseId" placeholder="请选择仓库" filterable>
            <el-option
              v-for="item in warehouseOptions"
              :key="item.id"
              :label="item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点类型" prop="stocktakeType">
          <el-select v-model="formData.stocktakeType" placeholder="请选择盘点类型">
            <el-option label="全盘" value="FULL" />
            <el-option label="抽盘" value="SAMPLE" />
            <el-option label="动态盘" value="DYNAMIC" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点方式" prop="stocktakeMethod">
          <el-select v-model="formData.stocktakeMethod" placeholder="请选择盘点方式">
            <el-option label="明盘" value="OPEN" />
            <el-option label="盲盘" value="BLIND" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点库位" prop="locationIds">
          <el-select
            v-model="formData.locationIds"
            multiple
            placeholder="请选择库位"
            filterable
          >
            <el-option
              v-for="item in locationOptions"
              :key="item.id"
              :label="item.locationCode"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { listOrders, createOrder } from '@/api/stocktake'
import { warehouseApi, locationApi } from '@/api/master'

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

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const warehouseOptions = ref<any[]>([])
const locationOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  orderNo: '',
  status: ''
})

const formData = reactive({
  warehouseId: undefined as number | undefined,
  stocktakeType: '',
  stocktakeMethod: '',
  locationIds: [] as number[]
})

const formRules: FormRules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  stocktakeType: [{ required: true, message: '请选择盘点类型', trigger: 'change' }],
  stocktakeMethod: [{ required: true, message: '请选择盘点方式', trigger: 'change' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listOrders(queryParams)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const fetchOptions = async () => {
  const [whRes, locRes] = await Promise.all([
    warehouseApi.list({ page: 1, size: 1000 }),
    locationApi.list({ page: 1, size: 1000 })
  ])
  warehouseOptions.value = whRes.data.records
  locationOptions.value = locRes.data.records
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.orderNo = ''
  queryParams.status = ''
  handleSearch()
}

const handleAdd = () => {
  Object.assign(formData, {
    warehouseId: undefined,
    stocktakeType: '',
    stocktakeMethod: '',
    locationIds: []
  })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  await formRef.value?.validate()
  await createOrder(formData)
  ElMessage.success('创建成功')
  dialogVisible.value = false
  fetchData()
}

const handleRowClick = (row: any) => {
  router.push(`/stocktakes/${row.id}`)
}

const handleView = (row: any) => {
  router.push(`/stocktakes/${row.id}`)
}

onMounted(() => {
  fetchData()
  fetchOptions()
})
</script>

<style scoped>
.page-container {
  padding: 20px;
}
.search-bar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}
.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

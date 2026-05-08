<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="入库单号">
          <el-input v-model="queryParams.orderNo" placeholder="请输入入库单号" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
            <el-option label="新建" value="NEW" />
            <el-option label="部分收货" value="PARTIAL_RECEIVED" />
            <el-option label="已收货" value="RECEIVED" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="handleAdd">新增入库单</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe @row-click="handleRowClick">
      <el-table-column prop="orderNo" label="入库单号" width="180" />
      <el-table-column prop="bizType" label="业务类型" width="120" />
      <el-table-column prop="warehouseId" label="仓库" width="150" />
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

    <el-dialog v-model="dialogVisible" title="新增入库单" width="800px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="业务类型" prop="bizType">
              <el-select v-model="formData.bizType" placeholder="请选择业务类型">
                <el-option label="采购入库" value="PURCHASE" />
                <el-option label="退货入库" value="RETURN" />
                <el-option label="调拨入库" value="TRANSFER" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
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
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="供应商" prop="supplierId">
              <el-select v-model="formData.supplierId" placeholder="请选择供应商" filterable>
                <el-option
                  v-for="item in supplierOptions"
                  :key="item.id"
                  :label="item.supplierName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="formData.remark" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">入库明细</el-divider>
        <el-button type="primary" size="small" @click="addItem" style="margin-bottom: 12px">添加明细</el-button>
        <el-table :data="formData.items" border size="small">
          <el-table-column label="SKU" min-width="180">
            <template #default="{ row }">
              <el-select v-model="row.skuId" placeholder="请选择SKU" filterable size="small">
                <el-option
                  v-for="item in skuOptions"
                  :key="item.id"
                  :label="`${item.skuCode} - ${item.skuName}`"
                  :value="item.id"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="预期数量" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.expectedQty" :min="1" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="批次号" width="150">
            <template #default="{ row }">
              <el-input v-model="row.batchNo" placeholder="批次号" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ $index }">
              <el-button type="danger" link size="small" @click="removeItem($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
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
import { listOrders, createOrder } from '@/api/inbound'
import { warehouseApi, supplierApi, skuApi } from '@/api/master'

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

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const warehouseOptions = ref<any[]>([])
const supplierOptions = ref<any[]>([])
const skuOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  orderNo: '',
  status: ''
})

const formData = reactive({
  bizType: '',
  warehouseId: undefined as number | undefined,
  supplierId: undefined as number | undefined,
  remark: '',
  items: [] as Array<{ skuId: number | undefined; expectedQty: number; batchNo: string }>
})

const formRules: FormRules = {
  bizType: [{ required: true, message: '请选择业务类型', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }]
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
  const [whRes, supRes, skuRes] = await Promise.all([
    warehouseApi.list({ page: 1, size: 1000 }),
    supplierApi.list({ page: 1, size: 1000 }),
    skuApi.list({ page: 1, size: 1000 })
  ])
  warehouseOptions.value = whRes.data.records
  supplierOptions.value = supRes.data.records
  skuOptions.value = skuRes.data.records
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
    bizType: '',
    warehouseId: undefined,
    supplierId: undefined,
    remark: '',
    items: []
  })
  dialogVisible.value = true
}

const addItem = () => {
  formData.items.push({ skuId: undefined, expectedQty: 1, batchNo: '' })
}

const removeItem = (index: number) => {
  formData.items.splice(index, 1)
}

const handleSubmit = async () => {
  await formRef.value?.validate()
  if (formData.items.length === 0) {
    ElMessage.warning('请至少添加一条明细')
    return
  }
  await createOrder(formData)
  ElMessage.success('创建成功')
  dialogVisible.value = false
  fetchData()
}

const handleRowClick = (row: any) => {
  router.push(`/inbound-orders/${row.id}`)
}

const handleView = (row: any) => {
  router.push(`/inbound-orders/${row.id}`)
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

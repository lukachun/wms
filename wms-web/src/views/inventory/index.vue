<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="仓库">
          <el-select v-model="queryParams.warehouseId" placeholder="请选择仓库" clearable filterable>
            <el-option
              v-for="item in warehouseOptions"
              :key="item.id"
              :label="item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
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
        <el-form-item label="库存状态">
          <el-select v-model="queryParams.stockStatus" placeholder="请选择状态" clearable>
            <el-option label="正常" value="NORMAL" />
            <el-option label="冻结" value="FROZEN" />
            <el-option label="待检" value="QC" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="warehouseId" label="仓库" width="120" />
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="locationId" label="库位" width="150" />
      <el-table-column prop="batchNo" label="批次号" width="140" />
      <el-table-column prop="stockStatus" label="库存状态" width="100">
        <template #default="{ row }">
          <el-tag :type="stockStatusType(row.stockStatus)">
            {{ stockStatusMap[row.stockStatus] || row.stockStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="qtyOnHand" label="在库数量" width="100" />
      <el-table-column prop="qtyAvailable" label="可用数量" width="100" />
      <el-table-column prop="qtyLocked" label="锁定数量" width="100" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button
            type="warning"
            link
            @click="handleFreeze(row)"
            v-if="row.stockStatus === 'NORMAL'"
          >
            冻结
          </el-button>
          <el-button
            type="success"
            link
            @click="handleUnfreeze(row)"
            v-if="row.stockStatus === 'FROZEN'"
          >
            解冻
          </el-button>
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

    <el-dialog v-model="freezeDialogVisible" :title="freezeDialogTitle" width="400px" destroy-on-close>
      <el-form ref="freezeFormRef" :model="freezeForm" :rules="freezeRules" label-width="100px">
        <el-form-item label="数量" prop="qty">
          <el-input-number v-model="freezeForm.qty" :min="1" :max="currentRow?.qtyAvailable || 99999" />
        </el-form-item>
        <el-form-item label="原因" prop="reason">
          <el-input v-model="freezeForm.reason" type="textarea" placeholder="请输入原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="freezeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFreezeAction">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { listInventory, freezeStock, unfreezeStock } from '@/api/inventory'
import { warehouseApi, skuApi } from '@/api/master'

const stockStatusMap: Record<string, string> = {
  NORMAL: '正常',
  FROZEN: '冻结',
  QC: '待检'
}

const stockStatusType = (status: string) => {
  const map: Record<string, string> = {
    NORMAL: 'success',
    FROZEN: 'danger',
    QC: 'warning'
  }
  return map[status] || 'info'
}

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const freezeDialogVisible = ref(false)
const freezeDialogTitle = ref('')
const freezeFormRef = ref<FormInstance>()
const currentRow = ref<any>(null)
const freezeAction = ref<'freeze' | 'unfreeze'>('freeze')
const warehouseOptions = ref<any[]>([])
const skuOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  warehouseId: undefined as number | undefined,
  skuId: undefined as number | undefined,
  stockStatus: ''
})

const freezeForm = reactive({
  qty: 1,
  reason: ''
})

const freezeRules: FormRules = {
  qty: [{ required: true, message: '请输入数量', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listInventory(queryParams)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const fetchOptions = async () => {
  const [whRes, skuRes] = await Promise.all([
    warehouseApi.list({ page: 1, size: 1000 }),
    skuApi.list({ page: 1, size: 1000 })
  ])
  warehouseOptions.value = whRes.data.records
  skuOptions.value = skuRes.data.records
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.warehouseId = undefined
  queryParams.skuId = undefined
  queryParams.stockStatus = ''
  handleSearch()
}

const handleFreeze = (row: any) => {
  currentRow.value = row
  freezeAction.value = 'freeze'
  freezeDialogTitle.value = '冻结库存'
  freezeForm.qty = 1
  freezeForm.reason = ''
  freezeDialogVisible.value = true
}

const handleUnfreeze = (row: any) => {
  currentRow.value = row
  freezeAction.value = 'unfreeze'
  freezeDialogTitle.value = '解冻库存'
  freezeForm.qty = 1
  freezeForm.reason = ''
  freezeDialogVisible.value = true
}

const submitFreezeAction = async () => {
  await freezeFormRef.value?.validate()
  const params = {
    inventoryId: currentRow.value.id,
    qty: freezeForm.qty,
    reason: freezeForm.reason
  }
  if (freezeAction.value === 'freeze') {
    await freezeStock(params)
    ElMessage.success('冻结成功')
  } else {
    await unfreezeStock(params)
    ElMessage.success('解冻成功')
  }
  freezeDialogVisible.value = false
  fetchData()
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
  margin-bottom: 16px;
}
.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

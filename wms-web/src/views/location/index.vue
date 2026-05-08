<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="库位编码">
          <el-input v-model="queryParams.locationCode" placeholder="请输入库位编码" clearable />
        </el-form-item>
        <el-form-item label="库位类型">
          <el-select v-model="queryParams.locationType" placeholder="请选择" clearable>
            <el-option label="托盘位" value="PALLET" />
            <el-option label="货格" value="BIN" />
            <el-option label="拣货位" value="PICK" />
            <el-option label="暂存位" value="STAGING" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="handleAdd">新增库位</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="locationCode" label="库位编码" width="150" />
      <el-table-column prop="locationType" label="库位类型" width="120">
        <template #default="{ row }">
          <el-tag>{{ locationTypeMap[row.locationType] || row.locationType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="warehouseId" label="所属仓库" width="150" />
      <el-table-column prop="zoneId" label="所属库区" width="150" />
      <el-table-column prop="capacityQty" label="容量" width="100" />
      <el-table-column prop="isMixSkuAllowed" label="允许混放SKU" width="120">
        <template #default="{ row }">
          <el-tag :type="row.isMixSkuAllowed ? 'success' : 'info'" size="small">
            {{ row.isMixSkuAllowed ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="isMixBatchAllowed" label="允许混放批次" width="120">
        <template #default="{ row }">
          <el-tag :type="row.isMixBatchAllowed ? 'success' : 'info'" size="small">
            {{ row.isMixBatchAllowed ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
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

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
        <el-form-item label="库位编码" prop="locationCode">
          <el-input v-model="formData.locationCode" placeholder="请输入库位编码" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="库位类型" prop="locationType">
          <el-select v-model="formData.locationType" placeholder="请选择库位类型">
            <el-option label="托盘位" value="PALLET" />
            <el-option label="货格" value="BIN" />
            <el-option label="拣货位" value="PICK" />
            <el-option label="暂存位" value="STAGING" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属仓库" prop="warehouseId">
          <el-select v-model="formData.warehouseId" placeholder="请选择仓库" filterable>
            <el-option
              v-for="item in warehouseOptions"
              :key="item.id"
              :label="item.warehouseName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="所属库区" prop="zoneId">
          <el-select v-model="formData.zoneId" placeholder="请选择库区" filterable>
            <el-option
              v-for="item in zoneOptions"
              :key="item.id"
              :label="item.zoneName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="容量" prop="capacityQty">
          <el-input-number v-model="formData.capacityQty" :min="0" />
        </el-form-item>
        <el-form-item label="允许混放SKU" prop="isMixSkuAllowed">
          <el-switch v-model="formData.isMixSkuAllowed" />
        </el-form-item>
        <el-form-item label="允许混放批次" prop="isMixBatchAllowed">
          <el-switch v-model="formData.isMixBatchAllowed" />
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
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { locationApi, warehouseApi, zoneApi } from '@/api/master'

const locationTypeMap: Record<string, string> = {
  PALLET: '托盘位',
  BIN: '货格',
  PICK: '拣货位',
  STAGING: '暂存位'
}

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const warehouseOptions = ref<any[]>([])
const zoneOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  locationCode: '',
  locationType: ''
})

const formData = reactive({
  id: undefined as number | undefined,
  locationCode: '',
  locationType: '',
  warehouseId: undefined as number | undefined,
  zoneId: undefined as number | undefined,
  capacityQty: 0,
  isMixSkuAllowed: false,
  isMixBatchAllowed: false
})

const formRules: FormRules = {
  locationCode: [{ required: true, message: '请输入库位编码', trigger: 'blur' }],
  locationType: [{ required: true, message: '请选择库位类型', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  zoneId: [{ required: true, message: '请选择库区', trigger: 'change' }]
}

const dialogTitle = ref('')

const fetchData = async () => {
  loading.value = true
  try {
    const res = await locationApi.list(queryParams)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const fetchWarehouseOptions = async () => {
  const res = await warehouseApi.list({ page: 1, size: 1000 })
  warehouseOptions.value = res.data.records
}

const fetchZoneOptions = async () => {
  const res = await zoneApi.list({ page: 1, size: 1000 })
  zoneOptions.value = res.data.records
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.locationCode = ''
  queryParams.locationType = ''
  handleSearch()
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增库位'
  Object.assign(formData, {
    id: undefined,
    locationCode: '',
    locationType: '',
    warehouseId: undefined,
    zoneId: undefined,
    capacityQty: 0,
    isMixSkuAllowed: false,
    isMixBatchAllowed: false
  })
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  dialogTitle.value = '编辑库位'
  Object.assign(formData, row)
  dialogVisible.value = true
}

const handleDelete = (row: any) => {
  ElMessageBox.confirm('确认删除该库位吗？', '提示', { type: 'warning' })
    .then(async () => {
      await locationApi.delete(row.id)
      ElMessage.success('删除成功')
      fetchData()
    })
    .catch(() => {})
}

const handleSubmit = async () => {
  await formRef.value?.validate()
  if (isEdit.value) {
    await locationApi.update(formData.id!, formData)
    ElMessage.success('编辑成功')
  } else {
    await locationApi.create(formData)
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  fetchData()
}

onMounted(() => {
  fetchData()
  fetchWarehouseOptions()
  fetchZoneOptions()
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

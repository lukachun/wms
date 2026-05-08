<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="库区编码">
          <el-input v-model="queryParams.zoneCode" placeholder="请输入库区编码" clearable />
        </el-form-item>
        <el-form-item label="库区名称">
          <el-input v-model="queryParams.zoneName" placeholder="请输入库区名称" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="handleAdd">新增库区</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="zoneCode" label="库区编码" width="150" />
      <el-table-column prop="zoneName" label="库区名称" width="180" />
      <el-table-column prop="zoneType" label="库区类型" width="120">
        <template #default="{ row }">
          <el-tag>{{ zoneTypeMap[row.zoneType] || row.zoneType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="warehouseId" label="所属仓库" width="150" />
      <el-table-column prop="temperatureLayer" label="温层" width="120" />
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
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="库区编码" prop="zoneCode">
          <el-input v-model="formData.zoneCode" placeholder="请输入库区编码" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="库区名称" prop="zoneName">
          <el-input v-model="formData.zoneName" placeholder="请输入库区名称" />
        </el-form-item>
        <el-form-item label="库区类型" prop="zoneType">
          <el-select v-model="formData.zoneType" placeholder="请选择库区类型">
            <el-option label="存储区" value="STORAGE" />
            <el-option label="拣货区" value="PICK" />
            <el-option label="暂存区" value="STAGING" />
            <el-option label="质检区" value="QC" />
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
        <el-form-item label="温层" prop="temperatureLayer">
          <el-input v-model="formData.temperatureLayer" placeholder="请输入温层" />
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
import { zoneApi, warehouseApi } from '@/api/master'

const zoneTypeMap: Record<string, string> = {
  STORAGE: '存储区',
  PICK: '拣货区',
  STAGING: '暂存区',
  QC: '质检区'
}

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const warehouseOptions = ref<any[]>([])

const queryParams = reactive({
  page: 1,
  size: 10,
  zoneCode: '',
  zoneName: ''
})

const formData = reactive({
  id: undefined as number | undefined,
  zoneCode: '',
  zoneName: '',
  zoneType: '',
  warehouseId: undefined as number | undefined,
  temperatureLayer: ''
})

const formRules: FormRules = {
  zoneCode: [{ required: true, message: '请输入库区编码', trigger: 'blur' }],
  zoneName: [{ required: true, message: '请输入库区名称', trigger: 'blur' }],
  zoneType: [{ required: true, message: '请选择库区类型', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }]
}

const dialogTitle = ref('')

const fetchData = async () => {
  loading.value = true
  try {
    const res = await zoneApi.list(queryParams)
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

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.zoneCode = ''
  queryParams.zoneName = ''
  handleSearch()
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增库区'
  Object.assign(formData, {
    id: undefined,
    zoneCode: '',
    zoneName: '',
    zoneType: '',
    warehouseId: undefined,
    temperatureLayer: ''
  })
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  dialogTitle.value = '编辑库区'
  Object.assign(formData, row)
  dialogVisible.value = true
}

const handleDelete = (row: any) => {
  ElMessageBox.confirm('确认删除该库区吗？', '提示', { type: 'warning' })
    .then(async () => {
      await zoneApi.delete(row.id)
      ElMessage.success('删除成功')
      fetchData()
    })
    .catch(() => {})
}

const handleSubmit = async () => {
  await formRef.value?.validate()
  if (isEdit.value) {
    await zoneApi.update(formData.id!, formData)
    ElMessage.success('编辑成功')
  } else {
    await zoneApi.create(formData)
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  fetchData()
}

onMounted(() => {
  fetchData()
  fetchWarehouseOptions()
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

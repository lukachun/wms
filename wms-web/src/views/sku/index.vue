<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="SKU编码">
          <el-input v-model="queryParams.skuCode" placeholder="请输入SKU编码" clearable />
        </el-form-item>
        <el-form-item label="SKU名称">
          <el-input v-model="queryParams.skuName" placeholder="请输入SKU名称" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="handleAdd">新增SKU</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="skuCode" label="SKU编码" width="140" />
      <el-table-column prop="skuName" label="SKU名称" width="180" />
      <el-table-column prop="category" label="类别" width="120" />
      <el-table-column prop="spec" label="规格" width="120" />
      <el-table-column prop="unit" label="单位" width="80" />
      <el-table-column prop="weight" label="重量(kg)" width="100" />
      <el-table-column prop="volume" label="体积(m3)" width="100" />
      <el-table-column prop="shelfLifeDays" label="保质期(天)" width="100" />
      <el-table-column prop="batchRule" label="批次规则" width="100">
        <template #default="{ row }">
          <el-tag size="small">{{ batchRuleMap[row.batchRule] || row.batchRule }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="serialRule" label="序列号规则" width="100">
        <template #default="{ row }">
          <el-tag size="small">{{ serialRuleMap[row.serialRule] || row.serialRule }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="barcode" label="条码" width="150" />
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
      width="700px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="SKU编码" prop="skuCode">
              <el-input v-model="formData.skuCode" placeholder="请输入SKU编码" :disabled="isEdit" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="SKU名称" prop="skuName">
              <el-input v-model="formData.skuName" placeholder="请输入SKU名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类别" prop="category">
              <el-input v-model="formData.category" placeholder="请输入类别" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="规格" prop="spec">
              <el-input v-model="formData.spec" placeholder="请输入规格" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="单位" prop="unit">
              <el-input v-model="formData.unit" placeholder="请输入单位" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="条码" prop="barcode">
              <el-input v-model="formData.barcode" placeholder="请输入条码" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="重量(kg)" prop="weight">
              <el-input-number v-model="formData.weight" :min="0" :precision="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体积(m3)" prop="volume">
              <el-input-number v-model="formData.volume" :min="0" :precision="6" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="保质期(天)" prop="shelfLifeDays">
              <el-input-number v-model="formData.shelfLifeDays" :min="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="批次规则" prop="batchRule">
              <el-select v-model="formData.batchRule" placeholder="请选择批次规则">
                <el-option label="无" value="NONE" />
                <el-option label="按日期" value="DATE" />
                <el-option label="自定义" value="CUSTOM" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="序列号规则" prop="serialRule">
              <el-select v-model="formData.serialRule" placeholder="请选择序列号规则">
                <el-option label="无" value="NONE" />
                <el-option label="必填" value="REQUIRED" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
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
import { skuApi } from '@/api/master'

const batchRuleMap: Record<string, string> = {
  NONE: '无',
  DATE: '按日期',
  CUSTOM: '自定义'
}

const serialRuleMap: Record<string, string> = {
  NONE: '无',
  REQUIRED: '必填'
}

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()

const queryParams = reactive({
  page: 1,
  size: 10,
  skuCode: '',
  skuName: ''
})

const formData = reactive({
  id: undefined as number | undefined,
  skuCode: '',
  skuName: '',
  category: '',
  spec: '',
  unit: '',
  weight: 0,
  volume: 0,
  shelfLifeDays: 0,
  batchRule: 'NONE',
  serialRule: 'NONE',
  barcode: ''
})

const formRules: FormRules = {
  skuCode: [{ required: true, message: '请输入SKU编码', trigger: 'blur' }],
  skuName: [{ required: true, message: '请输入SKU名称', trigger: 'blur' }],
  unit: [{ required: true, message: '请输入单位', trigger: 'blur' }]
}

const dialogTitle = ref('')

const fetchData = async () => {
  loading.value = true
  try {
    const res = await skuApi.list(queryParams)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleReset = () => {
  queryParams.skuCode = ''
  queryParams.skuName = ''
  handleSearch()
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增SKU'
  Object.assign(formData, {
    id: undefined,
    skuCode: '',
    skuName: '',
    category: '',
    spec: '',
    unit: '',
    weight: 0,
    volume: 0,
    shelfLifeDays: 0,
    batchRule: 'NONE',
    serialRule: 'NONE',
    barcode: ''
  })
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  dialogTitle.value = '编辑SKU'
  Object.assign(formData, row)
  dialogVisible.value = true
}

const handleDelete = (row: any) => {
  ElMessageBox.confirm('确认删除该SKU吗？', '提示', { type: 'warning' })
    .then(async () => {
      await skuApi.delete(row.id)
      ElMessage.success('删除成功')
      fetchData()
    })
    .catch(() => {})
}

const handleSubmit = async () => {
  await formRef.value?.validate()
  if (isEdit.value) {
    await skuApi.update(formData.id!, formData)
    ElMessage.success('编辑成功')
  } else {
    await skuApi.create(formData)
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  fetchData()
}

onMounted(() => {
  fetchData()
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

<template>
  <div class="page-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
            <el-option label="待拣货" value="PENDING" />
            <el-option label="已完成" value="COMPLETED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="id" label="任务ID" width="100" />
      <el-table-column prop="orderId" label="出库单ID" width="120" />
      <el-table-column prop="skuId" label="SKU" width="150" />
      <el-table-column prop="locationId" label="库位" width="150" />
      <el-table-column prop="requiredQty" label="需求数量" width="100" />
      <el-table-column prop="pickedQty" label="已拣数量" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'COMPLETED' ? 'success' : 'warning'">
            {{ row.status === 'COMPLETED' ? '已完成' : '待拣货' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            @click="handleConfirm(row)"
            v-if="row.status !== 'COMPLETED'"
          >
            确认拣货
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

    <el-dialog v-model="dialogVisible" title="确认拣货" width="400px" destroy-on-close>
      <el-form ref="formRef" :model="confirmForm" :rules="confirmRules" label-width="100px">
        <el-form-item label="拣货数量" prop="pickedQty">
          <el-input-number v-model="confirmForm.pickedQty" :min="1" :max="currentTask?.requiredQty" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitConfirm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { listPickTasks, confirmPick } from '@/api/outbound'

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const currentTask = ref<any>(null)

const queryParams = reactive({
  page: 1,
  size: 10,
  status: ''
})

const confirmForm = reactive({
  pickedQty: 1
})

const confirmRules: FormRules = {
  pickedQty: [{ required: true, message: '请输入拣货数量', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listPickTasks(queryParams)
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
  queryParams.status = ''
  handleSearch()
}

const handleConfirm = (row: any) => {
  currentTask.value = row
  confirmForm.pickedQty = row.requiredQty
  dialogVisible.value = true
}

const submitConfirm = async () => {
  await formRef.value?.validate()
  await confirmPick({
    taskId: currentTask.value.id,
    pickedQty: confirmForm.pickedQty
  })
  ElMessage.success('拣货确认成功')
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

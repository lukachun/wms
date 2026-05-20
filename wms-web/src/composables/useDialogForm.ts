import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'

interface DialogFormOptions {
  createFn: (data: any) => Promise<any>
  updateFn: (id: number, data: any) => Promise<any>
  deleteFn: (id: number) => Promise<any>
  defaultFormData: Record<string, any>
  onSuccess?: () => void
  entityName?: string
}

export function useDialogForm(options: DialogFormOptions) {
  const { createFn, updateFn, deleteFn, defaultFormData, onSuccess, entityName = '记录' } = options

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const dialogTitle = ref('')
  const formRef = ref<FormInstance>()
  const formData = reactive({ ...defaultFormData })

  const resetForm = () => {
    Object.keys(defaultFormData).forEach(key => {
      ;(formData as any)[key] = defaultFormData[key]
    })
  }

  const handleAdd = (title?: string) => {
    isEdit.value = false
    dialogTitle.value = title || `新增${entityName}`
    resetForm()
    dialogVisible.value = true
  }

  const handleEdit = (row: any, title?: string) => {
    isEdit.value = true
    dialogTitle.value = title || `编辑${entityName}`
    Object.assign(formData, row)
    dialogVisible.value = true
  }

  const handleDelete = (row: any) => {
    ElMessageBox.confirm(`确认删除该${entityName}吗？`, '提示', { type: 'warning' })
      .then(async () => {
        await deleteFn(row.id)
        ElMessage.success('删除成功')
        onSuccess?.()
      })
      .catch(() => {})
  }

  const handleSubmit = async () => {
    await formRef.value?.validate()
    if (isEdit.value) {
      await updateFn(formData.id!, formData)
      ElMessage.success('编辑成功')
    } else {
      await createFn(formData)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    onSuccess?.()
  }

  return { dialogVisible, isEdit, dialogTitle, formRef, formData, handleAdd, handleEdit, handleDelete, handleSubmit }
}

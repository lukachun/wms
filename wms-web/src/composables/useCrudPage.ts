import { onMounted } from 'vue'
import { usePaginatedList } from './usePaginatedList'
import { useDialogForm } from './useDialogForm'

interface CrudApi {
  list: (params: any) => Promise<any>
  create: (data: any) => Promise<any>
  update: (id: number, data: any) => Promise<any>
  delete: (id: number) => Promise<any>
}

interface CrudPageOptions<P extends Record<string, any> = Record<string, any>> {
  api: CrudApi
  defaultQueryParams?: P
  defaultFormData: Record<string, any>
  entityName?: string
}

export function useCrudPage<P extends Record<string, any> = Record<string, any>>(options: CrudPageOptions<P>) {
  const { api, defaultQueryParams = {} as P, defaultFormData, entityName } = options

  const list = usePaginatedList<P>({
    fetchFn: api.list,
    defaultParams: defaultQueryParams
  })

  const form = useDialogForm({
    createFn: api.create,
    updateFn: api.update,
    deleteFn: api.delete,
    defaultFormData,
    entityName,
    onSuccess: list.fetchData
  })

  onMounted(() => {
    list.fetchData()
  })

  return { ...list, ...form }
}

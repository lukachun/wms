import { ref, reactive } from 'vue'

interface PaginatedListOptions<P extends Record<string, any> = Record<string, any>> {
  fetchFn: (params: any) => Promise<any>
  defaultParams?: P
}

export function usePaginatedList<P extends Record<string, any> = Record<string, any>>(options: PaginatedListOptions<P>) {
  const { fetchFn, defaultParams = {} as P } = options

  const loading = ref(false)
  const tableData = ref<any[]>([])
  const total = ref(0)

  const queryParams = reactive({
    page: 1,
    size: 10,
    ...defaultParams
  }) as { page: number; size: number } & P

  const fetchData = async () => {
    loading.value = true
    try {
      const res = await fetchFn(queryParams)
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
    Object.keys(defaultParams).forEach(key => {
      ;(queryParams as any)[key] = (defaultParams as any)[key]
    })
    handleSearch()
  }

  return { loading, tableData, total, queryParams, fetchData, handleSearch, handleReset }
}

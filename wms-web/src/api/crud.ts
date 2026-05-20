import request from '@/utils/request'

export interface CrudApi<T = any> {
  list: (params?: any) => Promise<any>
  getById: (id: number) => Promise<any>
  create: (data: Partial<T>) => Promise<any>
  update: (id: number, data: Partial<T>) => Promise<any>
  delete: (id: number) => Promise<any>
}

export function createCrudApi<T = any>(basePath: string): CrudApi<T> {
  return {
    list: (params?: any) => request.get(basePath, { params }),
    getById: (id: number) => request.get(`${basePath}/${id}`),
    create: (data: Partial<T>) => request.post(basePath, data),
    update: (id: number, data: Partial<T>) => request.put(`${basePath}/${id}`, data),
    delete: (id: number) => request.delete(`${basePath}/${id}`)
  }
}

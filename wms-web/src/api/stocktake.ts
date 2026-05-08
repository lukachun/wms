import request from '@/utils/request'

// ==================== Stocktake Orders ====================

export function listStocktakeOrders(params?: any) {
  return request.get('/api/stocktakes', { params })
}

export function getStocktakeOrder(id: number) {
  return request.get(`/api/stocktakes/${id}`)
}

export function createStocktakeOrder(data: any) {
  return request.post('/api/stocktakes', data)
}

export function countStocktakeItems(id: number, data: any) {
  return request.post(`/api/stocktakes/${id}/count`, data)
}

export function reviewStocktakeOrder(id: number, data: any) {
  return request.post(`/api/stocktakes/${id}/review`, data)
}

export function adjustStocktakeInventory(id: number) {
  return request.post(`/api/stocktakes/${id}/adjust`)
}

// Aliases for views that use short names
export const listOrders = listStocktakeOrders
export const getOrder = getStocktakeOrder
export const createOrder = createStocktakeOrder
export const countItems = countStocktakeItems
export const reviewOrder = reviewStocktakeOrder
export const adjustInventory = adjustStocktakeInventory

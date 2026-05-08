import request from '@/utils/request'

// ==================== Outbound Orders ====================

export function listOutboundOrders(params?: any) {
  return request.get('/api/outbound-orders', { params })
}

export function getOutboundOrder(id: number) {
  return request.get(`/api/outbound-orders/${id}`)
}

export function createOutboundOrder(data: any) {
  return request.post('/api/outbound-orders', data)
}

export function allocateOutboundOrder(id: number) {
  return request.post(`/api/outbound-orders/${id}/allocate`)
}

export function shipOutboundOrder(id: number, data?: any) {
  return request.post(`/api/outbound-orders/${id}/ship`, data)
}

export function cancelOutboundOrder(id: number) {
  return request.post(`/api/outbound-orders/${id}/cancel`)
}

// ==================== Pick Tasks ====================

export function listPickTasks(params?: any) {
  return request.get('/api/pick-tasks', { params })
}

export function confirmPick(id: number, data?: any) {
  return request.post(`/api/pick-tasks/${id}/confirm`, data)
}

// Aliases for views that use short names
export const listOrders = listOutboundOrders
export const getOrder = getOutboundOrder
export const createOrder = createOutboundOrder
export const allocateOrder = allocateOutboundOrder
export const shipOrder = shipOutboundOrder
export const cancelOrder = cancelOutboundOrder

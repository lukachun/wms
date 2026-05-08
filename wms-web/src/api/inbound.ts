import request from '@/utils/request'

// ==================== Inbound Orders ====================

export function listInboundOrders(params?: any) {
  return request.get('/api/inbound-orders', { params })
}

export function getInboundOrder(id: number) {
  return request.get(`/api/inbound-orders/${id}`)
}

export function createInboundOrder(data: any) {
  return request.post('/api/inbound-orders', data)
}

export function receiveInboundOrder(id: number, data: any) {
  return request.post(`/api/inbound-orders/${id}/receive`, data)
}

export function cancelInboundOrder(id: number) {
  return request.post(`/api/inbound-orders/${id}/cancel`)
}

// ==================== Putaway Tasks ====================

export function listPutawayTasks(params?: any) {
  return request.get('/api/putaway-tasks', { params })
}

export function confirmPutaway(id: number, data?: any) {
  return request.post(`/api/putaway-tasks/${id}/confirm`, data)
}

// Aliases for views that use short names
export const listOrders = listInboundOrders
export const getOrder = getInboundOrder
export const createOrder = createInboundOrder
export const receiveOrder = receiveInboundOrder
export const cancelOrder = cancelInboundOrder

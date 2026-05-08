import request from '@/utils/request'

// ==================== Inventory ====================

export function listInventory(params?: any) {
  return request.get('/api/inventory', { params })
}

export function listInventoryTransactions(params?: any) {
  return request.get('/api/inventory/transactions', { params })
}

export function freezeStock(data: any) {
  return request.post('/api/inventory/freeze', data)
}

export function unfreezeStock(data: any) {
  return request.post('/api/inventory/unfreeze', data)
}

export function adjustStock(data: any) {
  return request.post('/api/inventory/adjust', data)
}

// Alias
export const listTransactions = listInventoryTransactions

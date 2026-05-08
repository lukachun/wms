import request from '@/utils/request'

// ==================== Warehouse ====================

export function listWarehouses(params?: any) {
  return request.get('/api/warehouses', { params })
}

export function getWarehouseById(id: number) {
  return request.get(`/api/warehouses/${id}`)
}

export function createWarehouse(data: any) {
  return request.post('/api/warehouses', data)
}

export function updateWarehouse(id: number, data: any) {
  return request.put(`/api/warehouses/${id}`, data)
}

export function deleteWarehouse(id: number) {
  return request.delete(`/api/warehouses/${id}`)
}

// ==================== Warehouse Zone ====================

export function listWarehouseZones(params?: any) {
  return request.get('/api/warehouse-zones', { params })
}

export function getWarehouseZoneById(id: number) {
  return request.get(`/api/warehouse-zones/${id}`)
}

export function createWarehouseZone(data: any) {
  return request.post('/api/warehouse-zones', data)
}

export function updateWarehouseZone(id: number, data: any) {
  return request.put(`/api/warehouse-zones/${id}`, data)
}

export function deleteWarehouseZone(id: number) {
  return request.delete(`/api/warehouse-zones/${id}`)
}

// ==================== Warehouse Location ====================

export function listWarehouseLocations(params?: any) {
  return request.get('/api/warehouse-locations', { params })
}

export function getWarehouseLocationById(id: number) {
  return request.get(`/api/warehouse-locations/${id}`)
}

export function createWarehouseLocation(data: any) {
  return request.post('/api/warehouse-locations', data)
}

export function updateWarehouseLocation(id: number, data: any) {
  return request.put(`/api/warehouse-locations/${id}`, data)
}

export function deleteWarehouseLocation(id: number) {
  return request.delete(`/api/warehouse-locations/${id}`)
}

// ==================== Owner ====================

export function listOwners(params?: any) {
  return request.get('/api/owners', { params })
}

export function getOwnerById(id: number) {
  return request.get(`/api/owners/${id}`)
}

export function createOwner(data: any) {
  return request.post('/api/owners', data)
}

export function updateOwner(id: number, data: any) {
  return request.put(`/api/owners/${id}`, data)
}

export function deleteOwner(id: number) {
  return request.delete(`/api/owners/${id}`)
}

// ==================== Supplier ====================

export function listSuppliers(params?: any) {
  return request.get('/api/suppliers', { params })
}

export function getSupplierById(id: number) {
  return request.get(`/api/suppliers/${id}`)
}

export function createSupplier(data: any) {
  return request.post('/api/suppliers', data)
}

export function updateSupplier(id: number, data: any) {
  return request.put(`/api/suppliers/${id}`, data)
}

export function deleteSupplier(id: number) {
  return request.delete(`/api/suppliers/${id}`)
}

// ==================== Customer ====================

export function listCustomers(params?: any) {
  return request.get('/api/customers', { params })
}

export function getCustomerById(id: number) {
  return request.get(`/api/customers/${id}`)
}

export function createCustomer(data: any) {
  return request.post('/api/customers', data)
}

export function updateCustomer(id: number, data: any) {
  return request.put(`/api/customers/${id}`, data)
}

export function deleteCustomer(id: number) {
  return request.delete(`/api/customers/${id}`)
}

// ==================== SKU ====================

export function listSkus(params?: any) {
  return request.get('/api/skus', { params })
}

export function getSkuById(id: number) {
  return request.get(`/api/skus/${id}`)
}

export function createSku(data: any) {
  return request.post('/api/skus', data)
}

export function updateSku(id: number, data: any) {
  return request.put(`/api/skus/${id}`, data)
}

export function deleteSku(id: number) {
  return request.delete(`/api/skus/${id}`)
}

// Object-style API exports
export const warehouseApi = {
  list: listWarehouses,
  getById: getWarehouseById,
  create: createWarehouse,
  update: updateWarehouse,
  delete: deleteWarehouse,
}

export const zoneApi = {
  list: listWarehouseZones,
  getById: getWarehouseZoneById,
  create: createWarehouseZone,
  update: updateWarehouseZone,
  delete: deleteWarehouseZone,
}

export const locationApi = {
  list: listWarehouseLocations,
  getById: getWarehouseLocationById,
  create: createWarehouseLocation,
  update: updateWarehouseLocation,
  delete: deleteWarehouseLocation,
}

export const ownerApi = {
  list: listOwners,
  getById: getOwnerById,
  create: createOwner,
  update: updateOwner,
  delete: deleteOwner,
}

export const supplierApi = {
  list: listSuppliers,
  getById: getSupplierById,
  create: createSupplier,
  update: updateSupplier,
  delete: deleteSupplier,
}

export const customerApi = {
  list: listCustomers,
  getById: getCustomerById,
  create: createCustomer,
  update: updateCustomer,
  delete: deleteCustomer,
}

export const skuApi = {
  list: listSkus,
  getById: getSkuById,
  create: createSku,
  update: updateSku,
  delete: deleteSku,
}

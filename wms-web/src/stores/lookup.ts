import { defineStore } from 'pinia'
import { ref } from 'vue'
import { warehouseApi, skuApi, supplierApi, customerApi, ownerApi } from '@/api/master'

export const useLookupStore = defineStore('lookup', () => {
  const warehouses = ref<any[]>([])
  const skus = ref<any[]>([])
  const suppliers = ref<any[]>([])
  const customers = ref<any[]>([])
  const owners = ref<any[]>([])

  const loaded = ref<Record<string, boolean>>({})

  async function loadWarehouses() {
    if (loaded.value.warehouses) return
    const res = await warehouseApi.list({ page: 1, size: 1000 })
    warehouses.value = res.data.records
    loaded.value.warehouses = true
  }

  async function loadSkus() {
    if (loaded.value.skus) return
    const res = await skuApi.list({ page: 1, size: 1000 })
    skus.value = res.data.records
    loaded.value.skus = true
  }

  async function loadSuppliers() {
    if (loaded.value.suppliers) return
    const res = await supplierApi.list({ page: 1, size: 1000 })
    suppliers.value = res.data.records
    loaded.value.suppliers = true
  }

  async function loadCustomers() {
    if (loaded.value.customers) return
    const res = await customerApi.list({ page: 1, size: 1000 })
    customers.value = res.data.records
    loaded.value.customers = true
  }

  async function loadOwners() {
    if (loaded.value.owners) return
    const res = await ownerApi.list({ page: 1, size: 1000 })
    owners.value = res.data.records
    loaded.value.owners = true
  }

  function invalidate(entity?: string) {
    if (entity) {
      loaded.value[entity] = false
    } else {
      loaded.value = {}
    }
  }

  function getWarehouseName(id: number) {
    return warehouses.value.find(w => w.id === id)?.warehouseName || ''
  }

  function getWarehouseCode(id: number) {
    return warehouses.value.find(w => w.id === id)?.warehouseCode || ''
  }

  function getSkuName(id: number) {
    return skus.value.find(s => s.id === id)?.skuName || ''
  }

  return {
    warehouses, skus, suppliers, customers, owners,
    loadWarehouses, loadSkus, loadSuppliers, loadCustomers, loadOwners,
    invalidate, getWarehouseName, getWarehouseCode, getSkuName
  }
})

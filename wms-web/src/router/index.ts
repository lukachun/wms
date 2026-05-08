import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台' },
      },
      {
        path: 'warehouses',
        name: 'Warehouse',
        component: () => import('@/views/warehouse/index.vue'),
        meta: { title: '仓库管理' },
      },
      {
        path: 'warehouse-zones',
        name: 'WarehouseZone',
        component: () => import('@/views/warehouseZone/index.vue'),
        meta: { title: '库区管理' },
      },
      {
        path: 'warehouse-locations',
        name: 'WarehouseLocation',
        component: () => import('@/views/warehouseLocation/index.vue'),
        meta: { title: '库位管理' },
      },
      {
        path: 'owners',
        name: 'Owner',
        component: () => import('@/views/owner/index.vue'),
        meta: { title: '货主管理' },
      },
      {
        path: 'suppliers',
        name: 'Supplier',
        component: () => import('@/views/supplier/index.vue'),
        meta: { title: '供应商管理' },
      },
      {
        path: 'customers',
        name: 'Customer',
        component: () => import('@/views/customer/index.vue'),
        meta: { title: '客户管理' },
      },
      {
        path: 'skus',
        name: 'Sku',
        component: () => import('@/views/sku/index.vue'),
        meta: { title: 'SKU管理' },
      },
      {
        path: 'inbound-orders',
        name: 'InboundOrder',
        component: () => import('@/views/inbound/index.vue'),
        meta: { title: '入库单管理' },
      },
      {
        path: 'inbound-orders/:id',
        name: 'InboundOrderDetail',
        component: () => import('@/views/inbound/detail.vue'),
        meta: { title: '入库单详情' },
      },
      {
        path: 'putaway-tasks',
        name: 'PutawayTask',
        component: () => import('@/views/putaway/index.vue'),
        meta: { title: '上架任务' },
      },
      {
        path: 'outbound-orders',
        name: 'OutboundOrder',
        component: () => import('@/views/outbound/index.vue'),
        meta: { title: '出库单管理' },
      },
      {
        path: 'outbound-orders/:id',
        name: 'OutboundOrderDetail',
        component: () => import('@/views/outbound/detail.vue'),
        meta: { title: '出库单详情' },
      },
      {
        path: 'pick-tasks',
        name: 'PickTask',
        component: () => import('@/views/pick/index.vue'),
        meta: { title: '拣货任务' },
      },
      {
        path: 'inventory',
        name: 'Inventory',
        component: () => import('@/views/inventory/index.vue'),
        meta: { title: '库存查询' },
      },
      {
        path: 'inventory/transactions',
        name: 'InventoryTransaction',
        component: () => import('@/views/inventory/transactions.vue'),
        meta: { title: '库存流水' },
      },
      {
        path: 'stocktakes',
        name: 'Stocktake',
        component: () => import('@/views/stocktake/index.vue'),
        meta: { title: '盘点单管理' },
      },
      {
        path: 'stocktakes/:id',
        name: 'StocktakeDetail',
        component: () => import('@/views/stocktake/detail.vue'),
        meta: { title: '盘点单详情' },
      },
    ],
  },
  {
    path: '/pda',
    component: () => import('@/layouts/PdaLayout.vue'),
    children: [
      {
        path: 'receive',
        name: 'PdaReceive',
        component: () => import('@/views/pda/receive.vue'),
        meta: { title: 'PDA收货' },
      },
      {
        path: 'putaway',
        name: 'PdaPutaway',
        component: () => import('@/views/pda/putaway.vue'),
        meta: { title: 'PDA上架' },
      },
      {
        path: 'pick',
        name: 'PdaPick',
        component: () => import('@/views/pda/pick.vue'),
        meta: { title: 'PDA拣货' },
      },
      {
        path: 'stocktake',
        name: 'PdaStocktake',
        component: () => import('@/views/pda/stocktake.vue'),
        meta: { title: 'PDA盘点' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router

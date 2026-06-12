import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { public: true },
  },
  {
    path: '/',
    component: () => import('@/components/layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '老板看板', icon: 'Monitor', permission: 'dashboard:view' },
      },
      {
        path: 'customers',
        name: 'Customers',
        component: () => import('@/views/customer/CustomerView.vue'),
        meta: { title: '客户管理', icon: 'User', permission: 'crm:customer:view' },
      },
      {
        path: 'follow-ups',
        name: 'FollowUps',
        component: () => import('@/views/followUp/FollowUpView.vue'),
        meta: { title: '跟进记录', icon: 'Edit', permission: 'crm:followup:view' },
      },
      {
        path: 'quotations',
        name: 'Quotations',
        component: () => import('@/views/quotation/QuotationView.vue'),
        meta: { title: '报价管理', icon: 'Money', permission: 'crm:quotation:view' },
      },
      {
        path: 'appointments',
        name: 'Appointments',
        component: () => import('@/views/appointment/AppointmentView.vue'),
        meta: { title: '预约管理', icon: 'Calendar', permission: 'crm:appointment:view' },
      },
      {
        path: 'orders',
        name: 'Orders',
        component: () => import('@/views/order/OrderView.vue'),
        meta: { title: '销售订单', icon: 'List', permission: 'sales:order:view' },
      },
      {
        path: 'inventory',
        name: 'Inventory',
        component: () => import('@/views/inventory/InventoryView.vue'),
        meta: { title: '手机库存', icon: 'Iphone', permission: 'inventory:stock:view' },
      },
      {
        path: 'stock-in',
        name: 'StockIn',
        component: () => import('@/views/stockIn/StockInView.vue'),
        meta: { title: '入库管理', icon: 'Download', permission: 'inventory:stockin:view' },
      },
      {
        path: 'stock-out',
        name: 'StockOut',
        component: () => import('@/views/stockOut/StockOutView.vue'),
        meta: { title: '出库管理', icon: 'Upload', permission: 'inventory:stockout:view' },
      },
      {
        path: 'installments',
        name: 'Installments',
        component: () => import('@/views/installment/InstallmentView.vue'),
        meta: { title: '分期管理', icon: 'CreditCard', permission: 'sales:installment:view' },
      },
      {
        path: 'system',
        name: 'System',
        component: () => import('@/views/system/SystemView.vue'),
        meta: { title: '系统管理', icon: 'Setting', permission: 'system:manage' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// Navigation guard: check auth and permissions
router.beforeEach((to, _from, next) => {
  if (to.meta.public) return next()

  const token = localStorage.getItem('access_token')
  if (!token) return next('/login')

  // Check permission if defined
  if (to.meta.permission) {
    const permissions = JSON.parse(localStorage.getItem('permissions') || '[]')
    if (permissions.includes(to.meta.permission as string) || permissions.includes('dashboard:view')) {
      // Allow if has specific permission or is boss (has all via dashboard)
      return next()
    }
    // No permission - redirect to login (user should not be on this route)
    return next('/login')
  }

  next()
})

export default router

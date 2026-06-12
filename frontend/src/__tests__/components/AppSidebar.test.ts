import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'

// Mock Element Plus
vi.mock('element-plus', async () => {
  const actual = await vi.importActual('element-plus')
  return {
    ...actual,
    ElMessageBox: {
      confirm: vi.fn(),
      alert: vi.fn(),
    },
  }
})

// Mock all @element-plus/icons-vue components
vi.mock('@element-plus/icons-vue', () => ({
  SwitchButton: { template: '<span>switch</span>' },
  Monitor: { template: '<span>monitor</span>' },
  User: { template: '<span>user</span>' },
  Edit: { template: '<span>edit</span>' },
  Money: { template: '<span>money</span>' },
  Calendar: { template: '<span>calendar</span>' },
  List: { template: '<span>list</span>' },
  Iphone: { template: '<span>iphone</span>' },
  Download: { template: '<span>download</span>' },
  Upload: { template: '<span>upload</span>' },
  CreditCard: { template: '<span>creditcard</span>' },
  Setting: { template: '<span>setting</span>' },
}))

import { ElMessageBox } from 'element-plus'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import { useAuthStore } from '@/stores/auth'

describe('AppSidebar', () => {
  let router: Router

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())
    vi.clearAllMocks()

    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: { template: '<div>dashboard</div>' } },
        { path: '/customers', component: { template: '<div>customers</div>' } },
        { path: '/follow-ups', component: { template: '<div>follow-ups</div>' } },
        { path: '/quotations', component: { template: '<div>quotations</div>' } },
        { path: '/appointments', component: { template: '<div>appointments</div>' } },
        { path: '/orders', component: { template: '<div>orders</div>' } },
        { path: '/inventory', component: { template: '<div>inventory</div>' } },
        { path: '/stock-in', component: { template: '<div>stock-in</div>' } },
        { path: '/stock-out', component: { template: '<div>stock-out</div>' } },
        { path: '/installments', component: { template: '<div>installments</div>' } },
        { path: '/system', component: { template: '<div>system</div>' } },
        { path: '/login', component: { template: '<div>login</div>' } },
      ],
    })

    router.push('/dashboard')
    await router.isReady()
  })

  function mountSidebar() {
    return mount(AppSidebar, {
      global: {
        plugins: [router],
        stubs: {
          'el-icon': {
            template: '<i><slot /></i>',
          },
        },
      },
    })
  }

  describe('Navigation items', () => {
    it('should render all 11 navigation items when user has all permissions', () => {
      // Set up auth store with all permissions (BOSS-like)
      const store = useAuthStore()
      store.permissions = [
        'dashboard:view', 'crm:customer:view', 'crm:followup:view',
        'crm:quotation:view', 'crm:appointment:view', 'sales:order:view',
        'inventory:stock:view', 'inventory:stockin:view', 'inventory:stockout:view',
        'sales:installment:view', 'system:manage',
      ]

      const wrapper = mountSidebar()
      const navItems = wrapper.findAll('.sidebar-nav .nav-item')
      expect(navItems.length).toBe(11)
    })

    it('should include navigation items with correct titles', () => {
      const store = useAuthStore()
      store.permissions = [
        'dashboard:view', 'crm:customer:view', 'crm:followup:view',
        'crm:quotation:view', 'crm:appointment:view', 'sales:order:view',
        'inventory:stock:view', 'inventory:stockin:view', 'inventory:stockout:view',
        'sales:installment:view', 'system:manage',
      ]

      const wrapper = mountSidebar()
      const items = wrapper.findAll('.sidebar-nav .nav-item')
      const titles = items.map(item => item.attributes('title'))
      expect(titles).toContain('老板看板')
      expect(titles).toContain('客户管理')
      expect(titles).toContain('跟进记录')
      expect(titles).toContain('系统管理')
    })

    it('should only render items the user has permission for', () => {
      const store = useAuthStore()
      store.permissions = ['dashboard:view', 'crm:customer:view']

      const wrapper = mountSidebar()
      const navItems = wrapper.findAll('.sidebar-nav .nav-item')
      // Only dashboard (dashboard:view) and customers (crm:customer:view)
      expect(navItems.length).toBe(2)
      const titles = navItems.map(item => item.attributes('title'))
      expect(titles).toContain('老板看板')
      expect(titles).toContain('客户管理')
    })

    it('should render no nav items when user has no permissions', () => {
      const store = useAuthStore()
      store.permissions = []

      const wrapper = mountSidebar()
      const navItems = wrapper.findAll('.sidebar-nav .nav-item')
      expect(navItems.length).toBe(0)
    })
  })

  describe('Active route highlighting', () => {
    it('should highlight the active route item', () => {
      const store = useAuthStore()
      store.permissions = [
        'dashboard:view', 'crm:customer:view', 'crm:followup:view',
        'crm:quotation:view', 'crm:appointment:view', 'sales:order:view',
        'inventory:stock:view', 'inventory:stockin:view', 'inventory:stockout:view',
        'sales:installment:view', 'system:manage',
      ]

      const wrapper = mountSidebar()
      const activeItem = wrapper.find('.nav-item.active')
      expect(activeItem.exists()).toBe(true)
      expect(activeItem.attributes('title')).toBe('老板看板')
    })
  })

  describe('Navigation', () => {
    it('should navigate when a nav item is clicked', async () => {
      const store = useAuthStore()
      store.permissions = [
        'dashboard:view', 'crm:customer:view', 'crm:followup:view',
        'crm:quotation:view', 'crm:appointment:view', 'sales:order:view',
        'inventory:stock:view', 'inventory:stockin:view', 'inventory:stockout:view',
        'sales:installment:view', 'system:manage',
      ]

      const wrapper = mountSidebar()
      const pushSpy = vi.spyOn(router, 'push')

      const items = wrapper.findAll('.sidebar-nav .nav-item')
      await items[1].trigger('click')

      expect(pushSpy).toHaveBeenCalledWith('/customers')
    })
  })

  describe('Logout', () => {
    it('should render logout button in bottom section', () => {
      const wrapper = mountSidebar()
      const logoutBtn = wrapper.find('.sidebar-bottom .nav-item')
      expect(logoutBtn.exists()).toBe(true)
      expect(logoutBtn.attributes('title')).toBe('退出登录')
    })

    it('should show confirmation dialog when logout is clicked', async () => {
      vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as any)
      const doLogoutSpy = vi.fn().mockResolvedValue(undefined)

      const wrapper = mountSidebar()

      // Get the store and spy on doLogout
      const store = useAuthStore()
      store.doLogout = doLogoutSpy

      const logoutBtn = wrapper.find('.sidebar-bottom .nav-item')
      await logoutBtn.trigger('click')

      // Wait for the async confirmation
      await vi.waitFor(() => {
        expect(ElMessageBox.confirm).toHaveBeenCalledWith(
          '确定要退出登录吗？',
          '提示',
          expect.objectContaining({
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning',
          })
        )
      })

      expect(doLogoutSpy).toHaveBeenCalled()
    })

    it('should not call doLogout when confirmation is cancelled', async () => {
      vi.mocked(ElMessageBox.confirm).mockRejectedValue('cancel')

      const wrapper = mountSidebar()
      const store = useAuthStore()
      const doLogoutSpy = vi.fn().mockResolvedValue(undefined)
      store.doLogout = doLogoutSpy

      const logoutBtn = wrapper.find('.sidebar-bottom .nav-item')
      await logoutBtn.trigger('click')

      // Wait a moment for async handling
      await new Promise(resolve => setTimeout(resolve, 50))

      expect(doLogoutSpy).not.toHaveBeenCalled()
    })
  })
})

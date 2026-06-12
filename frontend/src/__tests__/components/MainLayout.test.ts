import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'

// Mock AppSidebar before importing MainLayout
vi.mock('@/components/layout/AppSidebar.vue', () => ({
  default: { template: '<div class="app-sidebar-mock" />' },
}))

import MainLayout from '@/components/layout/MainLayout.vue'

describe('MainLayout', () => {
  let router: ReturnType<typeof createRouter>

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())

    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: { template: '<div>dashboard</div>' } },
        { path: '/login', component: { template: '<div>login</div>' } },
      ],
    })

    router.push('/dashboard')
    await router.isReady()
  })

  function mountLayout() {
    return mount(MainLayout, {
      global: {
        plugins: [router],
        stubs: {
          RouterView: { template: '<div class="router-view"><slot /></div>' },
        },
      },
    })
  }

  describe('Rendering', () => {
    it('should render the main layout container', () => {
      const wrapper = mountLayout()
      expect(wrapper.find('.main-layout').exists()).toBe(true)
    })

    it('should include the sidebar component', () => {
      const wrapper = mountLayout()
      expect(wrapper.find('.app-sidebar-mock').exists()).toBe(true)
    })

    it('should include the main content area', () => {
      const wrapper = mountLayout()
      expect(wrapper.find('.main-content').exists()).toBe(true)
    })
  })

  describe('User fetch on mount', () => {
    it('should render without errors when no token present', async () => {
      localStorage.clear()
      setActivePinia(createPinia())

      const wrapper = mountLayout()
      await wrapper.vm.$nextTick()

      expect(wrapper.find('.main-layout').exists()).toBe(true)
    })

    it('should render correctly when token exists', async () => {
      localStorage.setItem('access_token', 'test-token')
      setActivePinia(createPinia())

      const wrapper = mountLayout()
      await wrapper.vm.$nextTick()

      expect(wrapper.find('.main-layout').exists()).toBe(true)
    })
  })
})

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'

// Mock echarts entirely with vi.hoisted
const { mockChartInstance, mockEchartsInit } = vi.hoisted(() => {
  const instance = {
    setOption: vi.fn(),
    resize: vi.fn(),
    dispose: vi.fn(),
  }
  const init = vi.fn(() => instance)
  return { mockChartInstance: instance, mockEchartsInit: init }
})

vi.mock('echarts', () => ({
  init: mockEchartsInit,
}))

// Mock dashboard API with vi.hoisted
const { mockDashboardApi } = vi.hoisted(() => ({
  mockDashboardApi: {
    getDashboardSummary: vi.fn(),
    getDashboardTrends: vi.fn(),
    getSalesRanking: vi.fn(),
    getSourceStats: vi.fn(),
    getFunnel: vi.fn(),
  },
}))

vi.mock('@/api/dashboard', () => mockDashboardApi)

import DashboardView from '@/views/dashboard/DashboardView.vue'

describe('DashboardView', () => {
  let router: ReturnType<typeof createRouter>

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())
    vi.clearAllMocks()

    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: { template: '<div>dashboard</div>' } },
      ],
    })

    router.push('/dashboard')
    await router.isReady()

    // Default mock implementations
    mockDashboardApi.getDashboardSummary.mockResolvedValue({
      newCustomers: 10,
      contactedCustomers: 8,
      uncontactedCustomers: 2,
      followUpCustomers: 5,
      appointmentCustomers: 3,
      closedOrders: 4,
      salesAmount: 150000,
    })
    mockDashboardApi.getDashboardTrends.mockResolvedValue([
      { date: '2024-01-01', newCustomers: 5, salesAmount: 50000 },
      { date: '2024-01-02', newCustomers: 3, salesAmount: 30000 },
    ])
    mockDashboardApi.getSalesRanking.mockResolvedValue([
      { userId: 1, orderCount: 10, salesAmount: 50000 },
    ])
    mockDashboardApi.getSourceStats.mockResolvedValue({
      byPlatform: { tiktok: 50, whatsapp: 30 },
    })
    mockDashboardApi.getFunnel.mockResolvedValue([
      { name: 'New', count: 100 },
      { name: 'Contacted', count: 60 },
    ])
  })

  function mountDashboard() {
    return mount(DashboardView, {
      global: {
        plugins: [router],
        stubs: {
          'el-table': { template: '<table class="el-table"><slot /></table>' },
          'el-table-column': { template: '<col />' },
        },
      },
    })
  }

  describe('Rendering', () => {
    it('should render the page container with title', () => {
      const wrapper = mountDashboard()
      expect(wrapper.find('.page-container').exists()).toBe(true)
      expect(wrapper.find('.page-title').text()).toBe('老板看板')
    })

    it('should render 8 KPI cards', () => {
      const wrapper = mountDashboard()
      const kpiCards = wrapper.findAll('.kpi-card')
      expect(kpiCards.length).toBe(8)
    })

    it('should render chart areas', () => {
      const wrapper = mountDashboard()
      const chartAreas = wrapper.findAll('.chart-area')
      expect(chartAreas.length).toBe(3)
    })

    it('should render chart cards with titles', () => {
      const wrapper = mountDashboard()
      const chartCards = wrapper.findAll('.chart-card')
      expect(chartCards.length).toBe(4)

      const titles = chartCards.map(card => card.find('h3').text())
      expect(titles).toContain('近7日趋势')
      expect(titles).toContain('销售漏斗')
      expect(titles).toContain('客户来源分布')
      expect(titles).toContain('本月销售排行')
    })
  })

  describe('Data loading', () => {
    it('should call all dashboard API endpoints on mount', async () => {
      mountDashboard()
      await flushPromises()

      expect(mockDashboardApi.getDashboardSummary).toHaveBeenCalled()
      expect(mockDashboardApi.getDashboardTrends).toHaveBeenCalledWith(7)
      expect(mockDashboardApi.getSalesRanking).toHaveBeenCalledWith(10)
      expect(mockDashboardApi.getSourceStats).toHaveBeenCalled()
      expect(mockDashboardApi.getFunnel).toHaveBeenCalled()
    })

    it('should update KPI cards with summary data', async () => {
      const wrapper = mountDashboard()
      await flushPromises()

      const kpiValues = wrapper.findAll('.kpi-value')
      expect(kpiValues[0].text()).toBe('10') // newCustomers
      expect(kpiValues[1].text()).toBe('8') // contactedCustomers
      expect(kpiValues[6].text()).toBe('4') // closedOrders
    })

    it('should handle API errors gracefully', async () => {
      mockDashboardApi.getDashboardSummary.mockRejectedValue(new Error('Network error'))
      mockDashboardApi.getDashboardTrends.mockRejectedValue(new Error('Network error'))
      mockDashboardApi.getSalesRanking.mockRejectedValue(new Error('Network error'))
      mockDashboardApi.getSourceStats.mockRejectedValue(new Error('Network error'))
      mockDashboardApi.getFunnel.mockRejectedValue(new Error('Network error'))

      const wrapper = mountDashboard()
      await flushPromises()

      expect(wrapper.find('.page-container').exists()).toBe(true)
    })

    it('should call echarts.init for chart rendering', async () => {
      const wrapper = mountDashboard()
      await flushPromises()

      expect(mockEchartsInit).toHaveBeenCalled()
    })
  })
})

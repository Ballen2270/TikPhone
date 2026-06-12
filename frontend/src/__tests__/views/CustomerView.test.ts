import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import CustomerView from '@/views/customer/CustomerView.vue'
import { useCustomerStore } from '@/stores/customer'
import type { Customer, PageResult } from '@/types'

// Mock APIs with vi.hoisted
const { mockCustomerApi, mockRequest } = vi.hoisted(() => ({
  mockCustomerApi: {
    getCustomers: vi.fn(),
    getCustomer: vi.fn(),
    createCustomer: vi.fn(),
    updateCustomer: vi.fn(),
    deleteCustomer: vi.fn(),
    updateCustomerStatus: vi.fn(),
    updateCustomerLevel: vi.fn(),
    assignCustomer: vi.fn(),
    getCustomerPool: vi.fn(),
    reclaimCustomer: vi.fn(),
    getCustomerNeeds: vi.fn(),
    upsertCustomerNeeds: vi.fn(),
  },
  mockRequest: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
}))

vi.mock('@/api/customer', () => mockCustomerApi)
vi.mock('@/api', () => ({ default: mockRequest }))
vi.mock('@/components/common/StatusTag.vue', () => ({
  default: { template: '<span class="status-tag-mock" />' },
}))

vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn(),
  },
}))

const mockCustomer: Customer = {
  id: 1,
  customerNo: 'C001',
  customerName: 'John Doe',
  phone: '1234567890',
  region: 'Lagos',
  avatarColor: '#409EFF',
  sourcePlatform: 'tiktok',
  sourceAccount: '@john',
  sourceVideo: '',
  assignedUserId: 1,
  assignedUserName: 'Sales A',
  orgId: 1,
  customerStatus: 1,
  customerLevel: 'B',
  firstContactTime: '2024-01-01',
  lastContactTime: '2024-01-02',
  nextFollowUpTime: null,
  reminderLevel: 0,
  isInPool: 0,
  reclaimCount: 0,
  remark: null,
}

const mockCustomer2: Customer = {
  ...mockCustomer,
  id: 2,
  customerNo: 'C002',
  customerName: 'Jane Smith',
  phone: '0987654321',
}

const mockPageResult: PageResult<Customer> = {
  records: [mockCustomer, mockCustomer2],
  total: 2,
  current: 1,
  size: 20,
}

describe('CustomerView', () => {
  let router: ReturnType<typeof createRouter>

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())
    vi.clearAllMocks()

    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/customers', component: { template: '<div>customers</div>' } },
      ],
    })

    router.push('/customers')
    await router.isReady()
  })

  function mountCustomerView() {
    return mount(CustomerView, {
      global: {
        plugins: [router],
        stubs: {
          'el-input': { template: '<input class="el-input" />' },
          'el-button': {
            template: '<button class="el-button" @click="$emit(\'click\')"><slot /></button>',
          },
          'el-form': { template: '<form class="el-form"><slot /></form>' },
          'el-form-item': { template: '<div class="el-form-item"><slot /></div>' },
          'el-select': { template: '<select><slot /></select>' },
          'el-option': { template: '<option />' },
          'el-dialog': {
            template: '<div class="el-dialog" v-if="modelValue"><slot /><slot name="footer" /></div>',
            props: ['modelValue'],
          },
          'el-pagination': { template: '<div class="el-pagination" />' },
          'el-tabs': { template: '<div class="el-tabs"><slot /></div>' },
          'el-tab-pane': { template: '<div class="el-tab-pane"><slot /></div>' },
          'el-descriptions': { template: '<div class="el-descriptions"><slot /></div>' },
          'el-descriptions-item': { template: '<div><slot /></div>' },
          'el-tag': { template: '<span class="el-tag"><slot /></span>' },
          'el-empty': { template: '<div class="el-empty" />' },
          'el-dropdown': { template: '<div class="el-dropdown"><slot /><slot name="dropdown" /></div>' },
          'el-dropdown-menu': { template: '<div class="el-dropdown-menu"><slot /></div>' },
          'el-dropdown-item': { template: '<div class="el-dropdown-item"><slot /></div>' },
          'el-icon': { template: '<i><slot /></i>' },
          'el-date-picker': { template: '<input type="date" />' },
        },
      },
    })
  }

  describe('Rendering', () => {
    it('should render the customer page container', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)
      const wrapper = mountCustomerView()
      await flushPromises()
      expect(wrapper.find('.customer-page').exists()).toBe(true)
    })

    it('should render the list panel and detail panel', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)
      const wrapper = mountCustomerView()
      await flushPromises()
      expect(wrapper.find('.customer-list-panel').exists()).toBe(true)
      expect(wrapper.find('.customer-detail-panel').exists()).toBe(true)
    })

    it('should render search input', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)
      const wrapper = mountCustomerView()
      await flushPromises()
      expect(wrapper.find('.list-search').exists()).toBe(true)
    })

    it('should render status filter tabs', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)
      const wrapper = mountCustomerView()
      await flushPromises()
      expect(wrapper.findAll('.filter-tab').length).toBe(7)
    })

    it('should render empty state when no customer is selected', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue({ records: [], total: 0, current: 1, size: 20 })
      const wrapper = mountCustomerView()
      await flushPromises()
      expect(wrapper.find('.empty-state').exists()).toBe(true)
    })
  })

  describe('Data loading', () => {
    it('should call fetchList on mount', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)

      mountCustomerView()
      await flushPromises()

      expect(mockCustomerApi.getCustomers).toHaveBeenCalled()
    })

    it('should render customer cards from store list', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)

      const wrapper = mountCustomerView()
      await flushPromises()

      const cards = wrapper.findAll('.customer-card')
      expect(cards.length).toBe(2)
    })
  })

  describe('Status filter', () => {
    it('should call fetchList again when status tab is clicked', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)

      const wrapper = mountCustomerView()
      await flushPromises()

      const tabs = wrapper.findAll('.filter-tab')
      expect(tabs.length).toBe(7)

      await tabs[1].trigger('click')
      await flushPromises()

      // getCustomers called once on mount, once on filter click
      expect(mockCustomerApi.getCustomers).toHaveBeenCalledTimes(2)
    })
  })

  describe('Add customer dialog', () => {
    it('should set showAddDialog to true when add button is clicked', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)

      const wrapper = mountCustomerView()
      await flushPromises()

      const addBtn = wrapper.findAll('.el-button').find(btn => btn.text().includes('新增客户'))
      if (addBtn) {
        await addBtn.trigger('click')
        expect(wrapper.vm.showAddDialog).toBe(true)
      }
    })
  })

  describe('Select customer', () => {
    it('should show detail panel when a customer is selected', async () => {
      mockCustomerApi.getCustomers.mockResolvedValue(mockPageResult)
      mockCustomerApi.getCustomer.mockResolvedValue(mockCustomer)

      const wrapper = mountCustomerView()
      await flushPromises()

      // Initially empty state
      expect(wrapper.find('.empty-state').exists()).toBe(true)

      // Set current customer directly
      const store = useCustomerStore()
      store.selectCustomer(mockCustomer)
      await wrapper.vm.$nextTick()

      // Now detail header should appear
      expect(wrapper.find('.detail-header').exists()).toBe(true)
    })
  })
})

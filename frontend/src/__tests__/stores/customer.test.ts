import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useCustomerStore } from '@/stores/customer'
import type { Customer, PageResult } from '@/types'

// Mock the customer API module
vi.mock('@/api/customer', () => ({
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
}))

import * as customerApi from '@/api/customer'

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

describe('Customer Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('Initial state', () => {
    it('should have empty list, null current, total 0, loading false', () => {
      const store = useCustomerStore()
      expect(store.list).toEqual([])
      expect(store.current).toBeNull()
      expect(store.total).toBe(0)
      expect(store.loading).toBe(false)
    })
  })

  describe('fetchList', () => {
    it('should update list and total on success', async () => {
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()

      await store.fetchList()

      expect(store.list).toEqual(mockPageResult.records)
      expect(store.total).toBe(2)
      expect(store.loading).toBe(false)
      expect(customerApi.getCustomers).toHaveBeenCalledWith({
        page: 1,
        size: 20,
      })
    })

    it('should pass keyword filter to API', async () => {
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()
      store.filters.keyword = 'John'

      await store.fetchList()

      expect(customerApi.getCustomers).toHaveBeenCalledWith({
        page: 1,
        size: 20,
        keyword: 'John',
      })
    })

    it('should pass status filter to API when set', async () => {
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()
      store.filters.status = 1

      await store.fetchList()

      expect(customerApi.getCustomers).toHaveBeenCalledWith({
        page: 1,
        size: 20,
        status: 1,
      })
    })

    it('should set loading to false even on error', async () => {
      vi.mocked(customerApi.getCustomers).mockRejectedValue(new Error('Network error'))
      const store = useCustomerStore()

      // fetchList re-throws after finally block runs
      await expect(store.fetchList()).rejects.toThrow('Network error')

      expect(store.loading).toBe(false)
    })
  })

  describe('create', () => {
    it('should call createCustomer API then fetchList', async () => {
      vi.mocked(customerApi.createCustomer).mockResolvedValue(mockCustomer)
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()

      const result = await store.create({ customerName: 'John Doe', phone: '123' })

      expect(result).toEqual(mockCustomer)
      expect(customerApi.createCustomer).toHaveBeenCalledWith({ customerName: 'John Doe', phone: '123' })
      expect(customerApi.getCustomers).toHaveBeenCalled()
    })
  })

  describe('update', () => {
    it('should call updateCustomer API and refetch detail if current matches', async () => {
      vi.mocked(customerApi.updateCustomer).mockResolvedValue(mockCustomer)
      vi.mocked(customerApi.getCustomer).mockResolvedValue(mockCustomer)
      const store = useCustomerStore()
      store.current = mockCustomer

      const result = await store.update(1, { customerName: 'Updated' })

      expect(result).toEqual(mockCustomer)
      expect(customerApi.updateCustomer).toHaveBeenCalledWith(1, { customerName: 'Updated' })
      expect(customerApi.getCustomer).toHaveBeenCalledWith(1)
    })

    it('should not refetch detail if current does not match', async () => {
      vi.mocked(customerApi.updateCustomer).mockResolvedValue(mockCustomer)
      const store = useCustomerStore()
      store.current = mockCustomer2

      await store.update(1, { customerName: 'Updated' })

      expect(customerApi.getCustomer).not.toHaveBeenCalled()
    })
  })

  describe('remove', () => {
    it('should clear current if matching and call fetchList', async () => {
      vi.mocked(customerApi.deleteCustomer).mockResolvedValue(undefined)
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()
      store.current = mockCustomer

      await store.remove(1)

      expect(store.current).toBeNull()
      expect(customerApi.deleteCustomer).toHaveBeenCalledWith(1)
      expect(customerApi.getCustomers).toHaveBeenCalled()
    })

    it('should not clear current if id does not match', async () => {
      vi.mocked(customerApi.deleteCustomer).mockResolvedValue(undefined)
      vi.mocked(customerApi.getCustomers).mockResolvedValue(mockPageResult)
      const store = useCustomerStore()
      store.current = mockCustomer2

      await store.remove(1)

      expect(store.current).toEqual(mockCustomer2)
    })
  })

  describe('changeStatus', () => {
    it('should call API and refetch detail if current matches', async () => {
      vi.mocked(customerApi.updateCustomerStatus).mockResolvedValue(undefined)
      vi.mocked(customerApi.getCustomer).mockResolvedValue({ ...mockCustomer, customerStatus: 2 })
      const store = useCustomerStore()
      store.current = mockCustomer

      await store.changeStatus(1, 2)

      expect(customerApi.updateCustomerStatus).toHaveBeenCalledWith(1, 2)
      expect(customerApi.getCustomer).toHaveBeenCalledWith(1)
    })
  })

  describe('changeLevel', () => {
    it('should call API and refetch detail if current matches', async () => {
      vi.mocked(customerApi.updateCustomerLevel).mockResolvedValue(undefined)
      vi.mocked(customerApi.getCustomer).mockResolvedValue({ ...mockCustomer, customerLevel: 'A' })
      const store = useCustomerStore()
      store.current = mockCustomer

      await store.changeLevel(1, 'A')

      expect(customerApi.updateCustomerLevel).toHaveBeenCalledWith(1, 'A')
      expect(customerApi.getCustomer).toHaveBeenCalledWith(1)
    })
  })

  describe('assign', () => {
    it('should call API and refetch detail if current matches', async () => {
      vi.mocked(customerApi.assignCustomer).mockResolvedValue(undefined)
      vi.mocked(customerApi.getCustomer).mockResolvedValue(mockCustomer)
      const store = useCustomerStore()
      store.current = mockCustomer

      await store.assign(1, 5)

      expect(customerApi.assignCustomer).toHaveBeenCalledWith(1, 5)
      expect(customerApi.getCustomer).toHaveBeenCalledWith(1)
    })
  })

  describe('selectCustomer', () => {
    it('should set current to the provided customer', () => {
      const store = useCustomerStore()
      store.selectCustomer(mockCustomer)

      expect(store.current).toEqual(mockCustomer)
    })

    it('should set current to null', () => {
      const store = useCustomerStore()
      store.current = mockCustomer
      store.selectCustomer(null)

      expect(store.current).toBeNull()
    })
  })
})

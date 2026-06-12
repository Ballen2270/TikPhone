import { describe, it, expect, vi, beforeEach } from 'vitest'

const { mockRequest } = vi.hoisted(() => ({
  mockRequest: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
}))

vi.mock('@/api/index', () => ({
  default: mockRequest,
}))

import * as customerApi from '@/api/customer'

describe('Customer API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('getCustomers', () => {
    it('should call GET /customers with params', async () => {
      const mockResult = { records: [], total: 0, current: 1, size: 20 }
      mockRequest.get.mockResolvedValue(mockResult)
      const params = { page: 1, size: 20, keyword: 'test' }

      const result = await customerApi.getCustomers(params)

      expect(mockRequest.get).toHaveBeenCalledWith('/customers', { params })
      expect(result).toEqual(mockResult)
    })
  })

  describe('getCustomer', () => {
    it('should call GET /customers/:id', async () => {
      const mockCustomer = { id: 1, customerName: 'John' }
      mockRequest.get.mockResolvedValue(mockCustomer)

      const result = await customerApi.getCustomer(1)

      expect(mockRequest.get).toHaveBeenCalledWith('/customers/1')
      expect(result).toEqual(mockCustomer)
    })
  })

  describe('createCustomer', () => {
    it('should call POST /customers with data', async () => {
      const data = { customerName: 'John', phone: '123' }
      const mockResult = { id: 1, ...data }
      mockRequest.post.mockResolvedValue(mockResult)

      const result = await customerApi.createCustomer(data)

      expect(mockRequest.post).toHaveBeenCalledWith('/customers', data)
      expect(result).toEqual(mockResult)
    })
  })

  describe('updateCustomer', () => {
    it('should call PUT /customers/:id with data', async () => {
      const data = { customerName: 'Updated' }
      const mockResult = { id: 1, customerName: 'Updated' }
      mockRequest.put.mockResolvedValue(mockResult)

      const result = await customerApi.updateCustomer(1, data)

      expect(mockRequest.put).toHaveBeenCalledWith('/customers/1', data)
      expect(result).toEqual(mockResult)
    })
  })

  describe('deleteCustomer', () => {
    it('should call DELETE /customers/:id', async () => {
      mockRequest.delete.mockResolvedValue(undefined)

      await customerApi.deleteCustomer(1)

      expect(mockRequest.delete).toHaveBeenCalledWith('/customers/1')
    })
  })

  describe('updateCustomerStatus', () => {
    it('should call PUT /customers/:id/status with status param', async () => {
      mockRequest.put.mockResolvedValue(undefined)

      await customerApi.updateCustomerStatus(1, 2)

      expect(mockRequest.put).toHaveBeenCalledWith('/customers/1/status', null, { params: { status: 2 } })
    })
  })

  describe('updateCustomerLevel', () => {
    it('should call PUT /customers/:id/level with level param', async () => {
      mockRequest.put.mockResolvedValue(undefined)

      await customerApi.updateCustomerLevel(1, 'A')

      expect(mockRequest.put).toHaveBeenCalledWith('/customers/1/level', null, { params: { level: 'A' } })
    })
  })

  describe('assignCustomer', () => {
    it('should call PUT /customers/:id/assign with userId param', async () => {
      mockRequest.put.mockResolvedValue(undefined)

      await customerApi.assignCustomer(1, 5)

      expect(mockRequest.put).toHaveBeenCalledWith('/customers/1/assign', null, { params: { userId: 5 } })
    })
  })

  describe('getCustomerPool', () => {
    it('should call GET /customers/pool with params', async () => {
      const mockResult = { records: [], total: 0, current: 1, size: 20 }
      mockRequest.get.mockResolvedValue(mockResult)
      const params = { page: 1, size: 20 }

      const result = await customerApi.getCustomerPool(params)

      expect(mockRequest.get).toHaveBeenCalledWith('/customers/pool', { params })
      expect(result).toEqual(mockResult)
    })
  })

  describe('reclaimCustomer', () => {
    it('should call POST /customers/:id/reclaim', async () => {
      mockRequest.post.mockResolvedValue(undefined)

      await customerApi.reclaimCustomer(1)

      expect(mockRequest.post).toHaveBeenCalledWith('/customers/1/reclaim')
    })
  })

  describe('getCustomerNeeds', () => {
    it('should call GET /customers/:id/needs', async () => {
      const mockNeeds = { id: 1, intendedModel: 'iPhone 15' }
      mockRequest.get.mockResolvedValue(mockNeeds)

      const result = await customerApi.getCustomerNeeds(1)

      expect(mockRequest.get).toHaveBeenCalledWith('/customers/1/needs')
      expect(result).toEqual(mockNeeds)
    })
  })

  describe('upsertCustomerNeeds', () => {
    it('should call PUT /customers/:id/needs with data', async () => {
      const data = { intendedModel: 'iPhone 16' }
      const mockResult = { id: 1, intendedModel: 'iPhone 16' }
      mockRequest.put.mockResolvedValue(mockResult)

      const result = await customerApi.upsertCustomerNeeds(1, data)

      expect(mockRequest.put).toHaveBeenCalledWith('/customers/1/needs', data)
      expect(result).toEqual(mockResult)
    })
  })
})

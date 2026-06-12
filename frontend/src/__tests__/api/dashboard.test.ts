import { describe, it, expect, vi, beforeEach } from 'vitest'

const { mockRequest } = vi.hoisted(() => ({
  mockRequest: {
    get: vi.fn(),
  },
}))

vi.mock('@/api/index', () => ({
  default: mockRequest,
}))

import * as dashboardApi from '@/api/dashboard'

describe('Dashboard API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('getDashboardSummary', () => {
    it('should call GET /dashboard/summary', async () => {
      const mockSummary = { newCustomers: 10, closedOrders: 5 }
      mockRequest.get.mockResolvedValue(mockSummary)

      const result = await dashboardApi.getDashboardSummary()

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/summary')
      expect(result).toEqual(mockSummary)
    })
  })

  describe('getDashboardTrends', () => {
    it('should call GET /dashboard/trends with default days=7', async () => {
      const mockTrends = [{ date: '2024-01-01', newCustomers: 5 }]
      mockRequest.get.mockResolvedValue(mockTrends)

      const result = await dashboardApi.getDashboardTrends()

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/trends', { params: { days: 7 } })
      expect(result).toEqual(mockTrends)
    })

    it('should call GET /dashboard/trends with custom days', async () => {
      mockRequest.get.mockResolvedValue([])

      await dashboardApi.getDashboardTrends(30)

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/trends', { params: { days: 30 } })
    })
  })

  describe('getSalesRanking', () => {
    it('should call GET /dashboard/sales-ranking with default limit=10', async () => {
      const mockRanking = [{ userId: 1, orderCount: 10, salesAmount: 50000 }]
      mockRequest.get.mockResolvedValue(mockRanking)

      const result = await dashboardApi.getSalesRanking()

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/sales-ranking', { params: { limit: 10 } })
      expect(result).toEqual(mockRanking)
    })

    it('should call GET /dashboard/sales-ranking with custom limit', async () => {
      mockRequest.get.mockResolvedValue([])

      await dashboardApi.getSalesRanking(5)

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/sales-ranking', { params: { limit: 5 } })
    })
  })

  describe('getSourceStats', () => {
    it('should call GET /dashboard/source-stats', async () => {
      const mockStats = { byPlatform: { tiktok: 50, whatsapp: 30 } }
      mockRequest.get.mockResolvedValue(mockStats)

      const result = await dashboardApi.getSourceStats()

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/source-stats')
      expect(result).toEqual(mockStats)
    })
  })

  describe('getFunnel', () => {
    it('should call GET /dashboard/funnel', async () => {
      const mockFunnel = [{ name: 'New', count: 100 }, { name: 'Contacted', count: 60 }]
      mockRequest.get.mockResolvedValue(mockFunnel)

      const result = await dashboardApi.getFunnel()

      expect(mockRequest.get).toHaveBeenCalledWith('/dashboard/funnel')
      expect(result).toEqual(mockFunnel)
    })
  })
})

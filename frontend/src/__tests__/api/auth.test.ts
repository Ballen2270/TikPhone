import { describe, it, expect, vi, beforeEach } from 'vitest'

// vi.hoisted ensures these are available when vi.mock factory runs
const { mockRequest } = vi.hoisted(() => ({
  mockRequest: {
    post: vi.fn(),
    get: vi.fn(),
  },
}))

vi.mock('@/api/index', () => ({
  default: mockRequest,
}))

import * as authApi from '@/api/auth'

describe('Auth API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('login', () => {
    it('should call POST /auth/login with username and password', async () => {
      const mockResponse = { accessToken: 'token', refreshToken: 'refresh', expiresIn: 3600, user: {} }
      mockRequest.post.mockResolvedValue(mockResponse)

      const result = await authApi.login('admin', 'password123')

      expect(mockRequest.post).toHaveBeenCalledWith('/auth/login', {
        username: 'admin',
        password: 'password123',
      })
      expect(result).toEqual(mockResponse)
    })
  })

  describe('logout', () => {
    it('should call POST /auth/logout', async () => {
      mockRequest.post.mockResolvedValue(undefined)

      await authApi.logout()

      expect(mockRequest.post).toHaveBeenCalledWith('/auth/logout')
    })
  })

  describe('getCurrentUser', () => {
    it('should call GET /auth/current-user', async () => {
      const mockUser = { id: 1, username: 'admin', permissions: [] }
      mockRequest.get.mockResolvedValue(mockUser)

      const result = await authApi.getCurrentUser()

      expect(mockRequest.get).toHaveBeenCalledWith('/auth/current-user')
      expect(result).toEqual(mockUser)
    })
  })

  describe('refreshToken', () => {
    it('should call POST /auth/refresh with refresh token', async () => {
      const mockResponse = { accessToken: 'new-token', refreshToken: 'new-refresh', expiresIn: 3600, user: {} }
      mockRequest.post.mockResolvedValue(mockResponse)

      const result = await authApi.refreshToken('old-refresh-token')

      expect(mockRequest.post).toHaveBeenCalledWith('/auth/refresh', { refreshToken: 'old-refresh-token' })
      expect(result).toEqual(mockResponse)
    })
  })
})

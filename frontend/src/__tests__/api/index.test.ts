import { describe, it, expect, vi, beforeEach } from 'vitest'

const { mockInstance, mockAxiosPost } = vi.hoisted(() => {
  const instance = {
    interceptors: {
      request: { handlers: [] as any[], use: vi.fn() },
      response: { handlers: [] as any[], use: vi.fn() },
    },
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  }

  instance.interceptors.request.use = vi.fn((onFulfilled, onRejected) => {
    instance.interceptors.request.handlers.push({ onFulfilled, onRejected })
  })
  instance.interceptors.response.use = vi.fn((onFulfilled, onRejected) => {
    instance.interceptors.response.handlers.push({ onFulfilled, onRejected })
  })

  return { mockInstance: instance, mockAxiosPost: vi.fn() }
})

vi.mock('axios', () => ({
  default: {
    create: vi.fn(() => mockInstance),
    post: mockAxiosPost,
  },
}))

vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn(),
  },
}))

const { mockPush } = vi.hoisted(() => ({
  mockPush: vi.fn(),
}))

vi.mock('@/router', () => ({
  default: { push: mockPush },
}))

import instance from '@/api/index'
import { ElMessage } from 'element-plus'

function getRequestInterceptor() {
  const handlers = (instance.interceptors.request as any).handlers
  return handlers[0] as { onFulfilled: Function; onRejected: Function }
}

function getResponseInterceptor() {
  const handlers = (instance.interceptors.response as any).handlers
  return handlers[0] as { onFulfilled: Function; onRejected: Function }
}

describe('Axios Interceptors', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
  })

  describe('Request interceptor', () => {
    it('should attach Bearer token from localStorage when token exists', () => {
      localStorage.setItem('access_token', 'my-jwt-token')
      const { onFulfilled } = getRequestInterceptor()

      const config = { headers: {} }
      const result = onFulfilled(config)

      expect(result.headers.Authorization).toBe('Bearer my-jwt-token')
    })

    it('should not add Authorization header when no token in localStorage', () => {
      const { onFulfilled } = getRequestInterceptor()

      const config = { headers: {} }
      const result = onFulfilled(config)

      expect(result.headers.Authorization).toBeUndefined()
    })

    it('should not add Authorization header when headers object is missing', () => {
      localStorage.setItem('access_token', 'my-jwt-token')
      const { onFulfilled } = getRequestInterceptor()

      const config = {}
      const result = onFulfilled(config)

      expect(result.headers).toBeUndefined()
    })
  })

  describe('Response interceptor - success', () => {
    it('should unwrap response data when code is 200', () => {
      const { onFulfilled } = getResponseInterceptor()

      const response = {
        data: { code: 200, message: 'ok', data: { id: 1, name: 'test' } },
      }

      const result = onFulfilled(response)

      expect(result).toEqual({ id: 1, name: 'test' })
    })

    it('should show error message and reject when code is not 200', async () => {
      const { onFulfilled } = getResponseInterceptor()

      const response = {
        data: { code: 500, message: 'Internal error', data: null },
      }

      await expect(onFulfilled(response)).rejects.toThrow('Internal error')
      expect(ElMessage.error).toHaveBeenCalledWith('Internal error')
    })

    it('should show default error message when message is empty', async () => {
      const { onFulfilled } = getResponseInterceptor()

      const response = {
        data: { code: 400, message: '', data: null },
      }

      await expect(onFulfilled(response)).rejects.toThrow()
      expect(ElMessage.error).toHaveBeenCalledWith('Request failed')
    })
  })

  describe('Response interceptor - error handler', () => {
    it('should handle 401 without refresh token by clearing tokens and redirecting to /login', async () => {
      localStorage.setItem('access_token', 'old-token')
      // No refresh token set
      const { onRejected } = getResponseInterceptor()

      const error = {
        response: { status: 401, data: {} },
        config: { _retry: false, headers: {} },
      }

      await expect(onRejected(error)).rejects.toBeTruthy()
      expect(localStorage.getItem('access_token')).toBeNull()
      expect(localStorage.getItem('refresh_token')).toBeNull()
      expect(mockPush).toHaveBeenCalledWith('/login')
      expect(ElMessage.error).toHaveBeenCalledWith('登录已过期，请重新登录')
    })

    it('should handle 403 by showing permission error', async () => {
      const { onRejected } = getResponseInterceptor()

      const error = {
        response: { status: 403, data: {} },
        config: {},
      }

      await expect(onRejected(error)).rejects.toEqual(error)
      expect(ElMessage.error).toHaveBeenCalledWith('没有权限执行此操作')
    })

    it('should handle network error with server message', async () => {
      const { onRejected } = getResponseInterceptor()

      const error = {
        response: { status: 500, data: { message: 'Server crashed' } },
        config: {},
      }

      await expect(onRejected(error)).rejects.toEqual(error)
      expect(ElMessage.error).toHaveBeenCalledWith('Server crashed')
    })

    it('should handle error with no response using generic network error', async () => {
      const { onRejected } = getResponseInterceptor()

      const error = {
        config: {},
      }

      await expect(onRejected(error)).rejects.toEqual(error)
      expect(ElMessage.error).toHaveBeenCalledWith('网络错误')
    })
  })
})

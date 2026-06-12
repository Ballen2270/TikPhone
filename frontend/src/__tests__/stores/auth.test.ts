import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import type { LoginVO, CurrentUserVO } from '@/types'

// Mock the auth API module
vi.mock('@/api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(),
  refreshToken: vi.fn(),
}))

import * as authApi from '@/api/auth'

const mockLoginVO: LoginVO = {
  accessToken: 'test-access-token',
  refreshToken: 'test-refresh-token',
  expiresIn: 3600,
  user: {
    id: 1,
    username: 'testuser',
    realName: 'Test User',
    phone: '1234567890',
    email: 'test@example.com',
    avatar: '',
    orgId: 1,
    orgName: 'Test Org',
    roleCodes: ['SALES'],
    permissions: ['crm:customer:view', 'crm:customer:edit'],
  },
}

const mockBossUser: CurrentUserVO = {
  id: 2,
  username: 'boss',
  realName: 'Boss User',
  phone: '0987654321',
  email: 'boss@example.com',
  avatar: '',
  orgId: 1,
  orgName: 'Test Org',
  roleCodes: ['BOSS'],
  permissions: [],
}

describe('Auth Store', () => {
  beforeEach(() => {
    localStorage.clear()
    setActivePinia(createPinia())
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('Initial state', () => {
    it('should have empty token and not be logged in when no token in localStorage', () => {
      const store = useAuthStore()
      expect(store.token).toBe('')
      expect(store.refreshTokenVal).toBe('')
      expect(store.isLoggedIn).toBe(false)
      expect(store.user).toBeNull()
      expect(store.permissions).toEqual([])
    })

    it('should load token from localStorage and be logged in', () => {
      localStorage.setItem('access_token', 'stored-token')
      localStorage.setItem('refresh_token', 'stored-refresh')

      // Need a fresh pinia for this to pick up localStorage
      setActivePinia(createPinia())
      const store = useAuthStore()

      expect(store.token).toBe('stored-token')
      expect(store.refreshTokenVal).toBe('stored-refresh')
      expect(store.isLoggedIn).toBe(true)
    })
  })

  describe('isBoss computed', () => {
    it('should return true when roleCodes includes BOSS', () => {
      const store = useAuthStore()
      store.user = mockBossUser
      expect(store.isBoss).toBe(true)
    })

    it('should return false when roleCodes does not include BOSS', () => {
      const store = useAuthStore()
      store.user = mockLoginVO.user
      expect(store.isBoss).toBe(false)
    })

    it('should return false when user is null', () => {
      const store = useAuthStore()
      expect(store.isBoss).toBe(false)
    })
  })

  describe('login', () => {
    it('should set token, user, and permissions on successful login', async () => {
      vi.mocked(authApi.login).mockResolvedValue(mockLoginVO)
      const store = useAuthStore()

      const result = await store.login('testuser', 'password123')

      expect(result).toEqual(mockLoginVO)
      expect(store.token).toBe('test-access-token')
      expect(store.refreshTokenVal).toBe('test-refresh-token')
      expect(store.user).toEqual(mockLoginVO.user)
      expect(store.permissions).toEqual(['crm:customer:view', 'crm:customer:edit'])
      expect(store.isLoggedIn).toBe(true)

      expect(localStorage.getItem('access_token')).toBe('test-access-token')
      expect(localStorage.getItem('refresh_token')).toBe('test-refresh-token')
      expect(localStorage.getItem('permissions')).toBe(JSON.stringify(['crm:customer:view', 'crm:customer:edit']))
    })

    it('should not change state when API throws', async () => {
      vi.mocked(authApi.login).mockRejectedValue(new Error('Invalid credentials'))
      const store = useAuthStore()

      await expect(store.login('testuser', 'wrong')).rejects.toThrow('Invalid credentials')

      expect(store.token).toBe('')
      expect(store.user).toBeNull()
      expect(store.isLoggedIn).toBe(false)
    })
  })

  describe('fetchCurrentUser', () => {
    it('should update user and permissions on success', async () => {
      vi.mocked(authApi.getCurrentUser).mockResolvedValue(mockLoginVO.user)
      const store = useAuthStore()

      await store.fetchCurrentUser()

      expect(store.user).toEqual(mockLoginVO.user)
      expect(store.permissions).toEqual(mockLoginVO.user.permissions)
      expect(localStorage.getItem('permissions')).toBe(JSON.stringify(mockLoginVO.user.permissions))
    })

    it('should call clearAuth when API fails', async () => {
      localStorage.setItem('access_token', 'existing-token')
      setActivePinia(createPinia())
      const store = useAuthStore()

      vi.mocked(authApi.getCurrentUser).mockRejectedValue(new Error('Unauthorized'))

      await store.fetchCurrentUser()

      expect(store.token).toBe('')
      expect(store.user).toBeNull()
      expect(store.permissions).toEqual([])
      expect(localStorage.getItem('access_token')).toBeNull()
    })
  })

  describe('doLogout', () => {
    it('should call clearAuth after successful logout API call', async () => {
      vi.mocked(authApi.logout).mockResolvedValue(undefined)
      // Set up some auth state first
      localStorage.setItem('access_token', 'some-token')
      setActivePinia(createPinia())
      const store = useAuthStore()
      store.user = mockLoginVO.user

      await store.doLogout()

      expect(store.token).toBe('')
      expect(store.user).toBeNull()
      expect(localStorage.getItem('access_token')).toBeNull()
    })

    it('should still call clearAuth even when logout API fails', async () => {
      vi.mocked(authApi.logout).mockRejectedValue(new Error('Network error'))
      localStorage.setItem('access_token', 'some-token')
      setActivePinia(createPinia())
      const store = useAuthStore()

      // doLogout re-throws after finally block runs clearAuth
      await expect(store.doLogout()).rejects.toThrow('Network error')

      expect(store.token).toBe('')
      expect(localStorage.getItem('access_token')).toBeNull()
    })
  })

  describe('clearAuth', () => {
    it('should reset all state and clear localStorage', () => {
      localStorage.setItem('access_token', 'token')
      localStorage.setItem('refresh_token', 'refresh')
      localStorage.setItem('permissions', '["perm1"]')
      setActivePinia(createPinia())

      const store = useAuthStore()
      store.clearAuth()

      expect(store.token).toBe('')
      expect(store.refreshTokenVal).toBe('')
      expect(store.user).toBeNull()
      expect(store.permissions).toEqual([])
      expect(localStorage.getItem('access_token')).toBeNull()
      expect(localStorage.getItem('refresh_token')).toBeNull()
      expect(localStorage.getItem('permissions')).toBeNull()
    })
  })

  describe('hasPermission', () => {
    it('should return true when user has the permission', () => {
      const store = useAuthStore()
      store.permissions = ['crm:customer:view', 'crm:customer:edit']

      expect(store.hasPermission('crm:customer:view')).toBe(true)
    })

    it('should return false when user does not have the permission', () => {
      const store = useAuthStore()
      store.permissions = ['crm:customer:view']

      expect(store.hasPermission('admin:manage')).toBe(false)
    })

    it('should return true for any permission when user is BOSS', () => {
      const store = useAuthStore()
      store.user = mockBossUser
      store.permissions = []

      expect(store.hasPermission('any:permission')).toBe(true)
    })
  })
})

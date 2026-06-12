import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, logout as logoutApi, getCurrentUser } from '@/api/auth'
import type { CurrentUserVO, LoginVO } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem('access_token') || '')
  const refreshTokenVal = ref<string>(localStorage.getItem('refresh_token') || '')
  const user = ref<CurrentUserVO | null>(null)
  const permissions = ref<string[]>([])

  const isLoggedIn = computed(() => !!token.value)
  const isBoss = computed(() => user.value?.roleCodes?.includes('BOSS') ?? false)

  async function login(username: string, password: string): Promise<LoginVO> {
    const result = await loginApi(username, password)
    token.value = result.accessToken
    refreshTokenVal.value = result.refreshToken
    user.value = result.user
    permissions.value = result.user.permissions || []

    localStorage.setItem('access_token', result.accessToken)
    localStorage.setItem('refresh_token', result.refreshToken)
    localStorage.setItem('permissions', JSON.stringify(permissions.value))

    return result
  }

  async function fetchCurrentUser(): Promise<void> {
    try {
      const u = await getCurrentUser()
      user.value = u
      permissions.value = u.permissions || []
      localStorage.setItem('permissions', JSON.stringify(permissions.value))
    } catch {
      // Token invalid, clear and redirect
      clearAuth()
    }
  }

  async function doLogout(): Promise<void> {
    try {
      await logoutApi()
    } finally {
      clearAuth()
    }
  }

  function clearAuth(): void {
    token.value = ''
    refreshTokenVal.value = ''
    user.value = null
    permissions.value = []
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem('permissions')
  }

  function hasPermission(permission: string): boolean {
    return permissions.value.includes(permission) || isBoss.value
  }

  return {
    token, refreshTokenVal, user, permissions,
    isLoggedIn, isBoss,
    login, fetchCurrentUser, doLogout, clearAuth, hasPermission,
  }
})

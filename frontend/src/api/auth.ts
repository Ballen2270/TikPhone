import request from './index'
import type { LoginVO, CurrentUserVO } from '@/types'

export function login(username: string, password: string): Promise<LoginVO> {
  return request.post('/auth/login', { username, password })
}

export function logout(): Promise<void> {
  return request.post('/auth/logout')
}

export function getCurrentUser(): Promise<CurrentUserVO> {
  return request.get('/auth/current-user')
}

export function refreshToken(refreshTokenValue: string): Promise<LoginVO> {
  return request.post('/auth/refresh', { refreshToken: refreshTokenValue })
}

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'

function createTestRouter() {
  const routes = [
    {
      path: '/login',
      name: 'Login',
      component: { template: '<div>login</div>' },
      meta: { public: true },
    },
    {
      path: '/',
      component: { template: '<div><router-view /></div>' },
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: { template: '<div>dashboard</div>' },
          meta: { title: 'Dashboard', permission: 'dashboard:view' },
        },
        {
          path: 'customers',
          name: 'Customers',
          component: { template: '<div>customers</div>' },
          meta: { title: 'Customers', permission: 'crm:customer:view' },
        },
        {
          path: 'system',
          name: 'System',
          component: { template: '<div>system</div>' },
          meta: { title: 'System', permission: 'system:manage' },
        },
      ],
    },
  ]

  const router = createRouter({
    history: createMemoryHistory(),
    routes,
  })

  // Replicate the same guard logic from the actual router
  router.beforeEach((to, _from, next) => {
    if (to.meta.public) return next()

    const token = localStorage.getItem('access_token')
    if (!token) return next('/login')

    if (to.meta.permission) {
      const permissions = JSON.parse(localStorage.getItem('permissions') || '[]')
      if (permissions.includes(to.meta.permission as string) || permissions.includes('dashboard:view')) {
        return next()
      }
      // No permission - redirect to login
      return next('/login')
    }

    next()
  })

  return router
}

describe('Router Navigation Guards', () => {
  let router: Router

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())
    router = createTestRouter()
  })

  describe('Public routes', () => {
    it('should allow access to /login without authentication', async () => {
      await router.push('/login')
      expect(router.currentRoute.value.path).toBe('/login')
      expect(router.currentRoute.value.name).toBe('Login')
    })

    it('should allow access to public route regardless of auth state', async () => {
      localStorage.setItem('access_token', 'some-token')
      await router.push('/login')
      expect(router.currentRoute.value.path).toBe('/login')
    })
  })

  describe('Auth check', () => {
    it('should redirect to /login when no token exists', async () => {
      await router.push('/customers')
      expect(router.currentRoute.value.path).toBe('/login')
    })

    it('should allow access to protected route when token exists and has permission', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify(['crm:customer:view']))

      await router.push('/customers')
      expect(router.currentRoute.value.path).toBe('/customers')
    })

    it('should redirect to login from any protected route without token', async () => {
      await router.push('/dashboard')
      expect(router.currentRoute.value.path).toBe('/login')
    })
  })

  describe('Permission check', () => {
    it('should allow access when user has the required permission', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify(['crm:customer:view']))

      await router.push('/customers')
      expect(router.currentRoute.value.path).toBe('/customers')
    })

    it('should allow access when user has dashboard:view permission (boss bypass)', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify(['dashboard:view']))

      await router.push('/customers')
      expect(router.currentRoute.value.path).toBe('/customers')
    })

    it('should redirect to login when user lacks the required permission', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify([]))

      await router.push('/customers')
      expect(router.currentRoute.value.path).toBe('/login')
    })

    it('should allow access to system route with correct permission', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify(['system:manage']))

      await router.push('/system')
      expect(router.currentRoute.value.path).toBe('/system')
    })

    it('should deny access to system route without system:manage permission', async () => {
      localStorage.setItem('access_token', 'valid-token')
      localStorage.setItem('permissions', JSON.stringify(['crm:customer:view']))

      await router.push('/system')
      expect(router.currentRoute.value.path).toBe('/login')
    })
  })
})

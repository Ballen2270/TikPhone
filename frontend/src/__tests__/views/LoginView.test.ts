import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import LoginView from '@/views/login/LoginView.vue'
import { useAuthStore } from '@/stores/auth'

// Mock element-plus icons
vi.mock('@element-plus/icons-vue', () => ({
  User: { template: '<span>user</span>' },
  Lock: { template: '<span>lock</span>' },
}))

// Mock Element Plus
vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn(),
  },
}))

import { ElMessage } from 'element-plus'

describe('LoginView', () => {
  let router: ReturnType<typeof createRouter>

  beforeEach(async () => {
    localStorage.clear()
    setActivePinia(createPinia())
    vi.clearAllMocks()

    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/login', component: { template: '<div>login</div>' } },
        { path: '/', component: { template: '<div>home</div>' } },
      ],
    })

    router.push('/login')
    await router.isReady()
  })

  function mountLoginView() {
    return mount(LoginView, {
      global: {
        plugins: [router],
        stubs: {
          'el-form': {
            template: '<form class="el-form"><slot /></form>',
            methods: {
              validate: vi.fn().mockResolvedValue(true),
            },
          },
          'el-form-item': { template: '<div class="el-form-item"><slot /></div>' },
          'el-input': { template: '<input class="el-input" />' },
          'el-button': {
            template: '<button class="el-button"><slot /></button>',
          },
        },
      },
    })
  }

  // Helper to access internal component state
  function getVm(wrapper: ReturnType<typeof mountLoginView>) {
    return wrapper.vm as any
  }

  describe('Rendering', () => {
    it('should render the login page container', () => {
      const wrapper = mountLoginView()
      expect(wrapper.find('.login-page').exists()).toBe(true)
    })

    it('should render the login card', () => {
      const wrapper = mountLoginView()
      expect(wrapper.find('.login-card').exists()).toBe(true)
    })

    it('should render the logo and title', () => {
      const wrapper = mountLoginView()
      expect(wrapper.find('.login-header').exists()).toBe(true)
      expect(wrapper.find('h1').text()).toBe('TikPhone CRM')
    })

    it('should render form items', () => {
      const wrapper = mountLoginView()
      const formItems = wrapper.findAll('.el-form-item')
      // username, password, button = 3 form items
      expect(formItems.length).toBeGreaterThanOrEqual(2)
    })

    it('should render the login button', () => {
      const wrapper = mountLoginView()
      const buttons = wrapper.findAll('.el-button')
      expect(buttons.length).toBeGreaterThanOrEqual(1)
    })
  })

  describe('Login flow', () => {
    it('should call auth store login on handleLogin', async () => {
      const mockLogin = vi.fn().mockResolvedValue({
        accessToken: 'token',
        refreshToken: 'refresh',
        expiresIn: 3600,
        user: { id: 1, username: 'admin', permissions: [] },
      })

      const wrapper = mountLoginView()
      const store = useAuthStore()
      store.login = mockLogin

      const vm = getVm(wrapper)
      vm.form.username = 'admin'
      vm.form.password = 'password123'

      await vm.handleLogin()

      expect(mockLogin).toHaveBeenCalledWith('admin', 'password123')
    })

    it('should show success message and redirect on successful login', async () => {
      const mockLogin = vi.fn().mockResolvedValue({
        accessToken: 'token',
        refreshToken: 'refresh',
        expiresIn: 3600,
        user: { id: 1, username: 'admin', permissions: [] },
      })

      const pushSpy = vi.spyOn(router, 'push')

      const wrapper = mountLoginView()
      const store = useAuthStore()
      store.login = mockLogin

      const vm = getVm(wrapper)
      vm.form.username = 'admin'
      vm.form.password = 'password123'

      await vm.handleLogin()

      expect(ElMessage.success).toHaveBeenCalledWith('登录成功')
      expect(pushSpy).toHaveBeenCalledWith('/')
    })

    it('should set loading to false after login attempt', async () => {
      const mockLogin = vi.fn().mockResolvedValue({
        accessToken: 'token',
        refreshToken: 'refresh',
        expiresIn: 3600,
        user: { id: 1, username: 'admin', permissions: [] },
      })

      const wrapper = mountLoginView()
      const store = useAuthStore()
      store.login = mockLogin

      const vm = getVm(wrapper)
      vm.form.username = 'admin'
      vm.form.password = 'password123'

      await vm.handleLogin()

      expect(vm.loading).toBe(false)
    })

    it('should set loading to false even on login failure', async () => {
      const mockLogin = vi.fn().mockRejectedValue(new Error('Invalid credentials'))

      const wrapper = mountLoginView()
      const store = useAuthStore()
      store.login = mockLogin

      const vm = getVm(wrapper)
      vm.form.username = 'admin'
      vm.form.password = 'wrong'

      await vm.handleLogin()

      expect(vm.loading).toBe(false)
    })
  })
})

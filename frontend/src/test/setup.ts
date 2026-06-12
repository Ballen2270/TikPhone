import { vi } from 'vitest'
import { config } from '@vue/test-utils'

// ===== Fix localStorage for vitest v4 + jsdom =====
// vitest v4 wraps localStorage and requires --localstorage-file for persistence.
// For tests, we replace it with a simple in-memory implementation.
class InMemoryLocalStorage {
  private store: Record<string, string> = {}
  getItem(key: string) { return this.store[key] ?? null }
  setItem(key: string, value: string) { this.store[key] = String(value) }
  removeItem(key: string) { delete this.store[key] }
  clear() { this.store = {} }
  get length() { return Object.keys(this.store).length }
  key(index: number) { return Object.keys(this.store)[index] ?? null }
}

// Replace jsdom's localStorage with our in-memory version
vi.stubGlobal('localStorage', new InMemoryLocalStorage())

// ===== Mock Element Plus =====
vi.mock('element-plus', async () => {
  const actual = await vi.importActual('element-plus')
  return {
    ...actual,
    ElMessage: {
      success: vi.fn(),
      error: vi.fn(),
      warning: vi.fn(),
      info: vi.fn()
    },
    ElMessageBox: {
      confirm: vi.fn(),
      alert: vi.fn()
    }
  }
})

// ===== Global stub config for Vue Test Utils =====
config.global.stubs = {
  'el-form': { template: '<form><slot /></form>' },
  'el-form-item': { template: '<div><slot /></div>' },
  'el-input': { template: '<input />' },
  'el-button': { template: '<button><slot /></button>' },
  'el-card': { template: '<div class="el-card"><slot /></div>' },
  'el-table': { template: '<table><slot /></table>' },
  'el-table-column': { template: '<col />' },
  'el-pagination': { template: '<div class="pagination" />' },
  'el-tabs': { template: '<div><slot /></div>' },
  'el-tab-pane': { template: '<div><slot /></div>' },
  'el-descriptions': { template: '<div><slot /></div>' },
  'el-descriptions-item': { template: '<div><slot /></div>' },
  'el-select': { template: '<select><slot /></select>' },
  'el-option': { template: '<option />' },
  'el-dialog': { template: '<div class="el-dialog"><slot /><slot name="footer" /></div>' },
  'el-tag': { template: '<span><slot /></span>' },
  'el-row': { template: '<div><slot /></div>' },
  'el-col': { template: '<div><slot /></div>' },
  'el-statistic': { template: '<div><slot /></div>' },
  'el-empty': { template: '<div class="el-empty" />' },
  'el-badge': { template: '<div><slot /></div>' },
  'el-image': { template: '<img />' },
  'el-dropdown': { template: '<div><slot /><slot name="dropdown" /></div>' },
  'el-dropdown-menu': { template: '<div><slot /></div>' },
  'el-dropdown-item': { template: '<div><slot /></div>' },
  'el-tooltip': { template: '<div><slot /></div>' },
  'el-message-box': { template: '<div />' },
  'el-icon': { template: '<i><slot /></i>' },
  'el-date-picker': { template: '<input type="date" />' },
  RouterLink: { template: '<a><slot /></a>' },
  RouterView: { template: '<div class="router-view"><slot /></div>' }
}

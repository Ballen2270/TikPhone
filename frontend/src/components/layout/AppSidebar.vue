<template>
  <div class="app-sidebar">
    <div class="sidebar-logo">
      <span class="logo-text">📱</span>
    </div>
    <div class="sidebar-nav">
      <div
        v-for="item in navItems"
        :key="item.path"
        class="nav-item"
        :class="{ active: isActive(item.path) }"
        @click="navigate(item.path)"
        :title="item.title"
      >
        <el-icon :size="20">
          <component :is="item.icon" />
        </el-icon>
      </div>
    </div>
    <div class="sidebar-bottom">
      <div class="nav-item" title="退出登录" @click="handleLogout">
        <el-icon :size="20"><SwitchButton /></el-icon>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const allNavItems = [
  { path: '/dashboard', title: '老板看板', icon: 'Monitor', permission: 'dashboard:view' },
  { path: '/customers', title: '客户管理', icon: 'User', permission: 'crm:customer:view' },
  { path: '/follow-ups', title: '跟进记录', icon: 'Edit', permission: 'crm:followup:view' },
  { path: '/quotations', title: '报价管理', icon: 'Money', permission: 'crm:quotation:view' },
  { path: '/appointments', title: '预约管理', icon: 'Calendar', permission: 'crm:appointment:view' },
  { path: '/orders', title: '销售订单', icon: 'List', permission: 'sales:order:view' },
  { path: '/inventory', title: '手机库存', icon: 'Iphone', permission: 'inventory:stock:view' },
  { path: '/stock-in', title: '入库管理', icon: 'Download', permission: 'inventory:stockin:view' },
  { path: '/stock-out', title: '出库管理', icon: 'Upload', permission: 'inventory:stockout:view' },
  { path: '/installments', title: '分期管理', icon: 'CreditCard', permission: 'sales:installment:view' },
  { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:manage' },
]

// Filter nav items by current user's permissions
const navItems = computed(() =>
  allNavItems.filter(item => authStore.hasPermission(item.permission))
)

function isActive(path: string): boolean {
  return route.path === path
}

function navigate(path: string): void {
  router.push(path)
}

async function handleLogout(): Promise<void> {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await authStore.doLogout()
    router.push('/login')
  } catch {
    // Cancelled
  }
}
</script>

<style scoped lang="scss">
.app-sidebar {
  width: 64px;
  height: 100vh;
  background: linear-gradient(180deg, #1e3a5f 0%, #0f2439 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 0;
  flex-shrink: 0;
  user-select: none;
}

.sidebar-logo {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;

  .logo-text {
    font-size: 24px;
  }
}

.sidebar-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  overflow-y: auto;
  width: 100%;
  padding: 0 8px;
}

.nav-item {
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.6);
  transition: all 0.2s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.1);
    color: rgba(255, 255, 255, 0.9);
  }

  &.active {
    background: rgba(255, 255, 255, 0.2);
    color: #ffffff;
  }
}

.sidebar-bottom {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 0 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding-top: 8px;
}
</style>

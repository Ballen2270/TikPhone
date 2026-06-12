<template>
  <div class="customer-page">
    <!-- Left: Customer list panel -->
    <div class="customer-list-panel">
      <div class="list-header">
        <h2>客户通讯录</h2>
        <el-button type="primary" @click="showAddDialog = true">
          <el-icon><Plus /></el-icon> 新增客户
        </el-button>
      </div>

      <!-- Search -->
      <div class="list-search">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索客户姓名或手机号..."
          :prefix-icon="Search"
          clearable
          @input="handleSearch"
        />
      </div>

      <!-- Status filter tabs -->
      <div class="filter-tabs">
        <div
          v-for="tab in statusTabs"
          :key="tab.status"
          class="filter-tab"
          :class="{ active: activeStatus === tab.status }"
          @click="filterByStatus(tab.status)"
        >
          {{ tab.label }}
        </div>
      </div>

      <!-- Customer cards -->
      <div class="customer-cards" v-loading="customerStore.loading">
        <div
          v-for="customer in customerStore.list"
          :key="customer.id"
          class="customer-card"
          :class="{ selected: customerStore.current?.id === customer.id }"
          @click="selectCustomer(customer)"
        >
          <div class="card-avatar" :style="{ backgroundColor: customer.avatarColor || '#409EFF' }">
            {{ customer.customerName?.charAt(0)?.toUpperCase() || '?' }}
          </div>
          <div class="card-info">
            <div class="card-name">{{ customer.customerName }}</div>
            <div class="card-model">{{ customer.need?.intendedModel || '-' }}</div>
            <div class="card-phone">{{ customer.phone }}</div>
          </div>
          <StatusTag :status="customer.customerStatus" />
        </div>
        <el-empty v-if="!customerStore.loading && customerStore.list.length === 0" description="暂无客户" />
      </div>

      <!-- Pagination -->
      <div class="list-pagination" v-if="customerStore.total > 0">
        <el-pagination
          v-model:current-page="customerStore.filters.page"
          :page-size="customerStore.filters.size"
          :total="customerStore.total"
          layout="prev, pager, next"
          small
          @current-change="customerStore.fetchList()"
        />
      </div>
    </div>

    <!-- Right: Customer detail panel -->
    <div class="customer-detail-panel">
      <template v-if="customerStore.current">
        <div class="detail-header">
          <div class="detail-avatar" :style="{ backgroundColor: customerStore.current.avatarColor || '#409EFF' }">
            {{ customerStore.current.customerName?.charAt(0)?.toUpperCase() }}
          </div>
          <div class="detail-title">
            <h3>{{ customerStore.current.customerName }}</h3>
            <StatusTag :status="customerStore.current.customerStatus" />
            <el-tag size="small" :type="levelTagType" style="margin-left: 8px;">
              {{ customerStore.current.customerLevel }}级
            </el-tag>
          </div>
          <div class="detail-actions">
            <el-button size="small" @click="handleEdit">编辑</el-button>
            <el-button size="small" type="primary" @click="showFollowUpDialog = true">添加跟进</el-button>
            <el-dropdown @command="handleAction">
              <el-button size="small">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="status">变更状态</el-dropdown-item>
                  <el-dropdown-item command="level">变更等级</el-dropdown-item>
                  <el-dropdown-item command="assign">分配销售</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <el-tabs v-model="activeTab" class="detail-tabs">
          <el-tab-pane label="基本信息" name="basic">
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="客户编号">{{ customerStore.current.customerNo }}</el-descriptions-item>
              <el-descriptions-item label="电话">{{ customerStore.current.phone }}</el-descriptions-item>
              <el-descriptions-item label="地区">{{ customerStore.current.region || '-' }}</el-descriptions-item>
              <el-descriptions-item label="来源">{{ customerStore.current.sourcePlatform || '-' }}</el-descriptions-item>
              <el-descriptions-item label="来源账号">{{ customerStore.current.sourceAccount || '-' }}</el-descriptions-item>
              <el-descriptions-item label="首次咨询">{{ customerStore.current.firstContactTime || '-' }}</el-descriptions-item>
              <el-descriptions-item label="最后沟通">{{ customerStore.current.lastContactTime || '-' }}</el-descriptions-item>
              <el-descriptions-item label="下次跟进">{{ customerStore.current.nextFollowUpTime || '-' }}</el-descriptions-item>
              <el-descriptions-item label="备注" :span="2">{{ customerStore.current.remark || '-' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>
          <el-tab-pane label="需求信息" name="needs">
            <el-descriptions v-if="customerStore.current.need" :column="2" border size="small">
              <el-descriptions-item label="意向机型">{{ customerStore.current.need.intendedModel || '-' }}</el-descriptions-item>
              <el-descriptions-item label="品牌">{{ customerStore.current.need.intendedBrand || '-' }}</el-descriptions-item>
              <el-descriptions-item label="颜色">{{ customerStore.current.need.color || '-' }}</el-descriptions-item>
              <el-descriptions-item label="容量">{{ customerStore.current.need.storage || '-' }}</el-descriptions-item>
              <el-descriptions-item label="预算">{{ formatBudget(customerStore.current.need) }}</el-descriptions-item>
              <el-descriptions-item label="购买方式">{{ customerStore.current.need.paymentType === 2 ? '分期' : '全款' }}</el-descriptions-item>
              <el-descriptions-item label="首付">{{ customerStore.current.need.downPayment ? '₦' + customerStore.current.need.downPayment : '-' }}</el-descriptions-item>
              <el-descriptions-item label="分期期数">{{ customerStore.current.need.installmentTerms ? customerStore.current.need.installmentTerms + '期' : '-' }}</el-descriptions-item>
              <el-descriptions-item label="旧机置换">{{ customerStore.current.need.hasTradeIn ? '是 - ' + (customerStore.current.need.tradeInModel || '') : '否' }}</el-descriptions-item>
            </el-descriptions>
            <el-empty v-else description="暂无需求信息" />
          </el-tab-pane>
        </el-tabs>
      </template>

      <!-- Empty state -->
      <div v-else class="empty-state">
        <span class="empty-icon">👆</span>
        <p>选择客户开始工作</p>
        <p class="empty-hint">点击左侧客户即可查看详情和操作</p>
      </div>
    </div>

    <!-- Add Customer Dialog -->
    <el-dialog v-model="showAddDialog" title="新增客户" width="600px" destroy-on-close>
      <el-form :model="newCustomer" label-width="80px" size="default">
        <el-form-item label="客户姓名" required>
          <el-input v-model="newCustomer.customerName" placeholder="请输入客户姓名" />
        </el-form-item>
        <el-form-item label="电话号码" required>
          <el-input v-model="newCustomer.phone" placeholder="+234..." />
        </el-form-item>
        <el-form-item label="地区">
          <el-input v-model="newCustomer.region" placeholder="Lagos, Abuja..." />
        </el-form-item>
        <el-form-item label="来源平台">
          <el-select v-model="newCustomer.sourcePlatform" placeholder="选择来源">
            <el-option label="TikTok" value="tiktok" />
            <el-option label="WhatsApp" value="whatsapp" />
            <el-option label="推荐" value="referral" />
            <el-option label="到店" value="walk_in" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源账号">
          <el-input v-model="newCustomer.sourceAccount" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="newCustomer.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleAddCustomer">确定</el-button>
      </template>
    </el-dialog>

    <!-- Follow-up Dialog -->
    <el-dialog v-model="showFollowUpDialog" title="添加跟进记录" width="500px" destroy-on-close>
      <el-form :model="followUp" label-width="80px" size="default">
        <el-form-item label="跟进方式">
          <el-select v-model="followUp.followUpType">
            <el-option label="电话" :value="1" />
            <el-option label="WhatsApp" :value="2" />
            <el-option label="到店" :value="3" />
            <el-option label="上门" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="沟通内容" required>
          <el-input v-model="followUp.content" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="客户反馈">
          <el-input v-model="followUp.customerFeedback" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="下次跟进">
          <el-date-picker v-model="followUp.nextFollowUpTime" type="datetime" placeholder="选择时间" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showFollowUpDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAddFollowUp">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { Search, Plus, ArrowDown } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useCustomerStore } from '@/stores/customer'
import StatusTag from '@/components/common/StatusTag.vue'
import request from '@/api'
import type { Customer } from '@/types'
import { CustomerStatus, CustomerStatusLabel } from '@/types'

const customerStore = useCustomerStore()

const searchKeyword = ref('')
const activeStatus = ref<number | undefined>(undefined)
const activeTab = ref('basic')
const showAddDialog = ref(false)
const showFollowUpDialog = ref(false)
const saving = ref(false)

const newCustomer = ref<Partial<Customer>>({
  customerName: '',
  phone: '',
  region: '',
  sourcePlatform: 'tiktok',
  sourceAccount: '',
  remark: '',
})

const followUp = ref({
  followUpType: 2,
  content: '',
  customerFeedback: '',
  nextFollowUpTime: null as string | null,
})

const statusTabs = [
  { status: undefined, label: '全部' },
  { status: 1, label: '新线索' },
  { status: 2, label: '初步沟通' },
  { status: 3, label: '需求确认' },
  { status: 4, label: '报价中' },
  { status: 8, label: '已成交' },
  { status: 10, label: '流失' },
]

const levelTagType = computed(() => {
  const level = customerStore.current?.customerLevel
  if (level === 'S') return 'danger'
  if (level === 'A') return 'warning'
  if (level === 'B') return 'success'
  if (level === 'X') return 'info'
  return ''
})

function filterByStatus(status: number | undefined): void {
  activeStatus.value = status
  customerStore.filters.status = status
  customerStore.filters.page = 1
  customerStore.fetchList()
}

function handleSearch(): void {
  customerStore.filters.keyword = searchKeyword.value
  customerStore.filters.page = 1
  customerStore.fetchList()
}

function selectCustomer(customer: Customer): void {
  customerStore.selectCustomer(customer)
  customerStore.fetchDetail(customer.id)
}

function formatBudget(need: any): string {
  if (!need?.budgetMin && !need?.budgetMax) return '-'
  const min = need.budgetMin ? '₦' + need.budgetMin : ''
  const max = need.budgetMax ? '₦' + need.budgetMax : ''
  return min && max ? `${min} - ${max}` : min || max
}

async function handleAddCustomer(): Promise<void> {
  if (!newCustomer.value.customerName || !newCustomer.value.phone) {
    ElMessage.warning('请填写客户姓名和电话号码')
    return
  }
  saving.value = true
  try {
    await customerStore.create(newCustomer.value)
    ElMessage.success('客户创建成功')
    showAddDialog.value = false
    newCustomer.value = { customerName: '', phone: '', region: '', sourcePlatform: 'tiktok', sourceAccount: '', remark: '' }
  } finally {
    saving.value = false
  }
}

async function handleAddFollowUp(): Promise<void> {
  if (!followUp.value.content) {
    ElMessage.warning('请填写沟通内容')
    return
  }
  try {
    await request.post('/follow-ups', {
      customerId: customerStore.current!.id,
      ...followUp.value,
    })
    ElMessage.success('跟进记录已添加')
    showFollowUpDialog.value = false
    customerStore.fetchDetail(customerStore.current!.id)
  } catch {
    // handled by interceptor
  }
}

function handleEdit(): void {
  // TODO: open edit dialog
}

function handleAction(command: string): void {
  if (command === 'status') {
    // TODO: status change dialog
  } else if (command === 'level') {
    // TODO: level change dialog
  } else if (command === 'assign') {
    // TODO: assign dialog
  }
}

onMounted(() => {
  customerStore.fetchList()
})
</script>

<style scoped lang="scss">
.customer-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.customer-list-panel {
  width: 380px;
  border-right: 1px solid #e5e7eb;
  display: flex;
  flex-direction: column;
  background: white;

  .list-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 20px;
    border-bottom: 1px solid #f3f4f6;

    h2 {
      font-size: 18px;
      font-weight: 600;
      color: #1a1d2e;
    }
  }

  .list-search {
    padding: 12px 20px;
  }

  .filter-tabs {
    display: flex;
    gap: 0;
    padding: 0 12px;
    border-bottom: 1px solid #f3f4f6;
    overflow-x: auto;

    .filter-tab {
      padding: 8px 14px;
      font-size: 13px;
      color: #6b7280;
      cursor: pointer;
      white-space: nowrap;
      border-bottom: 2px solid transparent;
      transition: all 0.2s;

      &:hover { color: #409eff; }
      &.active {
        color: #409eff;
        border-bottom-color: #409eff;
        font-weight: 500;
      }
    }
  }

  .customer-cards {
    flex: 1;
    overflow-y: auto;
    padding: 8px 12px;
  }

  .customer-card {
    display: flex;
    align-items: center;
    padding: 12px;
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.15s;
    gap: 12px;
    margin-bottom: 4px;

    &:hover { background: #f9fafb; }
    &.selected { background: #eff6ff; border: 1px solid #bfdbfe; }

    .card-avatar {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      color: white;
      font-weight: 600;
      font-size: 16px;
      flex-shrink: 0;
    }

    .card-info {
      flex: 1;
      min-width: 0;

      .card-name {
        font-size: 14px;
        font-weight: 500;
        color: #1a1d2e;
      }
      .card-model {
        font-size: 12px;
        color: #6b7280;
      }
      .card-phone {
        font-size: 12px;
        color: #9ca3af;
      }
    }
  }

  .list-pagination {
    padding: 12px;
    display: flex;
    justify-content: center;
    border-top: 1px solid #f3f4f6;
  }
}

.customer-detail-panel {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  background: #f9fafb;

  .detail-header {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 24px;

    .detail-avatar {
      width: 56px;
      height: 56px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      color: white;
      font-size: 24px;
      font-weight: 700;
      flex-shrink: 0;
    }

    .detail-title {
      flex: 1;
      display: flex;
      align-items: center;
      gap: 8px;

      h3 {
        font-size: 20px;
        font-weight: 600;
        color: #1a1d2e;
      }
    }
  }

  .detail-tabs {
    background: white;
    border-radius: 12px;
    padding: 16px;
  }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #9ca3af;

  .empty-icon {
    font-size: 48px;
    margin-bottom: 16px;
  }

  p {
    font-size: 16px;
    margin-bottom: 4px;
  }

  .empty-hint {
    font-size: 13px;
    color: #d1d5db;
  }
}
</style>

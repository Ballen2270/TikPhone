// ===== Common Types =====

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface PageQuery {
  page: number
  size: number
  keyword?: string
  [key: string]: any
}

// ===== Customer Status Enum =====
export enum CustomerStatus {
  NEW = 1,
  CONTACTED = 2,
  NEED_CONFIRMED = 3,
  QUOTED = 4,
  INSTALLMENT_REVIEW = 5,
  APPOINTMENT = 6,
  VISITED = 7,
  CLOSED = 8,
  NOT_CLOSED = 9,
  LOST = 10,
}

export const CustomerStatusLabel: Record<CustomerStatus, string> = {
  [CustomerStatus.NEW]: '新客户',
  [CustomerStatus.CONTACTED]: '已联系',
  [CustomerStatus.NEED_CONFIRMED]: '需求确认',
  [CustomerStatus.QUOTED]: '已报价',
  [CustomerStatus.INSTALLMENT_REVIEW]: '分期审核中',
  [CustomerStatus.APPOINTMENT]: '预约到店',
  [CustomerStatus.VISITED]: '已到店',
  [CustomerStatus.CLOSED]: '已成交',
  [CustomerStatus.NOT_CLOSED]: '未成交',
  [CustomerStatus.LOST]: '失联',
}

export const CustomerStatusColor: Record<number, { bg: string; text: string }> = {
  [CustomerStatus.NEW]: { bg: '#DBEAFE', text: '#1D4ED8' },
  [CustomerStatus.CONTACTED]: { bg: '#FEF3C7', text: '#D97706' },
  [CustomerStatus.NEED_CONFIRMED]: { bg: '#D1FAE5', text: '#059669' },
  [CustomerStatus.QUOTED]: { bg: '#EDE9FE', text: '#7C3AED' },
  [CustomerStatus.INSTALLMENT_REVIEW]: { bg: '#FEE2E2', text: '#DC2626' },
  [CustomerStatus.APPOINTMENT]: { bg: '#DBEAFE', text: '#2563EB' },
  [CustomerStatus.VISITED]: { bg: '#D1FAE5', text: '#047857' },
  [CustomerStatus.CLOSED]: { bg: '#BBF7D0', text: '#16A34A' },
  [CustomerStatus.NOT_CLOSED]: { bg: '#FEE2E2', text: '#DC2626' },
  [CustomerStatus.LOST]: { bg: '#F3F4F6', text: '#6B7280' },
}

// ===== Customer Level =====
export type CustomerLevel = 'S' | 'A' | 'B' | 'C' | 'D' | 'X'

export const CustomerLevelLabel: Record<CustomerLevel, string> = {
  S: 'S级-今天成交',
  A: 'A级-7天成交',
  B: 'B级-月内成交',
  C: 'C级-长期跟进',
  D: 'D级-低意向',
  X: '黑名单',
}

// ===== Customer =====
export interface Customer {
  id: number
  customerNo: string
  customerName: string
  phone: string
  region: string
  avatarColor: string
  sourcePlatform: string
  sourceAccount: string
  sourceVideo: string
  assignedUserId: number | null
  assignedUserName?: string
  orgId: number | null
  customerStatus: CustomerStatus
  customerLevel: CustomerLevel
  firstContactTime: string
  lastContactTime: string
  nextFollowUpTime: string | null
  reminderLevel: number
  isInPool: number
  reclaimCount: number
  remark: string | null
  need?: CustomerNeed
}

export interface CustomerNeed {
  id?: number
  customerId?: number
  intendedModel: string
  intendedBrand: string
  color: string
  storage: string
  budgetMin: number | null
  budgetMax: number | null
  paymentType: number
  downPayment: number | null
  installmentTerms: number | null
  hasTradeIn: number
  tradeInModel: string
  tradeInValue: number | null
}

// ===== Follow-up =====
export interface FollowUpRecord {
  id: number
  customerId: number
  followUpType: number
  content: string
  customerFeedback: string
  executorId: number
  executorName?: string
  followUpTime: string
  nextFollowUpTime: string | null
}

// ===== Quotation =====
export interface Quotation {
  id: number
  quotationNo: string
  customerId: number
  phoneStockId: number | null
  modelName: string
  quotedPrice: number
  paymentType: number
  validUntil: string
  status: number
  executorId: number
}

// ===== Appointment =====
export interface Appointment {
  id: number
  appointmentNo: string
  customerId: number
  appointmentTime: string
  orgId: number
  appointmentType: number
  receiverId: number | null
  status: number
  remark: string | null
}

// ===== Auth =====
export interface LoginVO {
  accessToken: string
  refreshToken: string
  expiresIn: number
  user: CurrentUserVO
}

export interface CurrentUserVO {
  id: number
  username: string
  realName: string
  phone: string
  email: string
  avatar: string
  orgId: number | null
  orgName: string | null
  roleCodes: string[]
  permissions: string[]
}

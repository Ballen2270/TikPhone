import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Customer, CustomerNeed } from '@/types'
import {
  getCustomers, getCustomer, createCustomer, updateCustomer,
  deleteCustomer, updateCustomerStatus, updateCustomerLevel,
  assignCustomer, getCustomerNeeds, upsertCustomerNeeds,
} from '@/api/customer'

export const useCustomerStore = defineStore('customer', () => {
  const list = ref<Customer[]>([])
  const current = ref<Customer | null>(null)
  const total = ref(0)
  const loading = ref(false)

  // Filter state
  const filters = ref({
    page: 1,
    size: 20,
    keyword: '',
    status: undefined as number | undefined,
    level: undefined as string | undefined,
    sourcePlatform: undefined as string | undefined,
    inPool: undefined as boolean | undefined,
  })

  async function fetchList(): Promise<void> {
    loading.value = true
    try {
      const params: Record<string, any> = {
        page: filters.value.page,
        size: filters.value.size,
      }
      if (filters.value.keyword) params.keyword = filters.value.keyword
      if (filters.value.status !== undefined) params.status = filters.value.status
      if (filters.value.level) params.level = filters.value.level
      if (filters.value.sourcePlatform) params.sourcePlatform = filters.value.sourcePlatform
      if (filters.value.inPool) params.inPool = filters.value.inPool

      const result = await getCustomers(params)
      list.value = result.records
      total.value = result.total
    } finally {
      loading.value = false
    }
  }

  async function fetchDetail(id: number): Promise<void> {
    current.value = await getCustomer(id)
  }

  async function create(data: Partial<Customer>): Promise<Customer> {
    const c = await createCustomer(data)
    await fetchList()
    return c
  }

  async function update(id: number, data: Partial<Customer>): Promise<Customer> {
    const c = await updateCustomer(id, data)
    if (current.value?.id === id) await fetchDetail(id)
    return c
  }

  async function remove(id: number): Promise<void> {
    await deleteCustomer(id)
    if (current.value?.id === id) current.value = null
    await fetchList()
  }

  async function changeStatus(id: number, status: number): Promise<void> {
    await updateCustomerStatus(id, status)
    if (current.value?.id === id) await fetchDetail(id)
  }

  async function changeLevel(id: number, level: string): Promise<void> {
    await updateCustomerLevel(id, level)
    if (current.value?.id === id) await fetchDetail(id)
  }

  async function assign(id: number, userId: number): Promise<void> {
    await assignCustomer(id, userId)
    if (current.value?.id === id) await fetchDetail(id)
  }

  async function saveNeeds(id: number, need: Partial<CustomerNeed>): Promise<void> {
    await upsertCustomerNeeds(id, need)
    if (current.value?.id === id) await fetchDetail(id)
  }

  function selectCustomer(customer: Customer | null): void {
    current.value = customer
  }

  return {
    list, current, total, loading, filters,
    fetchList, fetchDetail, create, update, remove,
    changeStatus, changeLevel, assign, saveNeeds, selectCustomer,
  }
})

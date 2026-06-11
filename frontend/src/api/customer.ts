import request from './index'
import type { Customer, CustomerNeed, PageResult } from '@/types'

export function getCustomers(params: Record<string, any>): Promise<PageResult<Customer>> {
  return request.get('/customers', { params })
}

export function getCustomer(id: number): Promise<Customer> {
  return request.get(`/customers/${id}`)
}

export function createCustomer(data: Partial<Customer>): Promise<Customer> {
  return request.post('/customers', data)
}

export function updateCustomer(id: number, data: Partial<Customer>): Promise<Customer> {
  return request.put(`/customers/${id}`, data)
}

export function deleteCustomer(id: number): Promise<void> {
  return request.delete(`/customers/${id}`)
}

export function updateCustomerStatus(id: number, status: number): Promise<void> {
  return request.put(`/customers/${id}/status`, null, { params: { status } })
}

export function updateCustomerLevel(id: number, level: string): Promise<void> {
  return request.put(`/customers/${id}/level`, null, { params: { level } })
}

export function assignCustomer(id: number, userId: number): Promise<void> {
  return request.put(`/customers/${id}/assign`, null, { params: { userId } })
}

export function getCustomerPool(params: Record<string, any>): Promise<PageResult<Customer>> {
  return request.get('/customers/pool', { params })
}

export function reclaimCustomer(id: number): Promise<void> {
  return request.post(`/customers/${id}/reclaim`)
}

export function getCustomerNeeds(id: number): Promise<CustomerNeed> {
  return request.get(`/customers/${id}/needs`)
}

export function upsertCustomerNeeds(id: number, data: Partial<CustomerNeed>): Promise<CustomerNeed> {
  return request.put(`/customers/${id}/needs`, data)
}

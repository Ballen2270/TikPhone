import request from './index'

export function getDashboardSummary(): Promise<any> {
  return request.get('/dashboard/summary')
}

export function getDashboardTrends(days = 7): Promise<any[]> {
  return request.get('/dashboard/trends', { params: { days } })
}

export function getSalesRanking(limit = 10): Promise<any[]> {
  return request.get('/dashboard/sales-ranking', { params: { limit } })
}

export function getSourceStats(): Promise<any> {
  return request.get('/dashboard/source-stats')
}

export function getFunnel(): Promise<any[]> {
  return request.get('/dashboard/funnel')
}

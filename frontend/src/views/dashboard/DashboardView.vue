<template>
  <div class="page-container">
    <h2 class="page-title">老板看板</h2>

    <!-- KPI Cards -->
    <div class="kpi-grid">
      <div v-for="kpi in kpiCards" :key="kpi.label" class="kpi-card" :style="{ borderLeft: `4px solid ${kpi.color}` }">
        <div class="kpi-value">{{ kpi.value }}</div>
        <div class="kpi-label">{{ kpi.label }}</div>
      </div>
    </div>

    <!-- Charts Row -->
    <div class="charts-row">
      <div class="chart-card">
        <h3>近7日趋势</h3>
        <div ref="trendChartRef" class="chart-area"></div>
      </div>
      <div class="chart-card">
        <h3>销售漏斗</h3>
        <div ref="funnelChartRef" class="chart-area"></div>
      </div>
    </div>

    <div class="charts-row">
      <div class="chart-card">
        <h3>客户来源分布</h3>
        <div ref="sourceChartRef" class="chart-area"></div>
      </div>
      <div class="chart-card">
        <h3>本月销售排行</h3>
        <el-table :data="salesRanking" size="small" stripe>
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="userId" label="销售ID" />
          <el-table-column prop="orderCount" label="订单数" />
          <el-table-column prop="salesAmount" label="销售额">
            <template #default="{ row }">₦{{ row.salesAmount?.toLocaleString() || 0 }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getDashboardSummary, getDashboardTrends, getSalesRanking, getSourceStats, getFunnel } from '@/api/dashboard'

const kpiCards = ref([
  { label: '今日新增客户', value: 0, color: '#409EFF' },
  { label: '今日已联系', value: 0, color: '#67C23A' },
  { label: '今日未联系', value: 0, color: '#E6A23C' },
  { label: '今日回访客户', value: 0, color: '#909399' },
  { label: '今日预约到店', value: 0, color: '#409EFF' },
  { label: '今日到店', value: 0, color: '#67C23A' },
  { label: '今日成交订单', value: 0, color: '#F56C6C' },
  { label: '今日销售额', value: '₦0', color: '#E6A23C' },
])

const salesRanking = ref<any[]>([])

const trendChartRef = ref<HTMLElement>()
const funnelChartRef = ref<HTMLElement>()
const sourceChartRef = ref<HTMLElement>()

let trendChart: echarts.ECharts | null = null
let funnelChart: echarts.ECharts | null = null
let sourceChart: echarts.ECharts | null = null

async function loadData() {
  try {
    const [summary, trends, ranking, source, funnel] = await Promise.all([
      getDashboardSummary(),
      getDashboardTrends(7),
      getSalesRanking(10),
      getSourceStats(),
      getFunnel(),
    ])

    // Update KPI cards
    if (summary) {
      kpiCards.value[0].value = summary.newCustomers || 0
      kpiCards.value[1].value = summary.contactedCustomers || 0
      kpiCards.value[2].value = summary.uncontactedCustomers || 0
      kpiCards.value[3].value = summary.followUpCustomers || 0
      kpiCards.value[4].value = summary.appointmentCustomers || 0
      kpiCards.value[5].value = summary.appointmentCustomers || 0
      kpiCards.value[6].value = summary.closedOrders || 0
      kpiCards.value[7].value = '₦' + (summary.salesAmount?.toLocaleString() || 0)
    }

    salesRanking.value = ranking || []

    // Render charts after DOM update
    await nextTick()
    renderTrendChart(trends || [])
    renderFunnelChart(funnel || [])
    renderSourceChart(source?.byPlatform || {})
  } catch (e) {
    // Data not available yet (backend not running)
  }
}

function renderTrendChart(trends: any[]) {
  if (!trendChartRef.value) return
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: trends.map(t => t.date?.slice(5)) },
    yAxis: [
      { type: 'value', name: '客户数' },
      { type: 'value', name: '销售额(₦)' },
    ],
    series: [
      { name: '新增客户', type: 'bar', data: trends.map(t => t.newCustomers), itemStyle: { color: '#409EFF' } },
      { name: '销售额', type: 'line', yAxisIndex: 1, data: trends.map(t => t.salesAmount), itemStyle: { color: '#E6A23C' } },
    ],
  })
}

function renderFunnelChart(funnel: any[]) {
  if (!funnelChartRef.value) return
  funnelChart = echarts.init(funnelChartRef.value)
  funnelChart.setOption({
    tooltip: { trigger: 'item' },
    series: [{
      type: 'funnel',
      left: '10%', right: '10%', top: 10, bottom: 10,
      data: funnel.map(f => ({ name: f.name, value: f.count })),
      label: { position: 'inside' },
      itemStyle: { borderWidth: 0 },
    }],
  })
}

function renderSourceChart(source: Record<string, number>) {
  if (!sourceChartRef.value) return
  sourceChart = echarts.init(sourceChartRef.value)
  const data = Object.entries(source).map(([name, value]) => ({ name, value }))
  sourceChart.setOption({
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie', radius: ['40%', '70%'],
      data,
      label: { formatter: '{b}: {c}' },
    }],
  })
}

function handleResize() {
  trendChart?.resize()
  funnelChart?.resize()
  sourceChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  funnelChart?.dispose()
  sourceChart?.dispose()
})
</script>

<style scoped lang="scss">
.page-container { padding: 24px; overflow-y: auto; height: 100vh; }
.page-title { font-size: 20px; font-weight: 600; margin-bottom: 20px; }

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.kpi-card {
  background: white;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  box-shadow: 0 1px 3px rgba(0,0,0,0.06);
  .kpi-value { font-size: 28px; font-weight: 700; color: #1a1d2e; }
  .kpi-label { font-size: 13px; color: #6b7280; margin-top: 4px; }
}

.charts-row {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.chart-card {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.06);

  h3 { font-size: 15px; font-weight: 600; margin-bottom: 12px; color: #374151; }
}

.chart-area {
  width: 100%;
  height: 300px;
}
</style>

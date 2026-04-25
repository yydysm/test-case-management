<template>
  <div class="report-view">
    <div class="page-header">
      <h2>统计报表</h2>
      <p class="text-muted">基于当前全量数据的统计分析</p>
    </div>

    <!-- 筛选 -->
    <div class="page-card" style="margin-bottom:16px">
      <el-form inline>
        <el-form-item label="项目">
          <el-select v-model="selectedProject" placeholder="全部项目" clearable filterable style="width:200px" @change="loadAll">
            <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="loadAll">刷新数据</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="metric-grid">
      <div v-for="item in metrics" :key="item.label" class="metric-card page-card">
        <div class="metric-label">{{ item.label }}</div>
        <div class="metric-value">{{ item.value }}</div>
        <div class="metric-desc">{{ item.desc }}</div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="page-card chart-card">
        <h4 class="chart-title">用例执行状态</h4>
        <v-chart class="chart-view" :option="caseStatusOption" autoresize />
      </div>

      <div class="page-card chart-card">
        <h4 class="chart-title">用例优先级结构</h4>
        <v-chart class="chart-view" :option="casePriorityOption" autoresize />
      </div>

      <div class="page-card chart-card">
        <h4 class="chart-title">缺陷处理状态</h4>
        <v-chart class="chart-view" :option="defectStatusOption" autoresize />
      </div>

      <div class="page-card chart-card">
        <h4 class="chart-title">缺陷严重度风险</h4>
        <v-chart class="chart-view" :option="defectSeverityOption" autoresize />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, BarChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { getProjectListApi } from '@/api/project'
import { getDefectListApi } from '@/api/defect'
import { getTestCaseListApi } from '@/api/testcase'

// 注册 ECharts 组件
use([CanvasRenderer, PieChart, BarChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent])

const loading = ref(false)
const selectedProject = ref(null)
const projectOptions  = ref([])

// 数据
const cases   = ref([])
const defects = ref([])
const isDarkTheme = ref(document.documentElement.getAttribute('data-theme') === 'dark')
let themeObserver = null

async function loadAll() {
  loading.value = true
  try {
    const params = selectedProject.value ? { projectId: selectedProject.value, current: 1, size: 9999 } : { current: 1, size: 9999 }
    const [caseRes, defectRes] = await Promise.all([
      getTestCaseListApi(params),
      getDefectListApi(params),
    ])
    cases.value   = caseRes.records   || []
    defects.value = defectRes.records || []
  } finally {
    loading.value = false
  }
}

// ---- 图表配置 ----
const chartTextColor = computed(() => isDarkTheme.value ? '#a8b3c5' : '#667085')
const chartLabelColor = computed(() => isDarkTheme.value ? '#d7deea' : '#344054')
const emptyColor = computed(() => isDarkTheme.value ? '#2b3747' : '#e2e8f0')

const metrics = computed(() => {
  const totalCases = cases.value.length
  const passedCases = cases.value.filter(item => item.status === 3).length
  const totalDefects = defects.value.length
  const openDefects = defects.value.filter(item => [1, 2, 6].includes(item.status)).length
  const severeDefects = defects.value.filter(item => item.severity >= 3).length
  return [
    { label: '用例总数', value: totalCases, desc: '当前筛选范围内的全部测试用例' },
    { label: '已通过用例', value: passedCases, desc: '状态为已通过的用例数量' },
    { label: '缺陷总数', value: totalDefects, desc: '当前项目下累计记录的缺陷' },
    { label: '未关闭缺陷', value: openDefects, desc: '新建、处理中或重新打开的缺陷' },
    { label: '高严重度缺陷', value: severeDefects, desc: '严重或致命等级的缺陷数量' },
  ]
})

function makePie(seriesData) {
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: {
      bottom: 0,
      type: 'scroll',
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 12,
      icon: 'roundRect',
      textStyle: { color: chartTextColor.value, fontSize: 12 },
      pageIconColor: chartTextColor.value,
      pageIconInactiveColor: isDarkTheme.value ? '#4b5563' : '#cbd5e1',
      pageTextStyle: { color: chartTextColor.value },
    },
    series: [{
      type: 'pie',
      radius: ['42%', '64%'],
      center: ['50%', '44%'],
      data: seriesData,
      label: { show: true, formatter: '{b}\n{c}', color: chartLabelColor.value, fontSize: 12 },
      labelLine: { lineStyle: { color: chartTextColor.value } },
    }],
  }
}

const makeEmptyData = () => [{ name: '暂无数据', value: 1, itemStyle: { color: emptyColor.value } }]

const caseStatusOption = computed(() => {
  const map = { 1: '草稿', 2: '待评审', 3: '已通过', 4: '已废弃' }
  const colors = { 1: '#94a3b8', 2: '#f59e0b', 3: '#22c55e', 4: '#ef4444' }
  const counts = {}
  cases.value.forEach(c => { counts[c.status] = (counts[c.status] || 0) + 1 })
  const data = Object.entries(counts).map(([k, v]) => ({
    name: map[k] || k, value: v, itemStyle: { color: colors[k] }
  }))
  return makePie(data.length ? data : makeEmptyData())
})

const casePriorityOption = computed(() => {
  const map = { 1: '低', 2: '中', 3: '高', 4: '紧急' }
  const colors = { 1: '#94a3b8', 2: '#3b82f6', 3: '#f59e0b', 4: '#ef4444' }
  const counts = {}
  cases.value.forEach(c => { counts[c.priority] = (counts[c.priority] || 0) + 1 })
  const data = Object.entries(counts).map(([k, v]) => ({
    name: map[k] || k, value: v, itemStyle: { color: colors[k] }
  }))
  return makePie(data.length ? data : makeEmptyData())
})

const defectStatusOption = computed(() => {
  const map = { 1: '新建', 2: '处理中', 3: '已修复', 4: '已关闭', 5: '已拒绝', 6: '重新打开' }
  const colors = { 1: '#ef4444', 2: '#f59e0b', 3: '#22c55e', 4: '#94a3b8', 5: '#64748b', 6: '#f97316' }
  const counts = {}
  defects.value.forEach(d => { counts[d.status] = (counts[d.status] || 0) + 1 })
  const data = Object.entries(counts).map(([k, v]) => ({
    name: map[k] || k, value: v, itemStyle: { color: colors[k] }
  }))
  return makePie(data.length ? data : makeEmptyData())
})

const defectSeverityOption = computed(() => {
  const map = { 1: '轻微', 2: '一般', 3: '严重', 4: '致命' }
  const colors = { 1: '#94a3b8', 2: '#3b82f6', 3: '#f59e0b', 4: '#ef4444' }
  const counts = {}
  defects.value.forEach(d => { counts[d.severity] = (counts[d.severity] || 0) + 1 })
  const data = Object.entries(counts).map(([k, v]) => ({
    name: map[k] || k, value: v, itemStyle: { color: colors[k] }
  }))
  return makePie(data.length ? data : makeEmptyData())
})

onMounted(async () => {
  themeObserver = new MutationObserver(() => {
    isDarkTheme.value = document.documentElement.getAttribute('data-theme') === 'dark'
  })
  themeObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] })
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
  await loadAll()
})

onUnmounted(() => {
  themeObserver?.disconnect()
})
</script>

<style lang="scss" scoped>
.report-view {
  min-height: 100%;
  .page-header { margin-bottom: 18px; }
  .metric-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
    gap: 14px;
    margin-bottom: 14px;
    align-items: stretch;
  }
  /* 修复指标卡片垂直对齐：使用 flex 布局，保证数字和标签位置固定 */
  .metric-card {
    height: 112px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    background: var(--bg-panel-soft);
    padding: 12px 14px;
    .metric-label {
      color: var(--text-muted);
      font-size: 13px;
      font-weight: 560;
      line-height: 18px;
    }
    .metric-value {
      color: var(--text-strong);
      font-size: 28px;
      font-weight: 730;
      line-height: 32px;
      letter-spacing: -.03em;
    }
    .metric-desc {
      color: var(--text-subtle);
      font-size: 12px;
      line-height: 1.45;
      min-height: 36px; /* 固定描述区域最小高度，防止行数不同影响上面元素对齐 */
    }
  }
  .chart-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
    align-items: stretch;
  }
  /* 修复图表卡片垂直对齐：统一标题区域高度，图表弹性填充 */
  .chart-card {
    height: 342px;
    display: flex;
    flex-direction: column;
    background: var(--bg-panel-soft);
    padding: 14px;
    .chart-title {
      flex-shrink: 0;
      font-size: 15px;
      font-weight: 650;
      color: var(--text-strong);
      margin: 0 0 10px 0;
      line-height: 1.4;
      min-height: 42px; /* 强制两行高度，避免换行导致标题区域高度变化 */
    }
    .chart-view {
      flex: 1;
      width: 100%;
      min-height: 0; /* 防止 flex 溢出 */
    }
  }
  @media (max-width: 1100px) {
    .chart-grid {
      grid-template-columns: 1fr;
    }
  }
}
</style>

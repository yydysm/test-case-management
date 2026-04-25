<template>
  <div class="dashboard">
    <div class="page-header">
      <h2>工作台</h2>
      <p class="text-muted">欢迎回来，{{ userStore.realName || userStore.username }}</p>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-grid">
      <div v-for="stat in stats" :key="stat.label" class="stat-card">
        <div class="stat-icon" :style="{ background: stat.color }">
          <el-icon :size="22"><component :is="stat.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ stat.value }}</span>
          <span class="stat-label">{{ stat.label }}</span>
        </div>
      </div>
    </div>

    <!-- 最近缺陷 -->
    <div class="page-card" style="margin-top:24px">
      <div class="flex-between" style="margin-bottom:16px">
        <h3 style="margin:0;font-size:15px;font-weight:600">最近缺陷</h3>
        <el-button link type="primary" @click="$router.push('/defects')">查看全部</el-button>
      </div>
      <el-table :data="recentDefects" size="small">
        <el-table-column prop="defectNo" label="编号" width="100" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="严重度" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="severityType(row.severity)" size="small">{{ severityLabel(row.severity) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="defectStatusType(row.status)" size="small">{{ defectStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="160" />
      </el-table>
      <el-empty v-if="!recentDefects.length" description="暂无缺陷记录" :image-size="60" />
    </div>

    <!-- 最近用例 -->
    <div class="page-card" style="margin-top:16px">
      <div class="flex-between" style="margin-bottom:16px">
        <h3 style="margin:0;font-size:15px;font-weight:600">最近用例</h3>
        <el-button link type="primary" @click="$router.push('/test-cases')">查看全部</el-button>
      </div>
      <el-table :data="recentCases" size="small">
        <el-table-column prop="caseNo" label="编号" width="100" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="优先级" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="caseStatusType(row.status)" size="small">{{ caseStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="160" />
      </el-table>
      <el-empty v-if="!recentCases.length" description="暂无用例记录" :image-size="60" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Folder, Document, WarningFilled, CircleCheck } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { getProjectListApi } from '@/api/project'
import { getDefectListApi } from '@/api/defect'
import { getTestCaseListApi } from '@/api/testcase'

const userStore = useUserStore()

const stats = ref([
  { label: '进行中项目', value: '—', icon: Folder,       color: '#e8effe' },
  { label: '测试用例',   value: '—', icon: Document,     color: '#fef3c7' },
  { label: '未关闭缺陷', value: '—', icon: WarningFilled, color: '#fee2e2' },
  { label: '已通过用例', value: '—', icon: CircleCheck,  color: '#dcfce7' },
])

const recentDefects = ref([])
const recentCases   = ref([])

async function loadStats() {
  try {
    const [projects, cases, defects, passedCases] = await Promise.all([
      getProjectListApi({ current: 1, size: 1000 }),
      getTestCaseListApi({ current: 1, size: 1000 }),
      getDefectListApi({ current: 1, size: 1000 }),
      getTestCaseListApi({ current: 1, size: 1000, status: 3 }),
    ])
    const activeProjects = (projects.records || []).filter(p => p.status === 1)
    const openDefects    = (defects.records  || []).filter(d => [1,2,6].includes(d.status))
    stats.value[0].value = activeProjects.length
    stats.value[1].value = cases.total   || 0
    stats.value[2].value = openDefects.length
    stats.value[3].value = passedCases.total || 0

    // 最近 5 条
    recentDefects.value = (defects.records || []).slice(0, 5)
    recentCases.value   = (cases.records   || []).slice(0, 5)
  } catch (_) {}
}

// ---- 标签映射 ----
const severityLabel     = (v) => ({ 1:'轻微', 2:'一般', 3:'严重', 4:'致命' })[v] ?? v
const severityType      = (v) => ({ 1:'info', 2:'', 3:'warning', 4:'danger' })[v] ?? ''
const defectStatusLabel = (v) => ({ 1:'新建', 2:'处理中', 3:'已修复', 4:'已关闭', 5:'已拒绝', 6:'重新打开' })[v] ?? v
const defectStatusType  = (v) => ({ 1:'danger', 2:'warning', 3:'success', 4:'info', 5:'info', 6:'danger' })[v] ?? ''
const priorityLabel     = (v) => ({ 1:'低', 2:'中', 3:'高', 4:'紧急' })[v] ?? v
const priorityType      = (v) => ({ 1:'info', 2:'', 3:'warning', 4:'danger' })[v] ?? ''
const caseStatusLabel   = (v) => ({ 1:'草稿', 2:'待评审', 3:'已通过', 4:'已废弃' })[v] ?? v
const caseStatusType    = (v) => ({ 1:'info', 2:'warning', 3:'success', 4:'danger' })[v] ?? ''

onMounted(loadStats)
</script>

<style lang="scss" scoped>
.dashboard {
  .page-header {
    margin-bottom: 18px;
  }
  .stat-grid {
    display: grid;
    grid-template-columns: 1.08fr 1fr 1fr 1.08fr;
    gap: 14px;
    align-items: stretch;
  }
  .stat-card {
    background: var(--bg-panel);
    border: 1px solid var(--border-soft);
    border-radius: 16px;
    padding: 18px;
    display: flex;
    align-items: center;
    gap: 14px;
    box-shadow: var(--shadow-card);
    min-height: 94px;
    &:nth-child(2) { margin-top: 10px; }
    &:nth-child(3) { margin-top: 4px; }
    .stat-icon {
      width: 44px; height: 44px;
      border-radius: 12px;
      display: flex; align-items: center; justify-content: center;
      flex-shrink: 0; color: var(--color-primary);
    }
    .stat-info {
      display: flex; flex-direction: column;
      .stat-value { font-size: 28px; font-weight: 720; color: var(--text-strong); line-height: 1; letter-spacing: -.03em; }
      .stat-label { font-size: 13px; color: var(--text-muted); margin-top: 7px; }
    }
  }
  @media (max-width: 1100px) {
    .stat-grid { grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); }
    .stat-card:nth-child(2), .stat-card:nth-child(3) { margin-top: 0; }
  }
}
</style>

<template>
  <div class="requirement-detail" v-loading="loading">
    <div class="head" v-if="requirement">
      <div>
        <h3>{{ requirement.title }}</h3>
        <div class="meta">
          {{ requirement.reqKey }} · {{ statusLabel(requirement.status) }} · {{ priorityLabel(requirement.priority) }}
        </div>
      </div>
      <el-button @click="goBack">返回</el-button>
    </div>

    <el-alert
      v-if="summary"
      :title="riskTips.title"
      :description="riskTips.description"
      :type="riskTips.type"
      show-icon
      :closable="false"
      style="margin-bottom: 16px"
    />

    <el-row :gutter="16" v-if="summary" style="margin-bottom: 16px">
      <el-col :xs="24" :sm="12" :md="6" v-for="card in summaryCards" :key="card.label">
        <div class="metric-card page-card">
          <div class="metric-label">{{ card.label }}</div>
          <div class="metric-value">{{ card.value }}</div>
        </div>
      </el-col>
    </el-row>

    <el-descriptions :column="2" border v-if="requirement" style="margin-bottom: 16px">
      <el-descriptions-item label="所属项目">{{ projectName(requirement.projectId) }}</el-descriptions-item>
      <el-descriptions-item label="风险等级">
        <el-tag :type="riskTagType(summary?.riskLevel)">{{ riskLabel(summary?.riskLevel) }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="需求描述" :span="2">{{ requirement.description || '-' }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ requirement.createdAt || '-' }}</el-descriptions-item>
      <el-descriptions-item label="更新时间">{{ requirement.updatedAt || '-' }}</el-descriptions-item>
    </el-descriptions>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="关联用例" name="cases">
        <div class="toolbar">
          <div class="text-muted">可将当前需求关联到已有测试用例，用于后续执行追溯。</div>
          <el-button type="primary" @click="openBindDialog">绑定用例</el-button>
        </div>
        <el-table :data="caseRows" row-key="id">
          <el-table-column prop="caseNo" label="用例编号" width="120" />
          <el-table-column prop="title" label="用例标题" min-width="220" show-overflow-tooltip />
          <el-table-column label="优先级" width="90">
            <template #default="{ row }">{{ priorityLabel(row.priority) }}</template>
          </el-table-column>
          <el-table-column label="最新执行" width="110">
            <template #default="{ row }">
              <el-tag size="small" :type="executionType(row.latestExecution?.result)">{{ executionLabel(row.latestExecution?.result) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最近执行时间" width="170">
            <template #default="{ row }">{{ row.latestExecution?.executedAt || '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button link type="danger" @click="handleUnbind(row)">解绑</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!caseRows.length" description="暂无关联用例" />
      </el-tab-pane>

      <el-tab-pane label="关联缺陷" name="defects">
        <el-table :data="defects" row-key="id">
          <el-table-column prop="defectNo" label="缺陷编号" width="120" />
          <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">{{ defectStatusLabel(row.status) }}</template>
          </el-table-column>
          <el-table-column label="严重度" width="90">
            <template #default="{ row }">{{ severityLabel(row.severity) }}</template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="170" />
        </el-table>
        <el-empty v-if="!defects.length" description="暂无关联缺陷" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="bindVisible" title="绑定测试用例" width="760px" :close-on-click-modal="false">
      <div style="margin-bottom: 12px; color: var(--text-muted)">
        选择要关联到当前需求的测试用例，可多选。
      </div>
      <el-table :data="availableCases" @selection-change="handleSelectionChange" row-key="id" max-height="420">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="caseNo" label="用例编号" width="120" />
        <el-table-column prop="title" label="用例标题" min-width="240" show-overflow-tooltip />
        <el-table-column label="优先级" width="90">
          <template #default="{ row }">{{ priorityLabel(row.priority) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">{{ caseStatusLabel(row.status) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" :loading="binding" @click="handleBind">确认绑定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getProjectListApi } from '@/api/project'
import { getTestCaseListApi } from '@/api/testcase'
import {
  bindRequirementCasesApi,
  getRequirementTraceabilityApi,
  unbindRequirementCaseApi,
} from '@/api/requirement'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const loading = ref(false)
const activeTab = ref('cases')
const projectOptions = ref([])
const requirement = ref(null)
const summary = ref(null)
const caseRows = ref([])
const defects = ref([])

const bindVisible = ref(false)
const availableCases = ref([])
const selectedCaseIds = ref([])
const binding = ref(false)

const projectName = (projectId) => projectOptions.value.find(item => item.id === projectId)?.name || projectId
const priorityLabel = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const statusLabel = (v) => ({ 1: '草稿', 2: '进行中', 3: '已完成', 4: '已关闭' }[v] || '-')
const caseStatusLabel = (v) => ({ 1: '草稿', 2: '待评审', 3: '已通过', 4: '已废弃' }[v] || '-')
const executionLabel = (v) => ({ 0: '未执行', 1: '通过', 2: '失败', 3: '阻塞', 4: '跳过' }[v] || '未执行')
const executionType = (v) => ({ 0: 'info', 1: 'success', 2: 'danger', 3: 'warning', 4: '' }[v] || 'info')
const defectStatusLabel = (v) => ({ 1: '新建', 2: '处理中', 3: '已修复', 4: '已关闭', 5: '已拒绝', 6: '重新打开' }[v] || '-')
const severityLabel = (v) => ({ 1: '轻微', 2: '一般', 3: '严重', 4: '致命' }[v] || '-')
const riskLabel = (v) => ({ HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }[v] || '-')
const riskTagType = (v) => ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'success' }[v] || 'info')

const summaryCards = computed(() => [
  { label: '关联用例', value: summary.value?.caseCount ?? 0 },
  { label: '已执行', value: summary.value?.executedCount ?? 0 },
  { label: '已通过', value: summary.value?.passedCount ?? 0 },
  { label: '未关闭缺陷', value: summary.value?.openDefectCount ?? 0 },
])

const riskTips = computed(() => {
  const risk = summary.value?.riskLevel
  if (risk === 'HIGH') {
    return { title: '当前需求风险较高', description: '通常表示未覆盖、未执行，或存在高严重度未关闭缺陷，建议优先补充验证。', type: 'error' }
  }
  if (risk === 'MEDIUM') {
    return { title: '当前需求风险中等', description: '说明已有覆盖，但执行未完全通过，或仍有遗留缺陷需要继续跟进。', type: 'warning' }
  }
  return { title: '当前需求风险较低', description: '该需求关联用例执行情况较好，且暂无明显阻塞问题，可继续保持跟踪。', type: 'success' }
})

function goBack() {
  router.push({ name: 'RequirementList' })
}

async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await getRequirementTraceabilityApi(id)
    requirement.value = res.requirement
    summary.value = res.summary
    caseRows.value = res.cases || []
    defects.value = res.defects || []
  } finally {
    loading.value = false
  }
}

async function openBindDialog() {
  if (!requirement.value?.projectId) return
  const res = await getTestCaseListApi({ current: 1, size: 1000, projectId: requirement.value.projectId })
  const existedIds = new Set(caseRows.value.map(item => item.id))
  availableCases.value = (res.records || []).filter(item => !existedIds.has(item.id))
  selectedCaseIds.value = []
  bindVisible.value = true
}

function handleSelectionChange(rows) {
  selectedCaseIds.value = rows.map(item => item.id)
}

async function handleBind() {
  if (!selectedCaseIds.value.length) {
    ElMessage.warning('请至少选择一条用例')
    return
  }
  binding.value = true
  try {
    await bindRequirementCasesApi(id, selectedCaseIds.value)
    ElMessage.success('绑定成功')
    bindVisible.value = false
    await loadDetail()
  } finally {
    binding.value = false
  }
}

async function handleUnbind(row) {
  await ElMessageBox.confirm(`确认解绑用例「${row.title}」？`, '提示', { type: 'warning' })
  await unbindRequirementCaseApi(id, row.id)
  ElMessage.success('解绑成功')
  await loadDetail()
}

onMounted(async () => {
  await loadProjects()
  await loadDetail()
})
</script>

<style lang="scss" scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  h3 { margin: 0; }
  .meta { margin-top: 6px; color: var(--text-muted); }
}
.metric-card {
  min-height: 92px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.metric-label {
  color: var(--text-muted);
  font-size: 13px;
}
.metric-value {
  margin-top: 10px;
  font-size: 28px;
  font-weight: 720;
  color: var(--text-strong);
  letter-spacing: -.03em;
}
.toolbar {
  margin-bottom: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

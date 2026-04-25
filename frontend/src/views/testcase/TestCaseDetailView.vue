<template>
  <div class="case-detail page-card" v-loading="loading">
    <div class="head" v-if="detail">
      <div>
        <h3>{{ detail.title }}</h3>
        <div class="meta">{{ detail.caseNo }} · {{ statusLabel(detail.status) }} · {{ priorityLabel(detail.priority) }}</div>
      </div>
      <el-button @click="goBack">返回</el-button>
    </div>

    <el-descriptions :column="2" border v-if="detail" style="margin-bottom: 16px">
      <el-descriptions-item label="所属项目">{{ detail.projectId }}</el-descriptions-item>
      <el-descriptions-item label="用例类型">{{ caseTypeLabel(detail.caseType) }}</el-descriptions-item>
      <el-descriptions-item label="版本">{{ detail.version || '-' }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ detail.createdAt || '-' }}</el-descriptions-item>
      <el-descriptions-item label="前置条件" :span="2">{{ detail.precondition || '-' }}</el-descriptions-item>
      <el-descriptions-item label="预期结果" :span="2">{{ detail.expectedResult || '-' }}</el-descriptions-item>
    </el-descriptions>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="测试步骤" name="steps">
        <div class="steps-wrap" v-if="stepList.length">
          <div class="step-item" v-for="(s, i) in stepList" :key="i">
            <div class="idx">{{ i + 1 }}</div>
            <div class="txt">{{ s }}</div>
          </div>
        </div>
        <el-empty v-else description="暂无步骤" />
      </el-tab-pane>

      <el-tab-pane label="历史版本" name="history">
        <el-timeline>
          <el-timeline-item v-for="h in histories" :key="h.id" :timestamp="h.createdAt || '-'" placement="top">
            <div class="history-card">
              <div class="row"><strong>{{ h.version || '-' }}</strong> · {{ h.title }}</div>
              <div class="row muted">变更：{{ h.changeSummary || '-' }}</div>
              <div class="row muted">预期：{{ h.expectedResult || '-' }}</div>
            </div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-if="!histories.length" description="暂无历史版本" />
      </el-tab-pane>

      <el-tab-pane label="关联缺陷" name="defects">
        <el-table :data="defects" row-key="id">
          <el-table-column prop="defectNo" label="缺陷编号" width="120" />
          <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><el-tag size="small">{{ defectStatusLabel(row.status) }}</el-tag></template>
          </el-table-column>
          <el-table-column label="严重度" width="90">
            <template #default="{ row }">{{ severityLabel(row.severity) }}</template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="170" />
        </el-table>
        <el-empty v-if="!defects.length" description="暂无关联缺陷" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTestCaseDetailApi, getTestCaseHistoryApi } from '@/api/testcase'
import { getDefectsByCaseApi } from '@/api/defect'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const loading = ref(false)
const activeTab = ref('steps')
const detail = ref(null)
const histories = ref([])
const defects = ref([])

const stepList = computed(() => {
  const raw = detail.value?.steps
  if (!raw) return []
  try {
    const arr = JSON.parse(raw)
    return Array.isArray(arr) ? arr : []
  } catch {
    return [raw]
  }
})

const statusLabel = (v) => ({ 1: '草稿', 2: '待评审', 3: '已通过', 4: '已废弃' }[v] || '-')
const priorityLabel = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const caseTypeLabel = (v) => ({ 1: '功能', 2: '性能', 3: '接口', 4: 'UI' }[v] || '-')
const defectStatusLabel = (v) => ({ 1: '新建', 2: '处理中', 3: '已修复', 4: '已关闭', 5: '已拒绝', 6: '重新打开' }[v] || '-')
const severityLabel = (v) => ({ 1: '轻微', 2: '一般', 3: '严重', 4: '致命' }[v] || '-')

function goBack() {
  router.push({ name: 'TestCaseList' })
}

async function loadAll() {
  loading.value = true
  try {
    const [d, h, f] = await Promise.all([
      getTestCaseDetailApi(id),
      getTestCaseHistoryApi(id),
      getDefectsByCaseApi(id),
    ])
    detail.value = d
    histories.value = h || []
    defects.value = f || []
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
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
.steps-wrap { display: flex; flex-direction: column; gap: 8px; }
.step-item { display: flex; gap: 10px; align-items: flex-start; }
.idx {
  width: 22px; height: 22px; border-radius: 50%;
  background: var(--color-primary); color: #fff;
  display: inline-flex; align-items: center; justify-content: center; font-size: 12px;
}
.txt { flex: 1; color: var(--text-main); }
.history-card .row { margin-bottom: 4px; }
.muted { color: var(--text-muted); }
</style>

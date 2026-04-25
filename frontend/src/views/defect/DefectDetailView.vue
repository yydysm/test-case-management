<template>
  <div class="defect-detail" v-loading="loading">
    <div class="page-card" v-if="defect">
      <div class="head">
        <div>
          <h3>{{ defect.title }}</h3>
          <div class="meta">
            {{ defect.defectNo }} · {{ statusLabel(defect.status) }} · {{ severityLabel(defect.severity) }}
          </div>
        </div>
        <el-button @click="goBack">返回</el-button>
      </div>

      <el-alert
        :title="riskTitle"
        :type="riskType"
        show-icon
        :closable="false"
        style="margin-bottom: 16px"
      />

      <el-descriptions :column="2" border style="margin-bottom: 16px">
        <el-descriptions-item label="所属项目">{{ projectName(defect.projectId) }}</el-descriptions-item>
        <el-descriptions-item label="发现环境">{{ defect.environment || '-' }}</el-descriptions-item>
        <el-descriptions-item label="严重度">
          <el-tag :type="severityType(defect.severity)">{{ severityLabel(defect.severity) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="priorityType(defect.priority)">{{ priorityLabel(defect.priority) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(defect.status)">{{ statusLabel(defect.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="关联执行">{{ defect.executionId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ defect.createdAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ defect.updatedAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="缺陷描述" :span="2">{{ defect.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="复现步骤" :span="2">{{ defect.stepsToRepro || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="关联用例" name="cases">
          <el-table :data="cases" row-key="id">
            <el-table-column prop="caseNo" label="用例编号" width="120" />
            <el-table-column prop="title" label="用例标题" min-width="260" show-overflow-tooltip />
            <el-table-column label="优先级" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="priorityType(row.priority)">{{ priorityLabel(row.priority) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">{{ caseStatusLabel(row.status) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="goCase(row)">查看用例</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!cases.length" description="暂无关联用例" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-empty v-else-if="!loading" description="缺陷不存在或已被删除" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getDefectCasesApi, getDefectDetailApi } from '@/api/defect'
import { getProjectListApi } from '@/api/project'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const loading = ref(false)
const activeTab = ref('cases')
const defect = ref(null)
const cases = ref([])
const projectOptions = ref([])

const projectName = (projectId) => projectOptions.value.find(item => item.id === projectId)?.name || projectId
const statusLabel = (v) => ({ 1: '新建', 2: '处理中', 3: '已修复', 4: '已关闭', 5: '已拒绝', 6: '重新打开' }[v] || '-')
const statusType = (v) => ({ 1: 'danger', 2: 'warning', 3: 'success', 4: 'info', 5: 'info', 6: 'danger' }[v] || 'info')
const severityLabel = (v) => ({ 1: '轻微', 2: '一般', 3: '严重', 4: '致命' }[v] || '-')
const severityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[v] || '')
const priorityLabel = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const priorityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[v] || '')
const caseStatusLabel = (v) => ({ 1: '草稿', 2: '待评审', 3: '已通过', 4: '已废弃' }[v] || '-')

const riskType = computed(() => {
  if (!defect.value) return 'info'
  if ([1, 2, 6].includes(defect.value.status) && defect.value.severity >= 3) return 'error'
  if ([1, 2, 6].includes(defect.value.status)) return 'warning'
  return 'success'
})

const riskTitle = computed(() => {
  if (!defect.value) return ''
  if ([1, 2, 6].includes(defect.value.status) && defect.value.severity >= 3) return '高严重度缺陷仍未关闭，请优先跟进'
  if ([1, 2, 6].includes(defect.value.status)) return '缺陷仍处于未关闭状态，需要继续处理'
  return '缺陷已进入关闭或终态，可作为追溯记录保留'
})

function goBack() {
  router.push({ name: 'DefectList' })
}

function goCase(row) {
  router.push({ name: 'TestCaseDetail', params: { id: row.id } })
}

async function loadAll() {
  loading.value = true
  try {
    const [projectRes, defectRes, caseRes] = await Promise.all([
      getProjectListApi({ current: 1, size: 1000 }),
      getDefectDetailApi(id),
      getDefectCasesApi(id),
    ])
    projectOptions.value = projectRes.records || []
    defect.value = defectRes
    cases.value = caseRes || []
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
.defect-detail { min-height: 100%; }
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  h3 { margin: 0; }
  .meta { margin-top: 6px; color: var(--text-muted); }
}
</style>

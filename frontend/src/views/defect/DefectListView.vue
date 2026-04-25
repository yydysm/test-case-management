<template>
  <div class="defect-list">
    <div class="page-header">
      <h2>缺陷管理</h2>
      <p class="text-muted">记录测试中发现的问题，跟踪缺陷从新建、处理到关闭的完整过程。</p>
    </div>

    <div class="page-card">
      <el-form :model="query" inline>
        <el-form-item label="项目">
          <el-select v-model="query.projectId" placeholder="全部项目" clearable filterable style="width:180px" @change="handleSearch">
            <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="缺陷标题">
          <el-input v-model="query.title" placeholder="请输入标题" clearable style="width:200px" @keyup.enter="handleSearch" @clear="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:110px" @change="handleSearch">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="严重度">
          <el-select v-model="query.severity" placeholder="全部" clearable style="width:110px" @change="handleSearch">
            <el-option label="轻微" :value="1" />
            <el-option label="一般" :value="2" />
            <el-option label="严重" :value="3" />
            <el-option label="致命" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="flex-between" style="margin: 12px 0">
      <el-button type="primary" :icon="Plus" @click="openForm()">新建缺陷</el-button>
      <span class="text-muted">共 {{ total }} 条记录</span>
    </div>

    <div class="page-card">
      <el-table v-loading="loading" :data="tableData" row-key="id">
        <el-table-column prop="defectNo" label="缺陷编号" width="110" />
        <el-table-column prop="title" label="缺陷标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="项目" width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ projectName(row.projectId) }}</template>
        </el-table-column>
        <el-table-column label="严重度" width="80" align="center">
          <template #default="{ row }"><el-tag :type="severityType(row.severity)" size="small">{{ severityLabel(row.severity) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="优先级" width="80" align="center">
          <template #default="{ row }"><el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="environment" label="环境" width="90" />
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openForm(row)">编辑</el-button>
            <el-dropdown @command="(cmd) => handleStatusChange(row, cmd)" style="margin: 0 4px">
              <el-button link type="success">变更状态</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-for="s in statusOptions" :key="s.value" :command="s.value">{{ s.label }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="display:flex;justify-content:flex-end;margin-top:16px">
        <el-pagination v-model:current-page="query.current" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="loadList" />
      </div>
    </div>

    <el-dialog v-model="formVisible" :title="currentRow ? '编辑缺陷' : '新建缺陷'" width="600px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属项目" prop="projectId">
          <el-select v-model="form.projectId" filterable placeholder="请选择项目" style="width:100%" @change="loadCasesByProject(form.projectId)">
            <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联用例">
          <el-select v-model="form.caseId" filterable clearable placeholder="可选：关联一个测试用例" style="width:100%">
            <el-option v-for="c in caseOptions" :key="c.id" :label="`${c.caseNo} - ${c.title}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="缺陷标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入缺陷标题" />
        </el-form-item>
        <el-form-item label="严重度">
          <el-select v-model="form.severity" style="width:100%">
            <el-option label="轻微" :value="1" /><el-option label="一般" :value="2" /><el-option label="严重" :value="3" /><el-option label="致命" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width:100%">
            <el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /><el-option label="紧急" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="发现环境">
          <el-select v-model="form.environment" style="width:100%">
            <el-option label="dev" value="dev" /><el-option label="test" value="test" /><el-option label="staging" value="staging" /><el-option label="prod" value="prod" />
          </el-select>
        </el-form-item>
        <el-form-item label="缺陷描述"><el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入缺陷描述" /></el-form-item>
        <el-form-item label="复现步骤"><el-input v-model="form.stepsToRepro" type="textarea" :rows="3" placeholder="请输入复现步骤" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getDefectListApi, createDefectApi, updateDefectApi, deleteDefectApi, updateDefectStatusApi } from '@/api/defect'
import { getTestCaseListApi } from '@/api/testcase'
import { getProjectListApi } from '@/api/project'

const router = useRouter()

const query = reactive({ projectId: null, title: '', status: null, severity: null, current: 1, size: 20 })
const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const projectOptions = ref([])
const caseOptions = ref([])

async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
}
const projectName = (id) => projectOptions.value.find(p => p.id === id)?.name || id

async function loadCasesByProject(projectId) {
  if (!projectId) {
    caseOptions.value = []
    return
  }
  const res = await getTestCaseListApi({ projectId, current: 1, size: 1000 })
  caseOptions.value = res.records || []
}

function goDetail(row) {
  router.push({ name: 'DefectDetail', params: { id: row.id } })
}

async function loadList() {
  loading.value = true
  try {
    const res = await getDefectListApi({ ...query })
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}
function handleSearch() { query.current = 1; loadList() }
function handleReset() { query.projectId = null; query.title = ''; query.status = null; query.severity = null; query.current = 1; loadList() }

const formVisible = ref(false)
const currentRow = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({ projectId: null, caseId: null, title: '', severity: 2, priority: 2, environment: 'test', description: '', stepsToRepro: '' })
const rules = {
  projectId: [{ required: true, message: '请选择项目', trigger: 'change' }],
  title: [{ required: true, message: '请输入缺陷标题', trigger: 'blur' }],
}

async function openForm(row = null) {
  currentRow.value = row
  if (row) {
    await loadCasesByProject(row.projectId)
    Object.assign(form, { projectId: row.projectId, caseId: row.caseId || null, title: row.title, severity: row.severity, priority: row.priority, environment: row.environment || 'test', description: row.description, stepsToRepro: row.stepsToRepro })
  } else {
    caseOptions.value = []
    Object.assign(form, { projectId: null, caseId: null, title: '', severity: 2, priority: 2, environment: 'test', description: '', stepsToRepro: '' })
  }
  formVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (currentRow.value) {
      await updateDefectApi(currentRow.value.id, { ...form })
      ElMessage.success('更新成功')
    } else {
      await createDefectApi({ ...form })
      ElMessage.success('创建成功')
    }
    formVisible.value = false
    loadList()
  } finally { saving.value = false }
}

async function handleStatusChange(row, status) {
  await updateDefectStatusApi(row.id, status)
  ElMessage.success('状态已更新')
  loadList()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除缺陷「${row.title}」？`, '警告', { type: 'warning' })
  await deleteDefectApi(row.id)
  ElMessage.success('删除成功')
  loadList()
}

const statusOptions = [
  { label: '新建', value: 1 }, { label: '处理中', value: 2 },
  { label: '已修复', value: 3 }, { label: '已关闭', value: 4 },
  { label: '已拒绝', value: 5 }, { label: '重新打开', value: 6 },
]
const statusLabel = (v) => statusOptions.find(s => s.value === v)?.label ?? v
const statusType = (v) => ({ 1: 'danger', 2: 'warning', 3: 'success', 4: 'info', 5: 'info', 6: 'danger' })[v] ?? ''
const severityLabel = (v) => ({ 1: '轻微', 2: '一般', 3: '严重', 4: '致命' })[v] ?? v
const severityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' })[v] ?? ''
const priorityLabel = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' })[v] ?? v
const priorityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' })[v] ?? ''

onMounted(async () => { await loadProjects(); await loadList() })
</script>

<style lang="scss" scoped>
.defect-list { min-height: 100%; }
.defect-list > .page-card:first-of-type {
  margin-bottom: 14px;
}
.defect-list :deep(.el-table .el-button.is-link) {
  padding: 4px 6px;
  border-radius: 7px;
}
</style>

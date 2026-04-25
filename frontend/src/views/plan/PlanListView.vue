<template>
  <div class="plan-list-view">
    <div class="page-header">
      <div class="header-left">
        <h2>测试计划</h2>
        <span class="total-badge">共 {{ total }} 个计划</span>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建计划</el-button>
    </div>

    <div class="search-bar">
      <el-select v-model="query.projectId" placeholder="选择项目" clearable style="width:180px">
        <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-input v-model="query.name" placeholder="搜索计划名称" clearable style="width:220px" />
      <el-button type="primary" @click="loadPlans">搜索</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div v-loading="loading" class="plan-grid">
      <div v-if="plans.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无测试计划" />
      </div>
      <div v-for="plan in plans" :key="plan.id" class="plan-card">
        <div class="plan-card-header">
          <span class="plan-name">{{ plan.name }}</span>
          <el-tag :type="statusType(plan.status)" size="small">{{ statusText(plan.status) }}</el-tag>
        </div>
        <p class="plan-desc">{{ plan.description || '暂无描述' }}</p>
        <div class="plan-dates">
          <span><el-icon><Calendar /></el-icon> {{ plan.startDate || '-' }} 至 {{ plan.endDate || '-' }}</span>
        </div>
        <div class="plan-actions">
          <el-dropdown @command="(cmd) => handleAction(cmd, plan)">
            <el-button size="small">操作 <el-icon><ArrowDown /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit">编辑</el-dropdown-item>
                <el-dropdown-item command="cases">关联用例</el-dropdown-item>
                <el-dropdown-item command="start" :disabled="plan.status !== 1">开始执行</el-dropdown-item>
                <el-dropdown-item command="backToNotStarted" :disabled="plan.status !== 2">退回未开始</el-dropdown-item>
                <el-dropdown-item command="finish" :disabled="plan.status !== 2">标记完成</el-dropdown-item>
                <el-dropdown-item command="reopen" :disabled="plan.status !== 3 && plan.status !== 4">重新打开为进行中</el-dropdown-item>
                <el-dropdown-item command="cancel" :disabled="plan.status === 3 || plan.status === 4">取消计划</el-dropdown-item>
                <el-dropdown-item command="delete" divided><span style="color:red">删除</span></el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.current"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @change="loadPlans"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑测试计划' : '新建测试计划'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属项目" prop="projectId">
          <el-select v-model="form.projectId" placeholder="请选择项目" style="width:100%">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划名称" prop="name"><el-input v-model="form.name" placeholder="请输入测试计划名称" /></el-form-item>
        <el-form-item label="计划描述"><el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入描述" /></el-form-item>
        <el-form-item label="开始日期"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="结束日期"><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="caseDialogVisible" title="计划关联用例" width="700px" :close-on-click-modal="false">
      <el-form inline>
        <el-form-item label="可选用例">
          <el-select v-model="selectedCaseId" filterable style="width:360px" placeholder="请选择要关联的用例">
            <el-option v-for="c in selectableCases" :key="c.id" :label="`${c.caseNo} - ${c.title}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="caseSaving" @click="addCaseToPlan">添加</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="planCases" row-key="id">
        <el-table-column prop="caseNo" label="用例编号" width="120" />
        <el-table-column prop="title" label="用例名称" min-width="220" />
        <el-table-column label="优先级" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="priorityType(row.priority)">{{ priorityText(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="danger" :loading="caseSaving" @click="removeCaseFromPlan(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Calendar, ArrowDown } from '@element-plus/icons-vue'
import { getPlanListApi, createPlanApi, updatePlanApi, deletePlanApi, updatePlanStatusApi, getPlanCasesApi, addPlanCaseApi, removePlanCaseApi } from '@/api/plan'
import { getProjectListApi } from '@/api/project'
import { getTestCaseListApi } from '@/api/testcase'

const loading = ref(false)
const saving = ref(false)
const plans = ref([])
const total = ref(0)
const projects = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const caseDialogVisible = ref(false)
const caseSaving = ref(false)
const currentPlanId = ref(null)
const allCases = ref([])
const planCases = ref([])
const selectedCaseId = ref(null)

const query = reactive({ current: 1, size: 12, projectId: null, name: '' })
const form = reactive({ projectId: null, name: '', description: '', startDate: '', endDate: '' })

const rules = {
  projectId: [{ required: true, message: '请选择项目', trigger: 'change' }],
  name: [{ required: true, message: '请输入计划名称', trigger: 'blur' }],
}

const statusText = (s) => ({ 1: '未开始', 2: '进行中', 3: '已完成', 4: '已取消' }[s] || '-')
const statusType = (s) => ({ 1: 'info', 2: 'primary', 3: 'success', 4: 'danger' }[s] || 'info')
const priorityText = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const priorityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[v] || '')

const selectableCases = computed(() => {
  const inPlan = new Set((planCases.value || []).map(c => c.id))
  return (allCases.value || []).filter(c => !inPlan.has(c.id))
})

async function loadPlans() {
  loading.value = true
  try {
    const res = await getPlanListApi(query)
    plans.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projects.value = res.records || []
}

async function loadAllCases(projectId) {
  if (!projectId) { allCases.value = []; return }
  const res = await getTestCaseListApi({ projectId, current: 1, size: 1000 })
  allCases.value = res.records || []
}

function resetQuery() {
  query.projectId = null
  query.name = ''
  query.current = 1
  loadPlans()
}

function openCreateDialog() {
  editingId.value = null
  Object.assign(form, { projectId: null, name: '', description: '', startDate: '', endDate: '' })
  dialogVisible.value = true
}

async function openCaseDialog(plan) {
  currentPlanId.value = plan.id
  await Promise.all([loadAllCases(plan.projectId), loadPlanCases(plan.id)])
  selectedCaseId.value = null
  caseDialogVisible.value = true
}

async function loadPlanCases(planId) {
  planCases.value = await getPlanCasesApi(planId)
}

async function addCaseToPlan() {
  if (!selectedCaseId.value) { ElMessage.warning('请选择用例'); return }
  caseSaving.value = true
  try {
    await addPlanCaseApi(currentPlanId.value, { caseId: selectedCaseId.value })
    ElMessage.success('关联成功')
    await loadPlanCases(currentPlanId.value)
    selectedCaseId.value = null
  } finally { caseSaving.value = false }
}

async function removeCaseFromPlan(row) {
  caseSaving.value = true
  try {
    await removePlanCaseApi(currentPlanId.value, row.id)
    ElMessage.success('移除成功')
    await loadPlanCases(currentPlanId.value)
  } finally { caseSaving.value = false }
}

async function updatePlanStatusWithConfirm(plan, status, message, successMessage) {
  await ElMessageBox.confirm(message, '确认变更计划状态', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消',
  })
  await updatePlanStatusApi(plan.id, status)
  ElMessage.success(successMessage)
  loadPlans()
}

async function handleAction(cmd, plan) {
  if (cmd === 'edit') {
    editingId.value = plan.id
    Object.assign(form, {
      projectId: plan.projectId, name: plan.name,
      description: plan.description, startDate: plan.startDate, endDate: plan.endDate,
    })
    dialogVisible.value = true
  } else if (cmd === 'cases') {
    await openCaseDialog(plan)
  } else if (cmd === 'start') {
    await updatePlanStatusWithConfirm(plan, 2, `确认将计划「${plan.name}」改为进行中？`, '计划已开始执行')
  } else if (cmd === 'backToNotStarted') {
    await updatePlanStatusWithConfirm(plan, 1, `确认将计划「${plan.name}」退回未开始？`, '计划已退回未开始')
  } else if (cmd === 'finish') {
    await updatePlanStatusWithConfirm(plan, 3, `确认将计划「${plan.name}」标记为已完成？`, '计划已标记为完成')
  } else if (cmd === 'reopen') {
    await updatePlanStatusWithConfirm(plan, 2, `确认将计划「${plan.name}」重新打开为进行中？`, '计划已重新打开')
  } else if (cmd === 'cancel') {
    await updatePlanStatusWithConfirm(plan, 4, `确认取消计划「${plan.name}」？`, '计划已取消')
  } else if (cmd === 'delete') {
    await ElMessageBox.confirm(`确认删除计划「${plan.name}」？`, '提示', { type: 'warning' })
    await deletePlanApi(plan.id)
    ElMessage.success('删除成功')
    loadPlans()
  }
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (editingId.value) {
      await updatePlanApi(editingId.value, form)
      ElMessage.success('更新成功')
    } else {
      await createPlanApi(form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadPlans()
  } finally { saving.value = false }
}

onMounted(() => {
  loadProjects()
  loadPlans()
})
</script>

<style lang="scss" scoped>
.plan-list-view { padding: 0; }
.page-header { display:flex; align-items:flex-start; justify-content:space-between; margin-bottom:18px; }
.header-left { display:flex; align-items:center; gap:12px; }
.total-badge { background:var(--color-primary-soft); color:var(--color-primary); padding:3px 10px; border-radius:999px; font-size:13px; font-weight:540; }
.search-bar {
  display:flex;
  gap:10px;
  margin-bottom:16px;
  flex-wrap:wrap;
  align-items:center;
  background:var(--bg-panel);
  border:1px solid var(--border-soft);
  border-radius:16px;
  padding:16px;
  box-shadow:var(--shadow-card);
}
.plan-grid { display:grid; grid-template-columns:repeat(auto-fill, minmax(320px, 1fr)); gap:14px; min-height:200px; }
.plan-card {
  background:var(--bg-panel);
  border-radius:16px;
  border:1px solid var(--border-soft);
  padding:18px;
  display:flex;
  flex-direction:column;
  gap:10px;
  box-shadow:var(--shadow-card);
  transition:transform .18s ease, border-color .18s ease;
  &:hover { transform:translateY(-2px); border-color:#d5cfc3; }
}
.plan-card-header { display:flex; justify-content:space-between; align-items:flex-start; gap:12px; }
.plan-name { font-size:16px; font-weight:660; color:var(--text-strong); line-height:1.35; }
.plan-desc { font-size:13px; color:var(--text-muted); margin:0; line-height:1.6; }
.plan-dates { font-size:12px; color:var(--text-subtle); margin-top:2px; }
.plan-actions { display:flex; justify-content:flex-end; margin-top:4px; }
.empty-state { grid-column:1/-1; display:flex; justify-content:center; padding:60px 0; }
.pagination-wrap { display:flex; justify-content:flex-end; margin-top:18px; }
</style>

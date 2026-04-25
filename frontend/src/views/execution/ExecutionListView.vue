<template>
  <div class="execution-list">
    <div class="page-card">
      <el-form :model="query" inline>
        <el-form-item label="项目">
          <el-select v-model="query.projectId" clearable filterable style="width:180px" @change="handleProjectChange">
            <el-option v-for="p in projectOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="测试计划">
          <el-select v-model="query.planId" clearable filterable style="width:220px" @change="handlePlanChange">
            <el-option v-for="plan in filteredPlans" :key="plan.id" :label="plan.name" :value="plan.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="query.result" clearable style="width:120px" @change="loadHistoryList">
            <el-option label="未执行" :value="0" /><el-option label="通过" :value="1" />
            <el-option label="失败" :value="2" /><el-option label="阻塞" :value="3" />
            <el-option label="跳过" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="handleReset">重置</el-button></el-form-item>
      </el-form>
    </div>

    <template v-if="query.planId">
      <div class="page-card mt12">
        <div class="workbench-head">
          <div>
            <h3 class="m0">计划执行工作台</h3>
            <div class="text-muted mt6">{{ workbench.plan?.name || '-' }}<span v-if="workbench.project"> · {{ workbench.project.name }}</span></div>
          </div>
          <div class="actions"><el-button type="primary" :loading="generating" @click="handleGenerate">生成待执行记录</el-button><el-button @click="loadWorkbench">刷新工作台</el-button></div>
        </div>
        <div v-if="workbench.summary" class="summary-grid">
          <div v-for="card in summaryCards" :key="card.label" class="summary-card"><div class="summary-label">{{ card.label }}</div><div class="summary-value">{{ card.value }}</div></div>
        </div>
        <el-table v-loading="workbenchLoading" :data="workbench.rows || []" row-key="caseId" class="mt12">
          <el-table-column prop="caseNo" label="用例编号" width="120" />
          <el-table-column prop="title" label="用例标题" min-width="240" show-overflow-tooltip />
          <el-table-column label="优先级" width="90" align="center"><template #default="{ row }"><el-tag size="small" :type="priorityType(row.priority)">{{ priorityLabel(row.priority) }}</el-tag></template></el-table-column>
          <el-table-column label="最新结果" width="100" align="center"><template #default="{ row }"><el-tag size="small" :type="resultType(row.latestExecution?.result)">{{ resultLabel(row.latestExecution?.result) }}</el-tag></template></el-table-column>
          <el-table-column label="执行时间" width="170"><template #default="{ row }">{{ row.latestExecution?.executedAt || '-' }}</template></el-table-column>
          <el-table-column label="备注" min-width="180" show-overflow-tooltip><template #default="{ row }">{{ row.latestExecution?.remark || '-' }}</template></el-table-column>
          <el-table-column label="操作" width="260" fixed="right"><template #default="{ row }"><el-button-group><el-button size="small" type="success" @click="quickSubmit(row,1)">通过</el-button><el-button size="small" type="danger" @click="openSubmitDialog(row,2)">失败</el-button><el-button size="small" type="warning" @click="openSubmitDialog(row,3)">阻塞</el-button><el-button size="small" @click="openSubmitDialog(row,row.latestExecution?.result ?? 0)">详情</el-button></el-button-group></template></el-table-column>
        </el-table>
      </div>
    </template>

    <div class="page-card mt12">
      <div class="flex-between mb12"><h3 class="m0">执行记录历史</h3><span class="text-muted">共 {{ total }} 条记录</span></div>
      <el-table v-loading="loading" :data="historyRows" row-key="id">
        <el-table-column label="序号" width="80" align="center">
          <template #default="{ $index }">{{ historyIndex($index) }}</template>
        </el-table-column>
        <el-table-column prop="id" label="执行ID" width="170" />
        <el-table-column prop="projectName" label="所属项目" width="160" show-overflow-tooltip />
        <el-table-column prop="planName" label="测试计划" width="180" show-overflow-tooltip />
        <el-table-column prop="caseNo" label="用例编号" width="120" />
        <el-table-column prop="caseTitle" label="用例标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="结果" width="100" align="center"><template #default="{ row }"><el-tag size="small" :type="resultType(row.result)">{{ resultLabel(row.result) }}</el-tag></template></el-table-column>
        <el-table-column prop="duration" label="耗时(s)" width="90" />
        <el-table-column prop="executedAt" label="执行时间" width="180" />
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="query.current" v-model:page-size="query.size" :total="total" :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @change="loadHistoryList" /></div>
    </div>

    <el-dialog v-model="submitVisible" title="提交执行结果" width="560px" :close-on-click-modal="false">
      <el-form :model="submitForm" label-width="100px">
        <el-form-item label="用例"><div>{{ currentCase?.caseNo }} - {{ currentCase?.title }}</div></el-form-item>
        <el-form-item label="执行结果"><el-select v-model="submitForm.result" style="width:100%"><el-option label="未执行" :value="0" /><el-option label="通过" :value="1" /><el-option label="失败" :value="2" /><el-option label="阻塞" :value="3" /><el-option label="跳过" :value="4" /></el-select></el-form-item>
        <el-form-item label="实际结果"><el-input v-model="submitForm.actualResult" type="textarea" :rows="4" placeholder="请输入本次执行的实际结果" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="submitForm.remark" type="textarea" :rows="3" placeholder="可填写失败原因、环境问题、补充说明等" /></el-form-item>
        <el-form-item label="耗时(秒)"><el-input-number v-model="submitForm.duration" :min="0" :step="10" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="submitVisible=false">取消</el-button><el-button type="primary" :loading="submitting" @click="handleSubmit">提交</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProjectListApi } from '@/api/project'
import { getPlanListApi } from '@/api/plan'
import { getTestCaseListApi } from '@/api/testcase'
import { getExecutionListApi, getExecutionWorkbenchApi, generatePlanExecutionsApi, submitPlanExecutionApi } from '@/api/execution'
const loading = ref(false), workbenchLoading = ref(false), generating = ref(false), submitting = ref(false)
const total = ref(0), tableData = ref([]), projectOptions = ref([]), planOptions = ref([]), caseOptions = ref([]), workbench = ref({})
const submitVisible = ref(false), currentCase = ref(null)
const query = reactive({ current: 1, size: 20, projectId: null, planId: null, result: null })
const submitForm = reactive({ caseId: null, result: 1, actualResult: '', remark: '', duration: 0 })
const filteredPlans = computed(() => query.projectId ? planOptions.value.filter(v => v.projectId === query.projectId) : planOptions.value)
const historyRows = computed(() => {
  const pm = new Map(projectOptions.value.map(v => [v.id, v.name]))
  const plm = new Map(planOptions.value.map(v => [v.id, v.name]))
  const cm = new Map(caseOptions.value.map(v => [v.id, v]))
  return tableData.value.map(item => {
    const c = cm.get(item.caseId)
    return { ...item, projectName: pm.get(item.projectId) || `项目#${item.projectId}`, planName: item.planId ? (plm.get(item.planId) || `计划#${item.planId}`) : '-', caseNo: c?.caseNo || `用例#${item.caseId}`, caseTitle: c?.title || '-' }
  })
})
const summaryCards = computed(() => {
  const s = workbench.value.summary || {}
  return [{ label: '总用例数', value: s.total ?? 0 }, { label: '已执行', value: s.executed ?? 0 }, { label: '未执行', value: s.pending ?? 0 }, { label: '通过率', value: `${s.passRate ?? 0}%` }, { label: '失败', value: s.failed ?? 0 }, { label: '阻塞', value: s.blocked ?? 0 }]
})
const priorityLabel = v => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const priorityType = v => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[v] || '')
const resultLabel = v => ({ 0: '未执行', 1: '通过', 2: '失败', 3: '阻塞', 4: '跳过' }[v] || '未执行')
const resultType = v => ({ 0: 'info', 1: 'success', 2: 'danger', 3: 'warning', 4: '' }[v] || 'info')
const historyIndex = index => (query.current - 1) * query.size + index + 1
const loadProjects = async () => { const r = await getProjectListApi({ current: 1, size: 1000 }); projectOptions.value = r.records || [] }
const loadPlans = async () => { const r = await getPlanListApi({ current: 1, size: 1000 }); planOptions.value = r.records || [] }
const loadCases = async () => { const r = await getTestCaseListApi({ current: 1, size: 1000 }); caseOptions.value = r.records || [] }
async function loadHistoryList() { loading.value = true; try { const r = await getExecutionListApi({ ...query }); tableData.value = r.records || []; total.value = r.total || 0 } finally { loading.value = false } }
async function loadWorkbench() { if (!query.planId) return workbench.value = {}; workbenchLoading.value = true; try { workbench.value = await getExecutionWorkbenchApi(query.planId) } finally { workbenchLoading.value = false } }
async function handleGenerate() { if (!query.planId) return ElMessage.warning('请先选择测试计划'); generating.value = true; try { const r = await generatePlanExecutionsApi(query.planId); ElMessage.success(`已生成 ${r.generated || 0} 条待执行记录`); await Promise.all([loadWorkbench(), loadHistoryList()]) } finally { generating.value = false } }
const handleSearch = () => { query.current = 1; loadHistoryList(); loadWorkbench() }
const handleProjectChange = () => { query.planId = null; query.current = 1; workbench.value = {}; loadHistoryList() }
const handlePlanChange = () => { query.current = 1; loadHistoryList(); loadWorkbench() }
const handleReset = () => { query.projectId = null; query.planId = null; query.result = null; query.current = 1; workbench.value = {}; loadHistoryList() }
function openSubmitDialog(row, result) { currentCase.value = row; submitForm.caseId = row.caseId; submitForm.result = result; submitForm.actualResult = row.latestExecution?.actualResult || ''; submitForm.remark = row.latestExecution?.remark || ''; submitForm.duration = row.latestExecution?.duration || 0; submitVisible.value = true }
async function quickSubmit(row, result) { openSubmitDialog(row, result); await handleSubmit() }
async function handleSubmit() { if (!query.planId || !submitForm.caseId) return ElMessage.warning('缺少测试计划或测试用例'); submitting.value = true; try { await submitPlanExecutionApi(query.planId, { ...submitForm }); ElMessage.success('执行结果已提交'); submitVisible.value = false; await Promise.all([loadWorkbench(), loadHistoryList()]) } finally { submitting.value = false } }
onMounted(async () => { await Promise.all([loadProjects(), loadPlans(), loadCases()]); await loadHistoryList() })
</script>

<style scoped>
.execution-list{min-height:100%}.workbench-head{display:flex;justify-content:space-between;align-items:flex-start;gap:16px}.actions{display:flex;gap:8px}.summary-grid{margin-top:16px;display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:12px}.summary-card{padding:16px;border:1px solid var(--border-soft);border-radius:14px;background:var(--bg-panel-soft)}.summary-label{color:var(--text-muted);font-size:13px}.summary-value{margin-top:6px;font-size:25px;font-weight:720;color:var(--text-strong);letter-spacing:-.03em}.mt12{margin-top:12px}.mb12{margin-bottom:12px}.m0{margin:0}.mt6{margin-top:6px}.pager{display:flex;justify-content:flex-end;margin-top:16px}
</style>

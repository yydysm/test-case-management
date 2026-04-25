<template>
  <div class="requirement-list">
    <div class="page-card">
      <el-form :model="query" inline>
        <el-form-item label="项目">
          <el-select
            v-model="query.projectId"
            placeholder="全部项目"
            clearable
            filterable
            style="width: 180px"
            @change="handleSearch"
          >
            <el-option
              v-for="item in projectOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="需求标题">
          <el-input
            v-model="query.title"
            placeholder="请输入需求标题"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="summary-grid">
      <div class="summary-card page-card" v-for="card in summaryCards" :key="card.label">
        <div class="summary-label">{{ card.label }}</div>
        <div class="summary-value">{{ card.value }}</div>
      </div>
    </div>

    <div class="flex-between" style="margin: 12px 0">
      <el-button type="primary" :icon="Plus" @click="openForm()">新增需求</el-button>
      <span class="text-muted">可先创建需求，再到详情页绑定测试用例做追溯</span>
    </div>

    <div class="page-card">
      <el-table v-loading="loading" :data="tableData" row-key="id">
        <el-table-column prop="reqKey" label="需求编号" width="150" />
        <el-table-column prop="title" label="需求标题" min-width="240" show-overflow-tooltip />
        <el-table-column label="项目" width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ projectName(row.projectId) }}</template>
        </el-table-column>
        <el-table-column label="优先级" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">查看追溯</el-button>
            <el-button link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!loading && !tableData.length"
        description="当前还没有需求数据，可点击“新增需求”，或导入我补充的初始化数据进行演示。"
      />

      <div style="display:flex;justify-content:flex-end;margin-top:16px">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @change="loadList"
        />
      </div>
    </div>

    <el-dialog v-model="formVisible" :title="currentRow ? '编辑需求' : '新增需求'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属项目" prop="projectId">
          <el-select v-model="form.projectId" placeholder="请选择项目" filterable style="width: 100%">
            <el-option v-for="item in projectOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="需求标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入需求标题" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width: 100%">
            <el-option label="低" :value="1" />
            <el-option label="中" :value="2" />
            <el-option label="高" :value="3" />
            <el-option label="紧急" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="草稿" :value="1" />
            <el-option label="进行中" :value="2" />
            <el-option label="已完成" :value="3" />
            <el-option label="已关闭" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="需求描述">
          <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请输入需求描述或验收要点" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getProjectListApi } from '@/api/project'
import {
  getRequirementListApi,
  createRequirementApi,
  updateRequirementApi,
  deleteRequirementApi,
} from '@/api/requirement'

const router = useRouter()

const query = reactive({ projectId: null, title: '', current: 1, size: 20 })
const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const projectOptions = ref([])

const formVisible = ref(false)
const currentRow = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({ projectId: null, title: '', description: '', priority: 2, status: 1 })

const rules = {
  projectId: [{ required: true, message: '请选择所属项目', trigger: 'change' }],
  title: [{ required: true, message: '请输入需求标题', trigger: 'blur' }],
}

const projectName = (id) => projectOptions.value.find(item => item.id === id)?.name || id
const priorityLabel = (v) => ({ 1: '低', 2: '中', 3: '高', 4: '紧急' }[v] || '-')
const priorityType = (v) => ({ 1: 'info', 2: '', 3: 'warning', 4: 'danger' }[v] || '')
const statusLabel = (v) => ({ 1: '草稿', 2: '进行中', 3: '已完成', 4: '已关闭' }[v] || '-')
const statusType = (v) => ({ 1: 'info', 2: 'warning', 3: 'success', 4: '' }[v] || '')

const summaryCards = computed(() => {
  const rows = tableData.value
  return [
    { label: '需求总数', value: total.value },
    { label: '进行中', value: rows.filter(item => item.status === 2).length },
    { label: '高优先级', value: rows.filter(item => item.priority >= 3).length },
    { label: '已完成/关闭', value: rows.filter(item => item.status === 3 || item.status === 4).length },
  ]
})

async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
}

async function loadList() {
  loading.value = true
  try {
    const res = await getRequirementListApi({ ...query })
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.current = 1
  loadList()
}

function handleReset() {
  query.projectId = null
  query.title = ''
  query.current = 1
  loadList()
}

function openForm(row = null) {
  currentRow.value = row
  if (row) {
    Object.assign(form, {
      projectId: row.projectId,
      title: row.title,
      description: row.description,
      priority: row.priority,
      status: row.status,
    })
  } else {
    Object.assign(form, { projectId: query.projectId, title: '', description: '', priority: 2, status: 1 })
  }
  formVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (currentRow.value) {
      await updateRequirementApi(currentRow.value.id, { ...form })
      ElMessage.success('更新成功')
    } else {
      await createRequirementApi({ ...form })
      ElMessage.success('创建成功')
    }
    formVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除需求「${row.title}」？`, '警告', { type: 'warning' })
  await deleteRequirementApi(row.id)
  ElMessage.success('删除成功')
  loadList()
}

function goDetail(row) {
  router.push({ name: 'RequirementDetail', params: { id: row.id } })
}

onMounted(async () => {
  await loadProjects()
  await loadList()
})
</script>

<style scoped>
.requirement-list { min-height: 100%; }
.summary-grid {
  margin-top: 12px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px;
}
.summary-card {
  min-height: 96px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: var(--bg-panel-soft);
  border-color: var(--border-soft);
}
.summary-label {
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 560;
}
.summary-value {
  margin-top: 10px;
  font-size: 28px;
  font-weight: 720;
  color: var(--text-strong);
  letter-spacing: -.03em;
}
</style>

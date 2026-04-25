<template>
  <div class="project-list">
    <div class="page-header">
      <h2>项目管理</h2>
      <p class="text-muted">维护项目基础信息、状态和周期，作为需求、用例、计划和缺陷的归属入口。</p>
    </div>

    <!-- 搜索区域 -->
    <div class="page-card">
      <el-form :model="query" inline>
        <el-form-item label="项目名称">
          <el-input
            v-model="query.name"
            placeholder="请输入项目名称"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:120px" @change="handleSearch">
            <el-option label="进行中" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已归档" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 操作区域 -->
    <div class="flex-between" style="margin: 12px 0">
      <el-button type="primary" :icon="Plus" @click="openForm()">新建项目</el-button>
      <span class="text-muted">共 {{ total }} 个项目</span>
    </div>

    <!-- 卡片列表 -->
    <div class="project-grid">
      <div v-for="item in tableData" :key="item.id" class="project-card">
        <div class="project-card-header">
          <div class="project-name">{{ item.name }}</div>
          <el-tag :type="statusType(item.status)" size="small">{{ statusLabel(item.status) }}</el-tag>
        </div>
        <div class="project-code text-muted">编码：{{ item.code }}</div>
        <div class="project-desc text-muted" style="margin:8px 0;min-height:36px">
          {{ item.description || '暂无描述' }}
        </div>
        <div class="project-dates text-muted" style="font-size:12px">
          <span v-if="item.startDate">{{ item.startDate }}</span>
          <span v-if="item.startDate && item.endDate"> ~ </span>
          <span v-if="item.endDate">{{ item.endDate }}</span>
        </div>
        <div class="project-actions">
          <el-button link type="primary" @click="goDetail(item)">详情</el-button>
          <el-button link type="primary" @click="openForm(item)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(item)">删除</el-button>
        </div>
      </div>
      <el-empty v-if="!loading && !tableData.length" description="暂无项目，请新建" style="grid-column:1/-1" />
    </div>

    <!-- 分页 -->
    <div style="display:flex;justify-content:flex-end;margin-top:16px">
      <el-pagination
        v-model:current-page="query.current"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[12, 24, 48]"
        layout="total, sizes, prev, pager, next"
        @change="loadList"
      />
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="formVisible" :title="currentRow ? '编辑项目' : '新建项目'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="项目名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入项目名称" />
        </el-form-item>
        <el-form-item label="项目编码" prop="code">
          <el-input v-model="form.code" placeholder="如 PROJ-01" :disabled="!!currentRow" />
        </el-form-item>
        <el-form-item label="项目描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入项目描述" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option label="进行中" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已归档" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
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
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getProjectListApi, createProjectApi, updateProjectApi, deleteProjectApi } from '@/api/project'

const router = useRouter()

// ---- 搜索 ----
const query = reactive({ name: '', status: null, current: 1, size: 12 })
const loading   = ref(false)
const total     = ref(0)
const tableData = ref([])

async function loadList() {
  loading.value = true
  try {
    const res = await getProjectListApi({ ...query })
    tableData.value = res.records || []
    total.value     = res.total   || 0
  } finally {
    loading.value = false
  }
}
function handleSearch() { query.current = 1; loadList() }
function handleReset()  { query.name = ''; query.status = null; query.current = 1; loadList() }
function goDetail(row) { router.push({ name: 'ProjectDetail', params: { id: row.id } }) }

// ---- 新增/编辑 ----
const formVisible = ref(false)
const currentRow  = ref(null)
const saving      = ref(false)
const formRef     = ref()
const form = reactive({ name: '', code: '', description: '', status: 1, startDate: null, endDate: null })

const rules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入项目编码', trigger: 'blur' }],
}

function openForm(row = null) {
  currentRow.value = row
  if (row) {
    Object.assign(form, { name: row.name, code: row.code, description: row.description,
      status: row.status, startDate: row.startDate, endDate: row.endDate })
  } else {
    Object.assign(form, { name: '', code: '', description: '', status: 1, startDate: null, endDate: null })
  }
  formVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (currentRow.value) {
      await updateProjectApi(currentRow.value.id, { ...form })
      ElMessage.success('更新成功')
    } else {
      await createProjectApi({ ...form })
      ElMessage.success('创建成功')
    }
    formVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

// ---- 删除 ----
async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除项目「${row.name}」？`, '警告', { type: 'warning' })
  await deleteProjectApi(row.id)
  ElMessage.success('删除成功')
  loadList()
}

// ---- 标签映射 ----
const statusLabel = (v) => ({ 1: '进行中', 2: '已完成', 0: '已归档' })[v] ?? v
const statusType  = (v) => ({ 1: 'success', 2: 'info',   0: 'warning' })[v] ?? ''

onMounted(loadList)
</script>

<style lang="scss" scoped>
.project-list { min-height: 100%; }
.project-list > .page-card:first-of-type {
  margin-bottom: 14px;
}
.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(292px, 1fr));
  gap: 14px;
}
.project-card {
  background: var(--bg-panel);
  border: 1px solid var(--border-soft);
  border-radius: 16px;
  padding: 18px;
  box-shadow: var(--shadow-card);
  display: flex;
  flex-direction: column;
  min-height: 186px;
  transition: border-color .18s ease, transform .18s ease, box-shadow .18s ease;
  &:hover {
    transform: translateY(-2px);
    border-color: #d5cfc3;
    box-shadow: 0 14px 32px rgba(31, 41, 55, .07);
  }
  .project-card-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 8px;
  }
  .project-name {
    font-size: 16px;
    font-weight: 660;
    color: var(--text-strong);
    line-height: 1.35;
  }
  .project-code { font-size: 12px; color: var(--text-subtle); }
  .project-desc {
    flex: 1;
    color: var(--text-muted);
    line-height: 1.62;
  }
  .project-actions {
    margin-top: 14px;
    display: flex;
    gap: 4px;
    border-top: 1px solid var(--border-light);
    padding-top: 9px;
  }
}
</style>

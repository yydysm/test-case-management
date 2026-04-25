<template>
  <div class="testcase-list">
    <div class="page-header">
      <h2>用例管理</h2>
      <p class="text-muted">围绕项目沉淀可复用的测试用例，支持导入、导出、复制和详情追踪。</p>
    </div>

    <!-- 搜索区域 -->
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

        <el-form-item label="用例名称">
          <el-input
            v-model="query.title"
            placeholder="请输入用例名称"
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

    <!-- 操作区域 -->
    <div class="flex-between" style="margin: 12px 0">
      <div class="flex gap-8">
        <el-button type="primary" :icon="Plus" @click="openForm()">新建用例</el-button>
        <el-button :icon="Upload" @click="importVisible = true">导入 Excel</el-button>
        <el-button :icon="Download" :loading="exporting" @click="handleExport">导出 Excel</el-button>
      </div>
      <span class="text-muted">共 {{ total }} 条记录</span>
    </div>

    <!-- 列表区域 -->
    <div class="page-card">
      <el-table v-loading="loading" :data="tableData" row-key="id">
        <el-table-column prop="caseNo" label="用例编号" width="110" />
        <el-table-column prop="title" label="用例名称" min-width="220" show-overflow-tooltip />
        <el-table-column label="项目" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            {{ projectName(row.projectId) }}
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="priorityType(row.priority)" size="small">
              {{ priorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">{{ caseTypeLabel(row.caseType) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button link type="success" @click="handleCopy(row)">复制</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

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

    <!-- 新增/编辑弹窗 -->
    <TestCaseFormDialog
      v-model="formVisible"
      :row="currentRow"
      :project-id="query.projectId"
      @saved="loadList"
    />

    <!-- 导入弹窗 -->
    <el-dialog v-model="importVisible" title="导入测试用例" width="480px" :close-on-click-modal="false">
      <div style="padding: 0 8px">
        <el-alert
          title="请先选择所属项目，再上传符合模板格式的 .xlsx 文件"
          type="info"
          :closable="false"
          style="margin-bottom: 16px"
        />
        <el-form label-width="80px">
          <el-form-item label="所属项目" required>
            <el-select
              v-model="importProjectId"
              placeholder="请选择项目"
              filterable
              style="width: 100%"
            >
              <el-option
                v-for="item in projectOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="Excel 文件" required>
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :limit="1"
              accept=".xlsx,.xls"
              drag
              :on-change="handleImportFileChange"
              :on-remove="handleImportFileRemove"
              :on-exceed="() => ElMessage.warning('只能上传一个文件')"
            >
              <template #default>
                <el-icon style="font-size: 36px; color: #3b6cf4"><UploadFilled /></el-icon>
                <p style="margin-top:8px;color:var(--text-muted)">拖拽文件到此处，或 <em style="color:var(--color-primary)">点击上传</em></p>
                <p style="font-size:12px;color:#909399">仅支持 .xlsx / .xls 格式</p>
              </template>
            </el-upload>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="handleImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Upload, Download, UploadFilled } from '@element-plus/icons-vue'
import { getTestCaseListApi, deleteTestCaseApi, copyTestCaseApi, exportTestCaseApi, importTestCaseApi } from '@/api/testcase'
import { getProjectListApi } from '@/api/project'
import TestCaseFormDialog from './TestCaseFormDialog.vue'

const router = useRouter()

// ---- 搜索参数 ----
const query = reactive({
  projectId: null,
  title: '',
  current: 1,
  size: 20,
})

// ---- 列表数据 ----
const loading    = ref(false)
const total      = ref(0)
const tableData  = ref([])

// ---- 项目下拉 ----
const projectOptions = ref([])

/** 通过 projectId 显示项目名称 */
const projectName = (id) =>
  projectOptions.value.find(p => p.id === id)?.name || id

/** 加载项目下拉 */
async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
}

/** 加载用例列表 */
async function loadList() {
  loading.value = true
  try {
    const res = await getTestCaseListApi({ ...query })
    tableData.value = res.records || []
    total.value     = res.total   || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() { query.current = 1; loadList() }
function handleReset()  {
  query.projectId = null
  query.title     = ''
  query.current   = 1
  loadList()
}

// ---- 新增/编辑 ----
const formVisible = ref(false)
const currentRow  = ref(null)

function openForm(row = null) {
  currentRow.value  = row
  formVisible.value = true
}

function goDetail(row) {
  router.push({ name: 'TestCaseDetail', params: { id: row.id } })
}

// ---- 导出 ----
const exporting = ref(false)
async function handleExport() {
  exporting.value = true
  try {
    const blob = await exportTestCaseApi({ ...query })
    const url  = URL.createObjectURL(blob)
    const a    = Object.assign(document.createElement('a'), {
      href: url,
      download: `测试用例_${new Date().toLocaleDateString('zh-CN').replace(/\//g, '')}.xlsx`,
    })
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } finally {
    exporting.value = false
  }
}

// ---- 导入 ----
const importVisible   = ref(false)
const importProjectId = ref(null)
const importFile      = ref(null)
const importing       = ref(false)
const uploadRef       = ref()

function handleImportFileChange(uploadFile) {
  importFile.value = uploadFile?.raw || null
}

function handleImportFileRemove() {
  importFile.value = null
}

async function handleImport() {
  if (!importProjectId.value) { ElMessage.warning('请选择所属项目'); return }
  if (!importFile.value)      { ElMessage.warning('请先选择要导入的文件'); return }

  importing.value = true
  try {
    const res = await importTestCaseApi(importProjectId.value, importFile.value)
    // res 可能是字符串（成功）或包含 errors 的对象
    if (res?.errors?.length) {
      ElMessage.warning(`导入完成，${res.errors.length} 行存在错误：${res.errors.slice(0,3).join('；')}`)
    } else {
      ElMessage.success('导入成功')
    }
    importVisible.value = false
    importProjectId.value = null
    importFile.value = null
    uploadRef.value?.clearFiles()
    loadList()
  } finally {
    importing.value = false
  }
}

// ---- 复制 ----
async function handleCopy(row) {
  await ElMessageBox.confirm(
    `确认复制用例「${row.title}」？将生成一个新的草稿副本。`,
    '提示', { type: 'info', confirmButtonText: '确认复制', cancelButtonText: '取消' }
  )
  await copyTestCaseApi(row.id)
  ElMessage.success(`用例「${row.title}-副本」创建成功`)
  loadList()
}

// ---- 删除 ----
async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确认删除用例「${row.title}」？此操作不可恢复。`,
    '警告', { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  )
  await deleteTestCaseApi(row.id)
  ElMessage.success('删除成功')
  loadList()
}

// ---- 标签映射 ----
const priorityLabel  = (v) => ({ 1:'低',2:'中',3:'高',4:'紧急' })[v] ?? v
const priorityType   = (v) => ({ 1:'info',2:'',3:'warning',4:'danger' })[v] ?? ''
const statusLabel    = (v) => ({ 1:'草稿',2:'待评审',3:'已通过',4:'已废弃' })[v] ?? v
const statusType     = (v) => ({ 1:'info',2:'warning',3:'success',4:'danger' })[v] ?? ''
const caseTypeLabel  = (v) => ({ 1:'功能',2:'性能',3:'接口',4:'UI' })[v] ?? v

onMounted(async () => {
  await loadProjects()
  await loadList()
})
</script>

<style lang="scss" scoped>
.testcase-list {
  min-height: 100%;
}
.testcase-list > .page-card:first-of-type {
  margin-bottom: 14px;
}
.testcase-list :deep(.el-table) {
  font-size: 13.5px;
}
.testcase-list :deep(.el-table .el-button.is-link) {
  padding: 4px 6px;
  border-radius: 7px;
}
</style>

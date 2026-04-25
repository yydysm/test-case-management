<template>
  <div class="project-detail page-card" v-loading="loading">
    <div class="header-row" v-if="project">
      <div>
        <h3>{{ project.name }}</h3>
        <div class="sub">编码：{{ project.code }} · {{ statusText(project.status) }}</div>
      </div>
      <el-button @click="goBack">返回</el-button>
    </div>

    <el-row :gutter="16" style="margin-bottom: 16px" v-if="project">
      <el-col :span="12"><div class="info-item"><span>开始日期：</span>{{ project.startDate || '-' }}</div></el-col>
      <el-col :span="12"><div class="info-item"><span>结束日期：</span>{{ project.endDate || '-' }}</div></el-col>
      <el-col :span="24" style="margin-top:8px"><div class="info-item"><span>描述：</span>{{ project.description || '暂无' }}</div></el-col>
    </el-row>

    <div class="member-head">
      <h4>项目成员</h4>
      <div>
        <el-button type="primary" size="small" @click="openAddMember">添加成员</el-button>
      </div>
    </div>

    <el-table :data="members" row-key="id">
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column prop="realName" label="姓名" width="140" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column label="角色" width="140">
        <template #default="{ row }">
          <el-tag size="small">{{ row.role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="joinedAt" label="加入时间" width="180" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="danger" @click="removeMember(row)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="memberDialogVisible" title="添加项目成员" width="460px">
      <el-form label-width="90px">
        <el-form-item label="选择用户" required>
          <el-select v-model="memberForm.userId" filterable placeholder="请选择用户" style="width:100%">
            <el-option v-for="u in candidates" :key="u.id" :label="`${u.username}（${u.realName || '未设置'}）`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="成员角色" required>
          <el-select v-model="memberForm.role" style="width:100%">
            <el-option label="TESTER" value="TESTER" />
            <el-option label="DEVELOPER" value="DEVELOPER" />
            <el-option label="VIEWER" value="VIEWER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="memberDialogVisible=false">取消</el-button>
        <el-button type="primary" :loading="savingMember" @click="submitAddMember">确认添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getProjectDetailApi,
  getProjectMembersApi,
  getProjectMemberCandidatesApi,
  addProjectMemberApi,
  removeProjectMemberApi,
} from '@/api/project'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id

const loading = ref(false)
const project = ref(null)
const members = ref([])

const memberDialogVisible = ref(false)
const savingMember = ref(false)
const candidates = ref([])
const memberForm = reactive({ userId: null, role: 'TESTER' })

const statusText = (v) => ({ 1: '进行中', 2: '已完成', 0: '已归档' }[v] || '-')

async function loadAll() {
  loading.value = true
  try {
    const [p, m] = await Promise.all([
      getProjectDetailApi(projectId),
      getProjectMembersApi(projectId),
    ])
    project.value = p
    members.value = m || []
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push({ name: 'ProjectList' })
}

async function openAddMember() {
  memberForm.userId = null
  memberForm.role = 'TESTER'
  candidates.value = await getProjectMemberCandidatesApi(projectId)
  memberDialogVisible.value = true
}

async function submitAddMember() {
  if (!memberForm.userId) {
    ElMessage.warning('请选择用户')
    return
  }
  savingMember.value = true
  try {
    await addProjectMemberApi(projectId, { ...memberForm })
    ElMessage.success('成员添加成功')
    memberDialogVisible.value = false
    await loadAll()
  } finally {
    savingMember.value = false
  }
}

async function removeMember(row) {
  await ElMessageBox.confirm(`确认移除成员 ${row.username}？`, '提示', { type: 'warning' })
  await removeProjectMemberApi(projectId, row.userId)
  ElMessage.success('移除成功')
  await loadAll()
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  h3 { margin: 0; }
  .sub { color: var(--text-muted); margin-top: 6px; }
}
.info-item { color: var(--text-main); }
.info-item span { color: var(--text-muted); }
.member-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 10px 0;
}
</style>

<template>
  <div class="main-layout">
    <!-- 左侧菜单栏 -->
    <aside class="sidebar" :class="{ collapsed: isCollapsed }">
      <!-- Logo -->
      <div class="sidebar-logo">
        <span class="logo-icon">✦</span>
        <span v-show="!isCollapsed" class="logo-text">{{ userStore.realName || userStore.username }}，欢迎您</span>
      </div>

      <!-- 导航菜单 -->
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapsed"
        :collapse-transition="false"
        background-color="transparent"
        text-color="#94a3b8"
        active-text-color="#ffffff"
        router
      >
        <el-menu-item
          v-for="item in menuItems"
          :key="item.path"
          :index="item.path"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </el-menu>

      <!-- 折叠按钮 -->
      <div class="collapse-btn" @click="isCollapsed = !isCollapsed">
        <el-icon>
          <component :is="isCollapsed ? 'Expand' : 'Fold'" />
        </el-icon>
      </div>
    </aside>

    <!-- 右侧主区域 -->
    <div class="main-container">
      <!-- 顶部导航栏 -->
      <header class="topbar">
        <div class="topbar-left">
          <!-- 面包屑 -->
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="topbar-right">
          <!-- 忘记密码申请通知（仅ADMIN可见） -->
          <template v-if="userStore.isAdmin">
            <el-button plain style="margin-right:12px" @click="openUserManage">用户管理</el-button>
            <el-popover
              placement="bottom-end"
              :width="360"
              trigger="click"
              @show="loadResetRequests"
            >
              <template #reference>
                <el-badge :value="resetCount || 0" :hidden="resetCount === 0" type="danger">
                  <el-button :icon="Bell" circle plain style="margin-right:12px" />
                </el-badge>
              </template>
              <div class="reset-panel">
                <div class="reset-panel__title">忘记密码申请</div>
                <div v-if="resetRequests.length === 0" class="reset-panel__empty">暂无待处理申请</div>
                <div
                  v-for="req in resetRequests"
                  :key="req.id"
                  class="reset-panel__item"
                >
                  <div class="reset-panel__info">
                    <span class="name">{{ req.realName }}</span>
                    <span class="account">（{{ req.username }}）</span>
                    <span class="time">{{ formatTime(req.createdAt) }}</span>
                  </div>
                  <el-button
                    size="small"
                    type="primary"
                    :loading="handlingId === req.id"
                    @click="handleResetPwd(req)"
                  >重置密码</el-button>
                </div>
              </div>
            </el-popover>
          </template>

          <el-button
            class="theme-toggle"
            :icon="isDarkTheme ? Sunny : Moon"
            circle
            plain
            :title="isDarkTheme ? '切换为日间模式' : '切换为夜间模式'"
            @click="toggleTheme"
          />

          <!-- 用户信息 -->
          <el-dropdown @command="handleCommand">
            <div class="user-info">
              <el-avatar :size="32" :src="userStore.avatar" :icon="UserFilled" />
              <span class="username">{{ userStore.realName || userStore.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- 内容区域 -->
      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <keep-alive :include="cachedViews">
              <component :is="Component" />
            </keep-alive>
          </transition>
        </router-view>
      </main>
    </div>

    <!-- 个人信息弹窗 -->
    <el-dialog v-model="profileVisible" title="个人信息" width="480px" :close-on-click-modal="false">
      <el-form ref="profileFormRef" :model="profileForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input :value="userStore.username" disabled />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="profileForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="profileSaving" @click="handleProfileSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="passwordVisible" title="修改密码" width="420px" :close-on-click-modal="false">
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（不少于6位）" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="handlePasswordSave">确认修改</el-button>
      </template>
    </el-dialog>
    <!-- 用户管理弹窗 -->
    <el-dialog v-model="userManageVisible" title="用户管理" width="920px" :close-on-click-modal="false">
      <div class="user-manage-toolbar">
        <el-input
          v-model="userQuery.keyword"
          placeholder="搜索用户名、姓名或邮箱"
          clearable
          style="width: 260px"
          @keyup.enter="loadAdminUsers"
          @clear="loadAdminUsers"
        />
        <el-button type="primary" @click="loadAdminUsers">查询</el-button>
        <el-button @click="openCreateUser">新增成员</el-button>
      </div>

      <el-table v-loading="userLoading" :data="adminUsers" row-key="id" max-height="420">
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag size="small">{{ roleText(row.roles?.[0]) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="danger"
              :disabled="row.id === userStore.userInfo?.id"
              @click="handleDeleteUser(row)"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="user-manage-pager">
        <el-pagination
          v-model:current-page="userQuery.current"
          v-model:page-size="userQuery.size"
          :total="userTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @change="loadAdminUsers"
        />
      </div>
    </el-dialog>

    <!-- 新增成员弹窗 -->
    <el-dialog v-model="createUserVisible" title="新增成员" width="520px" :close-on-click-modal="false">
      <el-form ref="createUserFormRef" :model="createUserForm" :rules="createUserRules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createUserForm.username" placeholder="请输入登录用户名" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="createUserForm.password" type="password" show-password placeholder="请输入初始密码（不少于6位）" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="createUserForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="createUserForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createUserForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="createUserForm.roleCode" placeholder="请选择角色" style="width:100%">
            <el-option
              v-for="role in roleOptions"
              :key="role.roleCode"
              :label="roleText(role.roleCode)"
              :value="role.roleCode"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createUserVisible = false">取消</el-button>
        <el-button type="primary" :loading="creatingUser" @click="handleCreateUser">确认新增</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Odometer, Folder, Tickets, Document, WarningFilled, DataLine, Calendar, Timer,
  Expand, Fold, ArrowDown, UserFilled, Bell, Moon, Sunny,
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { updatePasswordApi } from '@/api/auth'
import { getPendingResetRequestsApi, getPendingResetCountApi, handleResetRequestApi } from '@/api/passwordReset'
import { createAdminUserApi, deleteAdminUserApi, getAdminRoleListApi, getAdminUserListApi } from '@/api/adminUser'
import request from '@/utils/request'

const route      = useRoute()
const router     = useRouter()
const userStore  = useUserStore()

// 是否是管理员
const isAdmin = computed(() => userStore.isAdmin)

// ---- 忘记密码通知 ----
const resetCount    = ref(0)
const resetRequests = ref([])
const handlingId    = ref(null)

async function loadResetCount() {
  if (!isAdmin.value) return
  try {
    const res = await getPendingResetCountApi()
    resetCount.value = Number(res) || 0
  } catch {}
}

async function loadResetRequests() {
  try {
    const res = await getPendingResetRequestsApi()
    resetRequests.value = Array.isArray(res) ? res : []
    resetCount.value = resetRequests.value.length
  } catch {}
}

async function handleResetPwd(req) {
  try {
    await ElMessageBox.confirm(
      `确认将「${req.realName}」的密码重置为其真实姓名小写拼音？`,
      '重置密码',
      { type: 'warning', confirmButtonText: '确认重置', cancelButtonText: '取消' }
    )
    handlingId.value = req.id
    const newPwd = await handleResetRequestApi(req.id)
    ElMessage.success(`密码已重置为：${newPwd}`)
    await loadResetRequests()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  } finally {
    handlingId.value = null
  }
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

onMounted(() => { loadResetCount() })

// ---- 主题切换 ----
const THEME_KEY = 'project_manage_theme'
const isDarkTheme = ref(localStorage.getItem(THEME_KEY) === 'dark')

function applyTheme() {
  document.documentElement.setAttribute('data-theme', isDarkTheme.value ? 'dark' : 'light')
}

function toggleTheme() {
  isDarkTheme.value = !isDarkTheme.value
  localStorage.setItem(THEME_KEY, isDarkTheme.value ? 'dark' : 'light')
  applyTheme()
}

applyTheme()

// ---- 用户管理 ----
const userManageVisible = ref(false)
const createUserVisible = ref(false)
const userLoading = ref(false)
const creatingUser = ref(false)
const adminUsers = ref([])
const roleOptions = ref([])
const userTotal = ref(0)
const createUserFormRef = ref()
const userQuery = ref({ keyword: '', current: 1, size: 10 })
const createUserForm = ref({
  username: '',
  password: '',
  realName: '',
  email: '',
  phone: '',
  roleCode: 'TESTER',
})

const createUserRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' },
             { min: 6, message: '密码不能少于6位', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  email: [{ required: true, message: '请输入邮箱', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

const roleTextMap = {
  ADMIN: '超级管理员',
  TESTER: '测试工程师',
  DEVELOPER: '开发工程师',
  VIEWER: '访客',
}
const roleText = (roleCode) => roleTextMap[roleCode] || roleCode || '-'

async function openUserManage() {
  userManageVisible.value = true
  await Promise.all([loadRoleOptions(), loadAdminUsers()])
}

async function loadRoleOptions() {
  roleOptions.value = await getAdminRoleListApi()
}

async function loadAdminUsers() {
  userLoading.value = true
  try {
    const res = await getAdminUserListApi({ ...userQuery.value })
    adminUsers.value = res.records || []
    userTotal.value = res.total || 0
  } finally {
    userLoading.value = false
  }
}

function openCreateUser() {
  createUserForm.value = {
    username: '',
    password: '',
    realName: '',
    email: '',
    phone: '',
    roleCode: 'TESTER',
  }
  createUserFormRef.value?.clearValidate()
  createUserVisible.value = true
}

async function handleCreateUser() {
  const valid = await createUserFormRef.value?.validate().catch(() => false)
  if (!valid) return
  creatingUser.value = true
  try {
    await createAdminUserApi({ ...createUserForm.value })
    ElMessage.success('成员账号已创建')
    createUserVisible.value = false
    await loadAdminUsers()
  } finally {
    creatingUser.value = false
  }
}

async function handleDeleteUser(row) {
  await ElMessageBox.confirm(
    `确认彻底删除成员「${row.realName || row.username}」？删除后该账号将被销毁且无法登录。`,
    '删除成员账号',
    { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  )
  await deleteAdminUserApi(row.id)
  ElMessage.success('成员账号已删除')
  await loadAdminUsers()
}

// 菜单折叠状态
const isCollapsed = ref(false)

// 当前激活菜单
const activeMenu = computed(() => '/' + route.path.split('/')[1])

// 当前页面标题（面包屑）
const currentTitle = computed(() => route.meta?.title)

// 需要缓存的视图
const cachedViews = ref(['ProjectListView', 'RequirementListView', 'TestCaseListView', 'DefectListView', 'PlanListView', 'ExecutionListView'])

// 左侧菜单配置
const menuItems = [
  { path: '/dashboard',    title: '工作台',   icon: Odometer      },
  { path: '/projects',     title: '项目管理', icon: Folder        },
  { path: '/requirements', title: '需求管理', icon: Tickets       },
  { path: '/test-cases',   title: '用例管理', icon: Document      },
  { path: '/plans',        title: '测试计划', icon: Calendar      },
  { path: '/executions',   title: '测试执行', icon: Timer         },
  { path: '/defects',      title: '缺陷管理', icon: WarningFilled },
  { path: '/reports',      title: '统计报表', icon: DataLine      },
]

// 顶部下拉菜单命令处理
async function handleCommand(command) {
  if (command === 'logout') {
    await ElMessageBox.confirm('确认退出登录？', '提示', {
      confirmButtonText: '确认',
      cancelButtonText:  '取消',
      type: 'warning',
    })
    await userStore.logout()
    router.push({ name: 'Login' })
  } else if (command === 'profile') {
    openProfile()
  } else if (command === 'password') {
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
    passwordVisible.value = true
  }
}

// ---- 个人信息 ----
const profileVisible = ref(false)
const profileSaving  = ref(false)
const profileFormRef = ref()
const profileForm    = ref({ realName: '', email: '', phone: '' })

function openProfile() {
  profileForm.value = {
    realName: userStore.userInfo?.realName || '',
    email:    userStore.userInfo?.email    || '',
    phone:    userStore.userInfo?.phone    || '',
  }
  profileVisible.value = true
}

async function handleProfileSave() {
  profileSaving.value = true
  try {
    await request.put('/auth/profile', profileForm.value)
    userStore.userInfo = { ...userStore.userInfo, ...profileForm.value }
    localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
    ElMessage.success('个人信息已更新')
    profileVisible.value = false
  } finally {
    profileSaving.value = false
  }
}

// ---- 修改密码 ----
const passwordVisible = ref(false)
const passwordSaving  = ref(false)
const passwordFormRef = ref()
const passwordForm    = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const passwordRules = {
  oldPassword:     [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword:     [{ required: true, message: '请输入新密码', trigger: 'blur' },
                    { min: 6, message: '密码不能少于6位', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请确认新密码', trigger: 'blur' },
                    { validator: (rule, val, cb) => {
                        if (val !== passwordForm.value.newPassword) cb(new Error('两次密码不一致'))
                        else cb()
                      }, trigger: 'blur' }],
}

async function handlePasswordSave() {
  const valid = await passwordFormRef.value?.validate().catch(() => false)
  if (!valid) return
  passwordSaving.value = true
  try {
    await updatePasswordApi({
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword,
    })
    ElMessage.success('密码修改成功，请重新登录')
    passwordVisible.value = false
    setTimeout(async () => {
      await userStore.logout()
      router.push({ name: 'Login' })
    }, 1500)
  } finally {
    passwordSaving.value = false
  }
}
</script>

<style lang="scss" scoped>
.main-layout {
  display: flex;
  height: 100vh;
  background: var(--bg-page);
}

.user-manage-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.user-manage-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.sidebar {
  width: var(--sidebar-width);
  min-width: var(--sidebar-width);
  height: 100vh;
  background: var(--bg-sidebar);
  border-right: 1px solid var(--border-soft);
  display: flex;
  flex-direction: column;
  transition: width .22s ease, min-width .22s ease;
  overflow: hidden;

  &.collapsed {
    width: 70px;
    min-width: 70px;
  }

  .sidebar-logo {
    height: var(--header-height);
    display: flex;
    align-items: center;
    padding: 0 20px;
    gap: 12px;
    border-bottom: 1px solid var(--border-light);
    flex-shrink: 0;

    .logo-icon {
      width: 30px;
      height: 30px;
      border-radius: 10px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      background: #1f2937;
      color: #fffdf8;
      font-size: 16px;
      flex-shrink: 0;
    }
    .logo-text {
      font-size: 18px;
      font-weight: 700;
      color: var(--text-strong);
      white-space: nowrap;
      letter-spacing: -.02em;
    }
  }

  :deep(.el-menu) {
    border-right: none;
    flex: 1;
    padding: 14px 12px;
    background: transparent;

    .el-menu-item {
      position: relative;
      height: 40px;
      line-height: 40px;
      margin: 3px 0;
      padding: 0 12px !important;
      border-radius: 10px;
      color: #6b7280;
      font-size: 14px;
      font-weight: 520;
      transition: background-color .18s ease, color .18s ease;

      .el-icon {
        color: #8792a2;
        font-size: 17px;
      }

      &:hover {
        background: var(--bg-nav-hover) !important;
        color: var(--text-strong) !important;
      }

      &.is-active {
        background: var(--color-primary-soft) !important;
        color: var(--color-primary) !important;
        font-weight: 640;

        .el-icon {
          color: var(--color-primary);
        }

        &::before {
          content: '';
          position: absolute;
          left: -12px;
          top: 10px;
          width: 3px;
          height: 20px;
          border-radius: 999px;
          background: var(--color-primary);
        }
      }
    }
  }

  .collapse-btn {
    height: 54px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #7b8494;
    cursor: pointer;
    border-top: 1px solid var(--border-light);
    flex-shrink: 0;
    transition: background-color .18s ease, color .18s ease;

    &:hover {
      color: var(--text-strong);
      background: var(--bg-nav-hover);
    }
  }
}

.main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.topbar {
  height: var(--header-height);
  background: var(--bg-topbar);
  border-bottom: 1px solid var(--border-soft);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  flex-shrink: 0;

  :deep(.el-breadcrumb__inner) {
    color: var(--text-muted);
    font-size: 13px;
  }
  :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
    color: var(--text-strong);
    font-weight: 620;
  }

  .topbar-right {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .theme-toggle {
    margin-right: 6px;
  }

  .user-info {
    display: flex;
    align-items: center;
    gap: 9px;
    cursor: pointer;
    padding: 6px 10px 6px 7px;
    border-radius: 999px;
    transition: background-color .18s ease;

    &:hover {
      background: var(--bg-nav-hover);
    }

    .username {
      font-size: 13.5px;
      color: var(--text-main);
      font-weight: 560;
    }
  }
}

.content {
  flex: 1;
  overflow-y: auto;
  padding: 24px 28px 30px;
}

.fade-enter-active,
.fade-leave-active  { transition: opacity .16s ease, transform .16s ease; }
.fade-enter-from,
.fade-leave-to      { opacity: 0; transform: translateY(4px); }

.reset-panel {
  &__title {
    font-size: 15px;
    font-weight: 650;
    color: var(--text-strong);
    margin-bottom: 12px;
    padding-bottom: 10px;
    border-bottom: 1px solid var(--border-light);
  }
  &__empty {
    text-align: center;
    color: var(--text-subtle);
    font-size: 13px;
    padding: 22px 0;
  }
  &__item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 11px 4px;
    border-bottom: 1px solid #f0ece3;
    gap: 10px;
    &:last-child { border-bottom: none; }
  }
  &__info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    flex: 1;
    min-width: 0;
    .name { font-size: 14px; font-weight: 600; color: var(--text-strong); }
    .account { font-size: 12px; color: var(--text-muted); }
    .time { font-size: 11px; color: var(--text-subtle); }
  }
}
</style>

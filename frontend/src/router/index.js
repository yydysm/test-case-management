import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import NProgress from 'nprogress'

// 路由懒加载
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { title: '登录', requiresAuth: false },
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('@/views/auth/ForgotPasswordView.vue'),
    meta: { title: '忘记密码', requiresAuth: false },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '工作台', icon: 'Odometer' },
      },
      {
        path: 'projects',
        name: 'ProjectList',
        component: () => import('@/views/project/ProjectListView.vue'),
        meta: { title: '项目管理', icon: 'Folder' },
      },
      {
        path: 'projects/:id',
        name: 'ProjectDetail',
        component: () => import('@/views/project/ProjectDetailView.vue'),
        meta: { title: '项目详情', hidden: true },
      },
      {
        path: 'requirements',
        name: 'RequirementList',
        component: () => import('@/views/requirement/RequirementListView.vue'),
        meta: { title: '需求管理', icon: 'Tickets' },
      },
      {
        path: 'requirements/:id',
        name: 'RequirementDetail',
        component: () => import('@/views/requirement/RequirementDetailView.vue'),
        meta: { title: '需求追溯', hidden: true },
      },
      {
        path: 'test-cases',
        name: 'TestCaseList',
        component: () => import('@/views/testcase/TestCaseListView.vue'),
        meta: { title: '用例管理', icon: 'Document' },
      },
      {
        path: 'test-cases/:id',
        name: 'TestCaseDetail',
        component: () => import('@/views/testcase/TestCaseDetailView.vue'),
        meta: { title: '用例详情', hidden: true },
      },
      {
        path: 'defects',
        name: 'DefectList',
        component: () => import('@/views/defect/DefectListView.vue'),
        meta: { title: '缺陷管理', icon: 'Bug' },
      },
      {
        path: 'defects/:id',
        name: 'DefectDetail',
        component: () => import('@/views/defect/DefectDetailView.vue'),
        meta: { title: '缺陷详情', hidden: true },
      },
      {
        path: 'reports',
        name: 'Report',
        component: () => import('@/views/report/ReportView.vue'),
        meta: { title: '统计报表', icon: 'DataLine' },
      },
      {
        path: 'plans',
        name: 'PlanList',
        component: () => import('@/views/plan/PlanListView.vue'),
        meta: { title: '测试计划', icon: 'Calendar' },
      },
      {
        path: 'executions',
        name: 'ExecutionList',
        component: () => import('@/views/execution/ExecutionListView.vue'),
        meta: { title: '测试执行', icon: 'Timer' },
      },
    ],
  },
  // 404
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在', requiresAuth: false },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

// -------------------- 路由守卫 --------------------
router.beforeEach((to, _from, next) => {
  NProgress.start()
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 测试用例管理平台` : '测试用例管理平台'

  const userStore = useUserStore()
  const requiresAuth = to.meta.requiresAuth !== false  // 默认需要认证

  if (requiresAuth && !userStore.isLoggedIn) {
    // 未登录，重定向到登录页，并记录目标路径
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else if (to.name === 'Login' && userStore.isLoggedIn) {
    // 已登录用户访问登录页，重定向到首页
    next({ name: 'Dashboard' })
  } else {
    next()
  }
})

router.afterEach(() => {
  NProgress.done()
})

export default router

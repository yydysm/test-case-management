<template>
  <div class="login-page">
    <div class="login-card">
      <!-- 标题 -->
      <div class="login-header">
        <span class="logo-icon">✦</span>
        <h1>Software Test Case Management Platform</h1>
        <p>软件测试用例管理平台</p>
      </div>

      <!-- 登录表单 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            size="large"
            :prefix-icon="User"
            clearable
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            size="large"
            :prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-button
          type="primary"
          size="large"
          :loading="loading"
          style="width:100%;margin-top:8px"
          @click="handleLogin"
        >
          登 录
        </el-button>

        <!-- 忘记密码 -->
        <div style="text-align:right;margin-top:12px">
          <el-button link type="primary" @click="router.push('/forgot-password')">
            忘记密码？
          </el-button>
        </div>
      </el-form>
    </div>

    <!-- 背景装饰 -->
    <div class="bg-decoration">
      <div class="circle c1"></div>
      <div class="circle c2"></div>
      <div class="circle c3"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router    = useRouter()
const route     = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码',   trigger: 'blur' },
             { min: 6,        message: '密码不少于6位', trigger: 'blur' }],
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    // 登录成功后跳转到目标页或首页
    const redirect = route.query.redirect || '/dashboard'
    router.push(redirect)
  } catch (e) {
    // 错误已由响应拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 50%, #0f172a 100%);
  position: relative;
  overflow: hidden;
}

.login-card {
  width: 400px;
  background: rgba(255, 255, 255, .97);
  border-radius: 16px;
  padding: 48px 40px;
  position: relative;
  z-index: 10;
  box-shadow: 0 25px 50px rgba(0, 0, 0, .4);

  .login-header {
    text-align: center;
    margin-bottom: 36px;

    .logo-icon {
      font-size: 36px;
      color: #3b6cf4;
      display: block;
      margin-bottom: 10px;
    }
    h1 {
      font-size: 24px;
      font-weight: 800;
      color: #0f172a;
      letter-spacing: -.4px;
      line-height: 1.18;
      margin: 0 auto 8px;
      max-width: 320px;
    }
    p {
      font-size: 13px;
      color: #64748b;
    }
  }
}

// 背景动态圆圈
.bg-decoration .circle {
  position: absolute;
  border-radius: 50%;
  opacity: .08;
  background: #3b6cf4;
  animation: float 8s ease-in-out infinite;
}
.c1 { width: 400px; height: 400px; top: -100px;  left: -100px;  animation-delay: 0s;  }
.c2 { width: 300px; height: 300px; bottom: -80px; right: -60px;  animation-delay: 3s;  }
.c3 { width: 200px; height: 200px; top: 40%;      left: 60%;     animation-delay: 6s;  }

@keyframes float {
  0%, 100% { transform: translateY(0) scale(1); }
  50%       { transform: translateY(-20px) scale(1.05); }
}
</style>

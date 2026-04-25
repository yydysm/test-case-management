<template>
  <div class="forgot-page">
    <div class="forgot-card">
      <div class="card-header">
        <span class="logo-icon">✦</span>
        <h2>忘记密码</h2>
        <p>请输入您的账号，申请将发送给超级管理员处理</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="handleSubmit">
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入您的账号（用户名）"
            size="large"
            :prefix-icon="User"
            clearable
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          :loading="loading"
          style="width:100%;margin-top:8px"
          @click="handleSubmit"
        >
          提交申请
        </el-button>

        <div style="text-align:center;margin-top:16px">
          <el-button link @click="router.push('/login')">返回登录</el-button>
        </div>
      </el-form>

      <!-- 成功提示 -->
      <div v-if="submitted" class="success-tip">
        <el-result
          icon="success"
          title="申请已提交"
          sub-title="请联系超级管理员处理，管理员会将您的密码重置为真实姓名的小写拼音"
        >
          <template #extra>
            <el-button type="primary" @click="router.push('/login')">返回登录</el-button>
          </template>
        </el-result>
      </div>
    </div>

    <div class="bg-decoration">
      <div class="circle c1"></div>
      <div class="circle c2"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User } from '@element-plus/icons-vue'
import { submitForgotPasswordApi } from '@/api/passwordReset'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const submitted = ref(false)

const form = reactive({ username: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }]
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await submitForgotPasswordApi(form.username)
    submitted.value = true
  } catch (e) {
    // 错误由拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.forgot-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 50%, #0f172a 100%);
  position: relative;
  overflow: hidden;
}

.forgot-card {
  width: 420px;
  background: rgba(255,255,255,.97);
  border-radius: 16px;
  padding: 48px 40px;
  position: relative;
  z-index: 10;
  box-shadow: 0 25px 50px rgba(0,0,0,.4);

  .card-header {
    text-align: center;
    margin-bottom: 32px;
    .logo-icon {
      font-size: 32px;
      color: #3b6cf4;
      display: block;
      margin-bottom: 10px;
    }
    h2 {
      font-size: 22px;
      font-weight: 800;
      color: #0f172a;
      margin-bottom: 8px;
    }
    p {
      font-size: 13px;
      color: #64748b;
      line-height: 1.6;
    }
  }
}

.success-tip {
  position: absolute;
  inset: 0;
  background: rgba(255,255,255,.97);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bg-decoration .circle {
  position: absolute;
  border-radius: 50%;
  opacity: .08;
  background: #3b6cf4;
  animation: float 8s ease-in-out infinite;
}
.c1 { width: 350px; height: 350px; top: -80px;   left: -80px;  animation-delay: 0s; }
.c2 { width: 250px; height: 250px; bottom: -60px; right: -50px; animation-delay: 3s; }

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50%       { transform: translateY(-20px); }
}
</style>

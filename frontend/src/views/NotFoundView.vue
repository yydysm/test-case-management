<template>
  <div class="not-found flex-center" style="height:100vh;flex-direction:column;gap:16px">
    <h1 style="font-size:80px;color:#3b6cf4">404</h1>
    <p style="color:#64748b">页面不存在</p>
    <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
  </div>
</template>

<template>
  <div class="container">
    <div class="row" style="margin: 200px auto 15px auto; text-align: center">
      <img src="/assets/img/sentinel-logo.png" alt="Sentinel Logo" style="max-height: 25%; max-width: 25%" />
    </div>
    <div class="row">
      <div class="col-md-4"></div>
      <div class="col-md-4">
        <el-form label-width="80px" @submit.prevent="handleLogin">
          <el-form-item label="用户">
            <el-input
              v-model="username"
              placeholder="请输入用户名"
              autofocus
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="password"
              type="password"
              placeholder="请输入密码"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <div class="row text-center" style="margin-top: 20px">
            <el-button type="success" size="small" @click="handleLogin" :loading="logging">
              登录
            </el-button>
            <el-button type="primary" size="small" @click="resetForm">清空</el-button>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const username = ref('')
const password = ref('')
const logging = ref(false)

async function handleLogin() {
  if (!username.value) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!password.value) {
    ElMessage.warning('请输入密码')
    return
  }

  logging.value = true
  try {
    const success = await authStore.login({
      username: username.value,
      password: password.value,
    })
    if (success) {
      router.push({ name: 'DashboardHome' })
    } else {
      ElMessage.error('登录失败')
    }
  } catch {
    ElMessage.error('登录失败')
  } finally {
    logging.value = false
  }
}

function resetForm() {
  username.value = ''
  password.value = ''
}
</script>

<style scoped>
.container {
  max-width: 1200px;
  margin: 0 auto;
}
</style>

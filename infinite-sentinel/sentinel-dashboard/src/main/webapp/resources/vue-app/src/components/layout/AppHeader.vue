<template>
  <div class="header">
    <nav class="navbar navbar-fixed-top navbar-inverse" role="navigation">
      <div class="navbar-brand">
        <span style="color: #fff; font-size: 26px">Sentinel 控制台 {{ dashboardVersion }}</span>
      </div>
      <ul class="nav navbar-nav navbar-right">
        <li v-if="showLogout">
          <a href="javascript:void(0);" @click="handleLogout" style="margin: 3px 15px 0 0">
            <el-icon><SwitchButton /></el-icon>&nbsp;注销
          </a>
        </li>
      </ul>
    </nav>
    <AppSidebar />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Cloudy, SwitchButton } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { versionApi } from '@/api/version'
import AppSidebar from './AppSidebar.vue'

const router = useRouter()
const authStore = useAuthStore()

const dashboardVersion = ref('')
const showLogout = ref(true)

onMounted(async () => {
  // Fetch version
  try {
    const res = await versionApi.getVersion()
    if (res.code === 0) {
      dashboardVersion.value = res.data
    }
  } catch {
    // ignore
  }

  // Check auth and determine logout visibility
  const session = localStorage.getItem('session_sentinel_admin')
  if (!session) {
    try {
      const res = await authStore.check()
      if (res) {
        const data = JSON.parse(localStorage.getItem('session_sentinel_admin') || '{}')
        showLogout.value = data.id !== 'FAKE_EMP_ID'
      } else {
        router.push({ name: 'Login' })
      }
    } catch {
      router.push({ name: 'Login' })
    }
  } else {
    try {
      const data = JSON.parse(session)
      showLogout.value = data.id !== 'FAKE_EMP_ID'
    } catch {
      localStorage.removeItem('session_sentinel_admin')
      router.push({ name: 'Login' })
    }
  }
})

async function handleLogout() {
  await authStore.logout()
  router.push({ name: 'Login' })
}
</script>

<style scoped lang="scss">
.header {
  .navbar {
    background-color: #337ab7;
    border-color: #337ab7;
    border-radius: 0;
    min-height: 50px;
  }

  .navbar-brand {
    padding: 10px 15px;
  }

  .nav > li > a {
    color: #ccc;
    padding: 15px 10px;

    &:hover {
      color: #fff;
      background-color: transparent;
    }
  }
}
</style>

<template>
  <div class="navbar-default sidebar" role="navigation" style="overflow-y: auto">
    <div class="sidebar-nav navbar-collapse">
      <ul class="nav in" id="side-menu">
        <!-- Search -->
        <li class="sidebar-search">
          <el-input
            v-model="searchApp"
            placeholder="应用名"
            clearable
            size="small"
          >
            <template #append>
              <el-button>搜索</el-button>
            </template>
          </el-input>
        </li>

        <!-- Home -->
        <li :class="{ active: currentRoute === 'DashboardHome' }">
          <router-link
            :to="{ name: 'DashboardHome' }"
            style="font-size: 16px"
          >
            <el-icon><Odometer /></el-icon>
            &nbsp;&nbsp;首页
          </router-link>
        </li>

        <!-- App list -->
        <li
          v-for="entry in filteredApps"
          :key="entry.app"
          :class="{ active: entry.active }"
        >
          <a
            href="javascript:void(0);"
            @click="toggleApp(entry)"
            style="font-size: 16px; word-break: break-word"
          >
            &nbsp;{{ entry.app }}
            <span class="fa arrow"></span>
            <span class="arrow">({{ entry.healthyCount }}/{{ entry.machines?.length || 0 }})</span>
          </a>

          <ul class="nav nav-second-level" v-show="entry.active">
            <!-- 实时监控 -->
            <li :class="{ active: currentRoute === 'Metric' && currentApp === entry.app }">
              <router-link :to="{ name: 'Metric', params: { app: entry.app } }">
                <el-icon><TrendCharts /></el-icon>&nbsp;&nbsp;实时监控
              </router-link>
            </li>

            <!-- 簇点链路 (非网关) -->
            <li
              v-if="!entry.isGateway"
              :class="{ active: currentRoute === 'Identity' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'Identity', params: { app: entry.app } }">
                <el-icon><List /></el-icon>&nbsp;&nbsp;簇点链路
              </router-link>
            </li>

            <!-- 请求链路 (网关) -->
            <li
              v-if="entry.isGateway"
              :class="{ active: currentRoute === 'GatewayIdentity' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'GatewayIdentity', params: { app: entry.app } }">
                <el-icon><Filter /></el-icon>&nbsp;&nbsp;请求链路
              </router-link>
            </li>

            <!-- API 管理 (网关) -->
            <li
              v-if="entry.isGateway"
              :class="{ active: currentRoute === 'GatewayApi' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'GatewayApi', params: { app: entry.app } }">
                <el-icon><PriceTag /></el-icon>&nbsp;&nbsp;API 管理
              </router-link>
            </li>

            <!-- 流控规则 (网关) -->
            <li
              v-if="entry.isGateway"
              :class="{ active: currentRoute === 'GatewayFlow' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'GatewayFlow', params: { app: entry.app } }">
                <el-icon><Filter /></el-icon>&nbsp;&nbsp;流控规则
              </router-link>
            </li>

            <!-- 流控规则V2 (网关) -->
            <li
              v-if="entry.isGateway"
              :class="{ active: currentRoute === 'FlowV2' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'FlowV2', params: { app: entry.app } }">
                <el-icon><Filter /></el-icon>&nbsp;&nbsp;流控规则V2
              </router-link>
            </li>

            <!-- 熔断规则 -->
            <li :class="{ active: currentRoute === 'Degrade' && currentApp === entry.app }">
              <router-link :to="{ name: 'Degrade', params: { app: entry.app } }">
                <el-icon><Lightning /></el-icon>&nbsp;&nbsp;熔断规则
              </router-link>
            </li>

            <!-- 热点规则 (非网关) -->
            <li
              v-if="!entry.isGateway"
              :class="{ active: currentRoute === 'ParamFlow' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'ParamFlow', params: { app: entry.app } }">
                <el-icon><Sunny /></el-icon>&nbsp;&nbsp;热点规则
              </router-link>
            </li>

            <!-- 系统规则 -->
            <li :class="{ active: currentRoute === 'System' && currentApp === entry.app }">
              <router-link :to="{ name: 'System', params: { app: entry.app } }">
                <el-icon><Lock /></el-icon>&nbsp;&nbsp;系统规则
              </router-link>
            </li>

            <!-- 授权规则 (非网关) -->
            <li
              v-if="!entry.isGateway"
              :class="{ active: currentRoute === 'Authority' && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'Authority', params: { app: entry.app } }">
                <el-icon><CircleCheck /></el-icon>&nbsp;&nbsp;授权规则
              </router-link>
            </li>

            <!-- 集群流控 (非网关) -->
            <li
              v-if="!entry.isGateway"
              :class="{ active: ['ClusterServerList', 'ClusterClientList', 'ClusterAssignManage', 'ClusterSingle'].includes(currentRoute) && currentApp === entry.app }"
            >
              <router-link :to="{ name: 'ClusterServerList', params: { app: entry.app } }">
                <el-icon><Cloudy /></el-icon>&nbsp;&nbsp;集群流控
              </router-link>
            </li>

            <!-- 机器列表 -->
            <li :class="{ active: currentRoute === 'Machine' && currentApp === entry.app }">
              <router-link :to="{ name: 'Machine', params: { app: entry.app } }">
                <el-icon><Monitor /></el-icon>&nbsp;&nbsp;机器列表
              </router-link>
            </li>
          </ul>
        </li>
      </ul>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import {
  Odometer,
  TrendCharts,
  List,
  Filter,
  PriceTag,
  Lightning,
  Sunny,
  Lock,
  CircleCheck,
  Cloudy,
  Monitor,
} from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { type AppInfo } from '@/api/app'

const route = useRoute()
const appStore = useAppStore()

const searchApp = ref('')

const currentRoute = computed(() => route.name as string)
const currentApp = computed(() => (route.params.app as string) || '')

const filteredApps = computed(() => {
  let result = appStore.apps.filter((app) => app.shown !== false)
  if (!searchApp.value) return result
  return result.filter((app) =>
    app.app?.includes(searchApp.value)
  )
})

// Auto-refresh app list every 5 seconds (matching original AngularJS behavior)
const APP_REFRESH_INTERVAL = 5000
let refreshTimer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  appStore.fetchApps()
  refreshTimer = setInterval(() => {
    appStore.fetchApps()
  }, APP_REFRESH_INTERVAL)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})

function toggleApp(entry: AppInfo) {
  // Toggle clicked app, collapse others
  appStore.apps.forEach((item) => {
    item.active = item === entry ? !item.active : false
  })
}

// Auto-expand the current app in sidebar on route change
watch(
  () => currentApp.value,
  (newApp) => {
    if (newApp) {
      appStore.apps.forEach((item) => {
        item.active = item.app === newApp
      })
    }
  },
  { immediate: true }
)
</script>

<style scoped lang="scss">
.sidebar {
  background-color: #f5f5f5;
  border-right: 1px solid #e7e7e7;
  width: 220px;
  position: fixed;
  left: 0;
  top: 50px;
  bottom: 0;
  overflow-y: auto;

  .sidebar-nav {
    padding: 0;
  }

  #side-menu {
    list-style: none;
    padding: 0;
    margin: 0;

    li {
      border-bottom: 1px solid #e7e7e7;

      a {
        color: #333;
        display: block;
        padding: 10px 15px;
        text-decoration: none;

        &:hover {
          background-color: #e7e7e7;
        }
      }

      &.active > a {
        background-color: #e7e7e7;
        color: #333;
      }
    }

    .sidebar-search {
      padding: 10px 15px;
    }

    .nav-second-level {
      list-style: none;
      padding: 0;
      margin: 0;
      background-color: #fff;

      li {
        border-bottom: 1px solid #f0f0f0;

        a {
          padding: 8px 15px 8px 30px;
          font-size: 13px;

          &:hover {
            background-color: #f0f0f0;
          }
        }

        &.active a {
          color: #409eff;
          background-color: #ecf5ff;
        }
      }
    }
  }
}

.arrow {
  font-size: 12px;
  color: #999;
}
</style>

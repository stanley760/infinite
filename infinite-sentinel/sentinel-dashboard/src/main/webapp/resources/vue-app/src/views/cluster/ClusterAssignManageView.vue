<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid" style="margin-top: 20px">
      <el-card>
        <template #header><span style="font-weight: bold">集群限流分配管理</span></template>
        <p style="color: #999; margin-bottom: 15px">在此页面可以管理应用的集群流控 Server 分配情况。</p>
        <el-table :data="clusterStates" stripe style="width: 100%" v-loading="loading">
          <el-table-column prop="ip" label="IP" width="140" />
          <el-table-column prop="port" label="Port" width="80" />
          <el-table-column label="模式" width="100">
            <template #default="{ row }">
              <el-tag :type="row.state?.mode === 2 ? 'success' : row.state?.mode === 1 ? 'warning' : 'info'">
                {{ ['未嵌入', 'Client', 'Server'][row.state?.mode] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="Server 信息" min-width="200">
            <template #default="{ row }">
              <span v-if="row.state?.mode === 1 && row.state?.clientConfig">
                → {{ row.state.clientConfig.serverHost }}:{{ row.state.clientConfig.serverPort }}
              </span>
              <span v-else-if="row.state?.mode === 2 && row.state?.serverConfig?.transport">
                Port: {{ row.state.serverConfig.transport.port }}
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { clusterConfigApi, type ClusterUniversalStatePairVO } from '@/api/cluster'

const route = useRoute()
const app = route.params.app as string

const clusterStates = ref<ClusterUniversalStatePairVO[]>([])
const loading = ref(false)

async function loadClusterStates() {
  loading.value = true
  try {
    const res = await clusterConfigApi.getState(app)
    if (res.code === 0 && res.data) { clusterStates.value = res.data } else { clusterStates.value = [] }
  } catch { clusterStates.value = [] }
  finally { loading.value = false }
}

onMounted(() => { loadClusterStates() })
</script>

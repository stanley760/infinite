<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid" style="margin-top: 20px">
      <el-card>
        <template #header><span style="font-weight: bold">集群 Server 列表</span></template>
        <el-table :data="serverStates" stripe style="width: 100%" v-loading="loading">
          <el-table-column prop="ip" label="IP" width="140" />
          <el-table-column prop="port" label="Port" width="80" />
          <el-table-column label="Server Port" width="100">
            <template #default="{ row }">{{ row.serverTransport?.port }}</template>
          </el-table-column>
          <el-table-column label="最大 QPS" width="100">
            <template #default="{ row }">{{ row.flow?.maxAllowedQps }}</template>
          </el-table-column>
          <el-table-column label="连接数" width="100">
            <template #default="{ row }">
              {{ row.connection?.reduce((sum: number, g: any) => sum + g.connectedCount, 0) || 0 }}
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
import { clusterConfigApi, type ClusterServerStateVO } from '@/api/cluster'

const route = useRoute()
const app = route.params.app as string

const serverStates = ref<ClusterServerStateVO[]>([])
const loading = ref(false)

async function loadServerStates() {
  loading.value = true
  try {
    const res = await clusterConfigApi.getServerState(app)
    if (res.code === 0 && res.data) { serverStates.value = res.data } else { serverStates.value = [] }
  } catch { serverStates.value = [] }
  finally { loading.value = false }
}

onMounted(() => { loadServerStates() })
</script>

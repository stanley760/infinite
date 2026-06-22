<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid" style="margin-top: 20px">
      <el-card>
        <template #header><span style="font-weight: bold">集群 Client 列表</span></template>
        <el-table :data="clientStates" stripe style="width: 100%" v-loading="loading">
          <el-table-column label="Server Host" min-width="140">
            <template #default="{ row }">{{ row.clientConfig?.serverHost }}</template>
          </el-table-column>
          <el-table-column label="Server Port" width="100">
            <template #default="{ row }">{{ row.clientConfig?.serverPort }}</template>
          </el-table-column>
          <el-table-column label="请求超时" width="100">
            <template #default="{ row }">{{ row.clientConfig?.requestTimeout }}ms</template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { clusterConfigApi, type ClusterClientStateVO } from '@/api/cluster'

const route = useRoute()
const app = route.params.app as string

const clientStates = ref<ClusterClientStateVO[]>([])
const loading = ref(false)

async function loadClientStates() {
  loading.value = true
  try {
    const res = await clusterConfigApi.getClientState(app)
    if (res.code === 0 && res.data) { clientStates.value = res.data } else { clientStates.value = [] }
  } catch { clientStates.value = [] }
  finally { loading.value = false }
}

onMounted(() => { loadClientStates() })
</script>

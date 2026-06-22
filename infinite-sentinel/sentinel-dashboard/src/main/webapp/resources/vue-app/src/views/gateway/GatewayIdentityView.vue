<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">请求链路</span>
              <el-button size="small" @click="queryIdentities" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredIdentities" stripe style="width: 100%">
                <el-table-column prop="resource" label="资源名" min-width="200" show-overflow-tooltip />
                <el-table-column prop="passQps" label="通过QPS" width="100" />
                <el-table-column prop="blockQps" label="拒绝QPS" width="100" />
                <el-table-column prop="threadNum" label="并发数" width="80" />
                <el-table-column label="操作" width="260">
                  <template #default="{ row }">
                    <el-button size="small" @click="goToFlowRule(row.resource)">流控</el-button>
                    <el-button size="small" @click="goToDegradeRule(row.resource)">熔断</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { identityApi } from '@/api/identity'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const router = useRouter()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const identities = ref<any[]>([])
const searchKey = ref('')

const filteredIdentities = computed(() => {
  if (!searchKey.value) return identities.value
  const key = searchKey.value.toLowerCase()
  return identities.value.filter((r) => r.resource?.toLowerCase().includes(key))
})

async function queryIdentities() {
  if (!selectedMachine.value) return
  try {
    const res = await identityApi.queryResource(getMachineIp(), getMachinePort(), searchKey.value)
    if (res.code === 0 && res.data) { identities.value = res.data } else { identities.value = [] }
  } catch { identities.value = [] }
}

function goToFlowRule(resource: string) { router.push({ name: 'GatewayFlow', params: { app } }) }
function goToDegradeRule(resource: string) { router.push({ name: 'Degrade', params: { app } }) }

watch(selectedMachine, (val) => { if (val) queryIdentities() })
</script>

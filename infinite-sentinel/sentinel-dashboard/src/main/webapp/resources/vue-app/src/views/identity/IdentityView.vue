<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
      <div class="btn-group" style="float: right; margin-right: 30px">
        <el-button :type="isTreeView ? 'primary' : 'default'" size="small" @click="isTreeView = true">树状视图</el-button>
        <el-button :type="!isTreeView ? 'primary' : 'default'" size="small" @click="isTreeView = false">列表视图</el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">簇点链路</span>
              <el-button size="small" @click="queryIdentities" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" @input="onSearchChange" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="pagedIdentities" stripe style="width: 100%" row-key="resource" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }" default-expand-all>
                <el-table-column prop="resource" label="资源名" min-width="200" show-overflow-tooltip />
                <el-table-column prop="passQps" label="通过QPS" width="90" />
                <el-table-column prop="blockQps" label="拒绝QPS" width="90" />
                <el-table-column prop="threadNum" label="并发数" width="70" />
                <el-table-column prop="averageRt" label="平均RT" width="80" />
                <el-table-column prop="oneMinutePass" label="分钟通过" width="90" />
                <el-table-column prop="oneMinuteBlock" label="分钟拒绝" width="90" />
                <el-table-column label="操作" width="260">
                  <template #default="{ row }">
                    <el-button size="small" @click="goToFlowRule(row.resource)">流控</el-button>
                    <el-button size="small" @click="goToDegradeRule(row.resource)">熔断</el-button>
                    <el-button size="small" @click="goToParamFlowRule(row.resource)">热点</el-button>
                    <el-button size="small" @click="goToAuthorityRule(row.resource)">授权</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="pagination-footer">
              <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize" :total="filteredIdentities.length" layout="total, sizes, prev, pager, next" :page-sizes="[10, 16, 20, 50]" small />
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
import { identityApi, type ResourceTreeNode } from '@/api/identity'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const router = useRouter()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const identities = ref<any[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(16)
const isTreeView = ref(true)

const filteredIdentities = computed(() => {
  if (!searchKey.value) return identities.value
  const key = searchKey.value.toLowerCase()
  return identities.value.filter((r) => r.resource?.toLowerCase().includes(key))
})

const pagedIdentities = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredIdentities.value.slice(start, start + pageSize.value)
})

let searchTimer: any = null
function onSearchChange() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { currentPage.value = 1 }, 600)
}

async function queryIdentities() {
  if (!selectedMachine.value) return
  try {
    const res = await identityApi.queryResource(getMachineIp(), getMachinePort(), searchKey.value)
    if (res.code === 0 && res.data) {
      identities.value = res.data
    } else {
      identities.value = []
    }
  } catch { identities.value = [] }
}

function goToFlowRule(resource: string) {
  router.push({ name: 'FlowV1', params: { app } })
}
function goToDegradeRule(resource: string) {
  router.push({ name: 'Degrade', params: { app } })
}
function goToParamFlowRule(resource: string) {
  router.push({ name: 'ParamFlow', params: { app } })
}
function goToAuthorityRule(resource: string) {
  router.push({ name: 'Authority', params: { app } })
}

watch(selectedMachine, (val) => { if (val) queryIdentities() })
</script>

<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px">
        <span style="font-size: 30px; font-weight: bold">{{ app }}</span>
      </div>
    </div>

    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand">机器列表</span>
              <span>
                实例总数 {{ machines.length }}, 健康 {{ healthyCount }}, 失联
                {{ machines.length - healthyCount }}.
              </span>
              <el-input
                v-model="searchKey"
                placeholder="关键字"
                clearable
                size="small"
                style="width: 200px; float: right"
              />
            </div>

            <div class="card-body" style="padding: 0">
              <el-table :data="filteredMachines" stripe style="width: 100%">
                <el-table-column prop="hostname" label="机器名" min-width="120" />
                <el-table-column prop="ip" label="IP 地址" min-width="120" />
                <el-table-column prop="port" label="端口号" width="80" />
                <el-table-column prop="version" label="Sentinel 客户端版本" min-width="120" />
                <el-table-column label="健康状态" width="80">
                  <template #default="{ row }">
                    <span v-if="row.healthy" style="color: #67c23a">健康</span>
                    <span v-else style="color: #f56c6c">失联</span>
                  </template>
                </el-table-column>
                <el-table-column label="心跳时间" min-width="160">
                  <template #default="{ row }">
                    {{ formatDate(row.lastHeartbeat) }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="80">
                  <template #default="{ row }">
                    <el-button
                      v-if="!row.healthy"
                      type="danger"
                      size="small"
                      @click="removeMachine(row.ip, row.port)"
                    >
                      移除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <div class="pagination-footer">
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :total="machines.length"
                layout="total, prev, pager, next, sizes"
                :page-sizes="[10, 20, 50]"
                small
              />
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { appApi, type MachineInfo } from '@/api/app'

const route = useRoute()
const app = route.params.app as string

const machines = ref<MachineInfo[]>([])
const healthyCount = ref(0)
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

const filteredMachines = computed(() => {
  let list = machines.value
  if (searchKey.value) {
    const key = searchKey.value.toLowerCase()
    list = list.filter(
      (m) =>
        m.hostname?.toLowerCase().includes(key) ||
        m.ip?.toLowerCase().includes(key)
    )
  }
  return list
})

function formatDate(timestamp: number): string {
  if (!timestamp) return '-'
  const date = new Date(timestamp)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}/${pad(date.getMonth() + 1)}/${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

async function reloadMachines() {
  try {
    const res = await appApi.getMachines(app)
    if (res.code === 0 && res.data) {
      machines.value = res.data.map((item) => ({
        ...item,
        hostname: item.hostname || '未知',
      }))
      healthyCount.value = machines.value.filter((m) => m.healthy).length
    } else {
      machines.value = []
      healthyCount.value = 0
    }
  } catch {
    machines.value = []
    healthyCount.value = 0
  }
}

async function removeMachine(ip: string, port: number) {
  try {
    await ElMessageBox.confirm(
      `确认移除机器 [${ip}:${port}]？`,
      '确认',
      { type: 'warning' }
    )
    const res = await appApi.removeMachine(app, ip, port)
    if (res.code === 0) {
      ElMessage.success('移除成功')
      await reloadMachines()
    } else {
      ElMessage.error('移除失败')
    }
  } catch {
    // cancelled
  }
}

onMounted(() => {
  reloadMachines()
})
</script>

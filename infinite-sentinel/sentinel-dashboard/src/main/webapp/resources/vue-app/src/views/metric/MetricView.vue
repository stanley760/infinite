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
              <span class="brand" style="font-size: 13px">
                <el-icon v-if="!isDescOrder"><Sort /></el-icon>
                <el-icon v-else><Sort /></el-icon>
                {{ metricTypeDesc }}&nbsp;实时监控
              </span>
              <el-button v-if="!isDescOrder" size="small" style="float: right" @click="isDescOrder = true; reInitIdentityDatas()">降序</el-button>
              <el-button v-else size="small" style="float: right" @click="isDescOrder = false; reInitIdentityDatas()">升序</el-button>
              <el-input v-model="serviceQuery" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 20px" @input="onSearchChange" />
            </div>
            <div class="card-body">
              <div v-for="(metric, idx) in metrics" :key="idx" class="card" style="margin-bottom: 20px">
                <div v-if="idx < metrics.length - 1">
                  <div style="height: 45px; padding: 10px 15px; border-bottom: 1px solid #e7e7e7; font-weight: normal; word-break: break-all">
                    &nbsp;{{ metric.resource }}
                  </div>
                  <div style="padding: 15px">
                    <el-row :gutter="20">
                      <el-col :span="12">
                        <div :ref="(el) => setChartRef(el, idx)" style="width: 100%; height: 250px"></div>
                      </el-col>
                      <el-col :span="12">
                        <el-table :data="metric.shortData" stripe size="small">
                          <el-table-column label="时间" width="100">
                            <template #default="{ row }">{{ formatTime(row.timestamp) }}</template>
                          </el-table-column>
                          <el-table-column label="通过 QPS" width="90">
                            <template #default="{ row }">{{ row.passQps?.toFixed(1) }}</template>
                          </el-table-column>
                          <el-table-column label="拒绝QPS" width="90">
                            <template #default="{ row }">{{ row.blockQps?.toFixed(1) }}</template>
                          </el-table-column>
                          <el-table-column label="响应时间(ms)" width="100">
                            <template #default="{ row }">{{ row.rt?.toFixed(1) }}</template>
                          </el-table-column>
                        </el-table>
                      </el-col>
                    </el-row>
                  </div>
                </div>
              </div>
            </div>

            <div style="display: none">
              <li v-for="(_, idx) in emptyObjs" :key="idx"></li>
            </div>

            <div class="pagination-footer" style="margin-top: 5px">
              <el-pagination
                v-model:current-page="servicePageConfig.currentPageIndex"
                v-model:page-size="servicePageConfig.pageSize"
                :total="emptyObjs.length"
                layout="total, prev, pager, next"
                small
                @current-change="pageChanged"
              />
              <div class="tools">
                <span>共 {{ emptyObjs.length }} 条记录, </span>
                <span>每页 {{ servicePageConfig.pageSize }} 条记录</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { Sort } from '@element-plus/icons-vue'
import { metricApi, type MetricData, type MetricPageData } from '@/api/metric'

const route = useRoute()
const app = route.params.app as string

const metricTypeDesc = ref('')
const isDescOrder = ref(true)
const serviceQuery = ref('')
const metrics = ref<any[]>([])
const emptyObjs = ref<any[]>([])

const servicePageConfig = reactive({
  pageSize: 6,
  currentPageIndex: 1,
  totalPage: 1,
  totalCount: 0,
})

const DATA_REFRESH_INTERVAL = 10000
let intervalId: any = null
const chartRefs: Record<number, any> = {}
const charts: any[] = []

function setChartRef(el: any, idx: number) {
  if (el) chartRefs[idx] = el
}

function formatTime(timestamp: number): string {
  const d = new Date(timestamp)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
}

function fillZeros(metricData: MetricData[]): MetricData[] {
  if (!metricData || metricData.length === 0) return []
  const filled: MetricData[] = [metricData[0]]
  let lastTime = metricData[0].timestamp / 1000
  for (let i = 1; i < metricData.length; i++) {
    const curTime = metricData[i].timestamp / 1000
    if (curTime > lastTime + 1) {
      for (let j = lastTime + 1; j < curTime; j++) {
        filled.push({ timestamp: j * 1000, passQps: 0, blockQps: 0, successQps: 0, exception: 0, rt: 0, count: 0 })
      }
    }
    filled.push(metricData[i])
    lastTime = curTime
  }
  return filled
}

function lastOfArray(arr: any[], n: number): any[] {
  if (!arr.length) return []
  const rs: any[] = []
  for (let i = 0; i < n && i < arr.length; i++) {
    rs.push(arr[arr.length - 1 - i])
  }
  return rs
}

function destroyCharts() {
  while (charts.length > 0) {
    const chart = charts.pop()
    chart?.destroy()
  }
}

async function queryIdentityDatas() {
  try {
    const res = await metricApi.queryTopResource({
      app,
      pageIndex: servicePageConfig.currentPageIndex,
      pageSize: servicePageConfig.pageSize,
      desc: isDescOrder.value,
      searchKey: serviceQuery.value,
    })
    if (res.code === 0 && res.data) {
      const metricsObj = res.data.metric
      const identityNames = Object.keys(metricsObj || {})
      servicePageConfig.totalPage = res.data.totalPage
      servicePageConfig.pageSize = res.data.pageSize
      const totalCount = res.data.totalCount
      servicePageConfig.totalCount = totalCount

      emptyObjs.value = Array.from({ length: totalCount }, () => ({}))
      metrics.value = []

      for (const identityName of identityNames) {
        const identityDatas = metricsObj[identityName]
        metrics.value.push({
          resource: identityName,
          data: fillZeros(identityDatas),
          shortData: lastOfArray(identityDatas, 6),
        })
      }
      // Push empty element for rendering trigger (matching Angular pattern)
      metrics.value.push([] as any)

      // Render charts after DOM update
      await nextTick()
      renderCharts()
    }
  } catch { /* ignore */ }
}

async function renderCharts() {
  destroyCharts()
  try {
    const { Chart } = await import('@antv/g2')
    for (let idx = 0; idx < metrics.value.length - 1; idx++) {
      const metric = metrics.value[idx]
      const container = chartRefs[idx]
      if (!container) continue

      const chart = new Chart({
        container: container as HTMLElement,
        autoFit: true,
        height: 250,
        paddingLeft: 50,
        paddingBottom: 70,
        paddingRight: 30,
        paddingTop: 10,
      })

      let maxQps = 0
      for (const item of metric.data) {
        if (item.passQps > maxQps) maxQps = item.passQps
        if (item.blockQps > maxQps) maxQps = item.blockQps
      }

      chart.data(metric.data)
      chart.scale('timestamp', { type: 'time', mask: 'YYYY-MM-DD HH:mm:ss' })
      chart.scale('passQps', { min: 0, max: maxQps, nice: true, alias: '通过 QPS' })
      chart.scale('blockQps', { min: 0, max: maxQps, nice: true, alias: '拒绝 QPS' })

      chart.line().encode('x', 'timestamp').encode('y', 'passQps').style('stroke', 'green').style('lineWidth', 1)
      chart.line().encode('x', 'timestamp').encode('y', 'blockQps').style('stroke', 'blue').style('lineWidth', 1)

      chart.render()
      charts.push(chart)
    }
  } catch (e) {
    console.warn('G2 chart rendering failed:', e)
  }
}

function reInitIdentityDatas() {
  clearInterval(intervalId)
  queryIdentityDatas()
  intervalId = setInterval(() => { queryIdentityDatas() }, DATA_REFRESH_INTERVAL)
}

function pageChanged(newPage: number) {
  servicePageConfig.currentPageIndex = newPage
  reInitIdentityDatas()
}

let searchTimer: any = null
function onSearchChange() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { reInitIdentityDatas() }, 600)
}

onMounted(() => {
  reInitIdentityDatas()
})

onUnmounted(() => {
  clearInterval(intervalId)
  destroyCharts()
})
</script>

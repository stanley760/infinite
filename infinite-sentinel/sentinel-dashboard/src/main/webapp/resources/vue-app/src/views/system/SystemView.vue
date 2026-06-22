<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px">
        <span style="font-size: 30px; font-weight: bold">{{ app }}</span>
      </div>
      <div class="col-md-6">
        <el-button
          type="primary"
          style="float: right; margin-right: 10px"
          :disabled="!selectedMachine"
          @click="openAddDialog"
        >
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增系统规则
        </el-button>
      </div>
    </div>

    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">系统规则</span>
              <el-button size="small" @click="getMachineRules" style="float: right">刷新</el-button>
              <el-input
                v-model="searchKey"
                placeholder="关键字"
                clearable
                size="small"
                style="width: 200px; float: right; margin-right: 10px"
              />
              <el-select
                v-model="selectedMachine"
                placeholder="机器"
                size="small"
                style="width: 200px; float: right; margin-right: 10px"
              >
                <el-option
                  v-for="opt in macOptions"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </el-select>
            </div>

            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column label="阈值类型" min-width="200">
                  <template #default="{ row }">
                    <span v-if="row.highestSystemLoad >= 0">系统 load（自适应）</span>
                    <span v-else-if="row.avgRt >= 0">平均 RT</span>
                    <span v-else-if="row.maxThread >= 0">并发数</span>
                    <span v-else-if="row.qps >= 0">入口 QPS</span>
                    <span v-else-if="row.highestCpuUsage >= 0">CPU 使用率</span>
                  </template>
                </el-table-column>
                <el-table-column label="单机阈值" min-width="200">
                  <template #default="{ row }">
                    <span v-if="row.highestSystemLoad >= 0">{{ row.highestSystemLoad }}</span>
                    <span v-else-if="row.avgRt >= 0">{{ row.avgRt }}</span>
                    <span v-else-if="row.maxThread >= 0">{{ row.maxThread }}</span>
                    <span v-else-if="row.qps >= 0">{{ row.qps }}</span>
                    <span v-else-if="row.highestCpuUsage >= 0">{{ row.highestCpuUsage }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="160">
                  <template #default="{ row }">
                    <el-button size="small" @click="openEditDialog(row)">编辑</el-button>
                    <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <div class="pagination-footer">
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :total="rules.length"
                layout="total, sizes, prev, pager, next"
                :page-sizes="[10, 20, 50]"
                small
              />
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- System Rule Dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="阈值类型">
          <el-radio-group v-model="currentRule.grade" :disabled="dialogType === 'edit'">
            <el-radio :value="0">LOAD</el-radio>
            <el-radio :value="1">RT</el-radio>
            <el-radio :value="2">线程数</el-radio>
            <el-radio :value="3">入口 QPS</el-radio>
            <el-radio :value="4">CPU 使用率</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="阈值">
          <el-input-number
            v-if="currentRule.grade === 0"
            v-model="currentRule.highestSystemLoad"
            :min="0"
            controls-position="right"
          />
          <el-input-number
            v-if="currentRule.grade === 1"
            v-model="currentRule.avgRt"
            :min="0"
            controls-position="right"
          />
          <el-input-number
            v-if="currentRule.grade === 2"
            v-model="currentRule.maxThread"
            :min="0"
            controls-position="right"
          />
          <el-input-number
            v-if="currentRule.grade === 3"
            v-model="currentRule.qps"
            :min="0"
            controls-position="right"
          />
          <el-input-number
            v-if="currentRule.grade === 4"
            v-model="currentRule.highestCpuUsage"
            :min="0"
            :max="1"
            :step="0.1"
            :precision="2"
            controls-position="right"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRule">{{ dialogType === 'add' ? '新增' : '保存' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { systemApi, type SystemRule } from '@/api/system'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string

const { macOptions, selectedMachine, getMachineIp, getMachinePort, fetchMachines } = useMachineSelector(app)

const rules = ref<SystemRule[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<Partial<SystemRule>>({
  grade: 0,
  highestSystemLoad: undefined,
  avgRt: undefined,
  maxThread: undefined,
  qps: undefined,
  highestCpuUsage: undefined,
})

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => {
    const typeStr = getRuleTypeDesc(r)
    return typeStr.toLowerCase().includes(key)
  })
})

function getRuleTypeDesc(rule: SystemRule): string {
  if (rule.highestSystemLoad != null && rule.highestSystemLoad >= 0) return 'LOAD'
  if (rule.avgRt != null && rule.avgRt >= 0) return 'RT'
  if (rule.maxThread != null && rule.maxThread >= 0) return '线程数'
  if (rule.qps != null && rule.qps >= 0) return 'QPS'
  if (rule.highestCpuUsage != null && rule.highestCpuUsage >= 0) return 'CPU使用率'
  return ''
}

async function getMachineRules() {
  if (!selectedMachine.value) return
  try {
    const res = await systemApi.queryRules(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) {
      rules.value = res.data
      // Infer grade from rule properties
      rules.value.forEach((rule: any) => {
        if (rule.highestSystemLoad >= 0) rule.grade = 0
        else if (rule.avgRt >= 0) rule.grade = 1
        else if (rule.maxThread >= 0) rule.grade = 2
        else if (rule.qps >= 0) rule.grade = 3
        else if (rule.highestCpuUsage >= 0) rule.grade = 4
      })
    } else {
      rules.value = []
    }
  } catch {
    rules.value = []
  }
}

function openAddDialog() {
  dialogType.value = 'add'
  dialogTitle.value = '新增系统保护规则'
  currentRule.value = {
    grade: 0,
    app,
    ip: getMachineIp(),
    port: Number(getMachinePort()),
    highestSystemLoad: undefined,
    avgRt: undefined,
    maxThread: undefined,
    qps: undefined,
    highestCpuUsage: undefined,
  }
  dialogVisible.value = true
}

function openEditDialog(rule: SystemRule) {
  dialogType.value = 'edit'
  dialogTitle.value = '编辑系统保护规则'
  currentRule.value = { ...rule }
  dialogVisible.value = true
}

async function saveRule() {
  const rule = currentRule.value as any
  if (dialogType.value === 'add') {
    if (rule.grade === 4 && (rule.highestCpuUsage < 0 || rule.highestCpuUsage > 1)) {
      ElMessage.warning('CPU 使用率模式的取值范围应为 [0.0, 1.0]，对应 0% - 100%')
      return
    }
    try {
      const res = await systemApi.newRule(rule)
      if (res.code === 0) {
        ElMessage.success('新增成功')
        dialogVisible.value = false
        await getMachineRules()
      } else {
        ElMessage.error('失败：' + (res.msg || '未知错误'))
      }
    } catch {
      ElMessage.error('新增失败')
    }
  } else {
    try {
      const res = await systemApi.saveRule(rule)
      if (res.code === 0) {
        ElMessage.success('保存成功')
        dialogVisible.value = false
        await getMachineRules()
      } else {
        ElMessage.error('失败：' + (res.msg || '未知错误'))
      }
    } catch {
      ElMessage.error('保存失败')
    }
  }
}

async function handleDelete(rule: SystemRule) {
  const typeDesc = getRuleTypeDesc(rule)
  const typeCount =
    rule.highestSystemLoad != null && rule.highestSystemLoad >= 0 ? rule.highestSystemLoad :
    rule.avgRt != null && rule.avgRt >= 0 ? rule.avgRt :
    rule.maxThread != null && rule.maxThread >= 0 ? rule.maxThread :
    rule.qps != null && rule.qps >= 0 ? rule.qps :
    rule.highestCpuUsage

  try {
    await ElMessageBox.confirm(
      `阈值类型: ${typeDesc}, 阈值: ${typeCount}`,
      '请确认是否删除如下系统保护规则',
      { confirmButtonText: '删除', type: 'warning' }
    )
    const res = await systemApi.deleteRule(rule.id!)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      await getMachineRules()
    } else {
      ElMessage.error('删除失败：' + (res.msg || '未知错误'))
    }
  } catch {
    // cancelled
  }
}

watch(selectedMachine, (val) => {
  if (val) getMachineRules()
})
</script>

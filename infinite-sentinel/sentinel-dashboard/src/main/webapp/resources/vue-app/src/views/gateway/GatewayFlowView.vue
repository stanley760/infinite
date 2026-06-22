<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
      <div class="col-md-6">
        <el-button type="primary" style="float: right; margin-right: 10px" :disabled="!selectedMachine" @click="openAddDialog">
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增网关流控规则
        </el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">网关流控规则</span>
              <el-button size="small" @click="getRuleList" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column prop="resource" label="API 名称/资源名" min-width="160" show-overflow-tooltip />
                <el-table-column label="资源模式" width="100">
                  <template #default="{ row }">{{ row.resourceMode === 0 ? 'API 分组' : '具体 API' }}</template>
                </el-table-column>
                <el-table-column label="限流模式" width="80">
                  <template #default="{ row }">{{ row.grade === 1 ? 'QPS' : '线程数' }}</template>
                </el-table-column>
                <el-table-column prop="count" label="限流阈值" width="80" />
                <el-table-column label="间隔" width="80">
                  <template #default="{ row }">{{ row.intervalSec ? row.intervalSec + 's' : '-' }}</template>
                </el-table-column>
                <el-table-column label="流控效果" width="100">
                  <template #default="{ row }">{{ ['快速失败', '排队等待'][row.controlBehavior] || '快速失败' }}</template>
                </el-table-column>
                <el-table-column label="操作" width="160">
                  <template #default="{ row }">
                    <el-button size="small" @click="openEditDialog(row)">编辑</el-button>
                    <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="资源模式">
          <el-radio-group v-model="currentRule.resourceMode">
            <el-radio :value="0">API 分组</el-radio>
            <el-radio :value="1">具体 API</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="API 名称/资源名">
          <el-input v-model="currentRule.resource" placeholder="资源名" />
        </el-form-item>
        <el-form-item label="限流阈值">
          <el-input-number v-model="currentRule.count" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="限流模式">
          <el-radio-group v-model="currentRule.grade">
            <el-radio :value="1">QPS</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="流控效果">
          <el-radio-group v-model="currentRule.controlBehavior">
            <el-radio :value="0">快速失败</el-radio>
            <el-radio :value="2">排队等待</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="currentRule.controlBehavior === 2" label="排队超时">
          <el-input-number v-model="currentRule.maxQueueingTimeoutMs" :min="0" controls-position="right" /> ms
        </el-form-item>
        <el-form-item v-if="currentRule.controlBehavior === 2" label="统计间隔">
          <el-input-number v-model="currentRule.intervalSec" :min="1" controls-position="right" /> s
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
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gatewayFlowApi, type GatewayFlowRule } from '@/api/gateway-flow'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const rules = ref<GatewayFlowRule[]>([])
const searchKey = ref('')
const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<GatewayFlowRule>({ resourceMode: 0, grade: 1, count: undefined, controlBehavior: 0 })

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => r.resource?.toLowerCase().includes(key))
})

async function getRuleList() {
  if (!selectedMachine.value) return
  try {
    const res = await gatewayFlowApi.list(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) { rules.value = res.data } else { rules.value = [] }
  } catch { rules.value = [] }
}

function openAddDialog() {
  dialogType.value = 'add'; dialogTitle.value = '新增网关流控规则'
  const [ip, port] = selectedMachine.value.split(':')
  currentRule.value = { resourceMode: 0, grade: 1, app, ip, port: Number(port), count: undefined, controlBehavior: 0 }
  dialogVisible.value = true
}

function openEditDialog(rule: GatewayFlowRule) {
  dialogType.value = 'edit'; dialogTitle.value = '编辑网关流控规则'
  currentRule.value = JSON.parse(JSON.stringify(rule))
  dialogVisible.value = true
}

async function saveRule() {
  if (!currentRule.value.resource) { ElMessage.warning('资源名不能为空'); return }
  if (currentRule.value.count === undefined || currentRule.value.count < 0) { ElMessage.warning('阈值必须大于等于 0'); return }
  try {
    if (dialogType.value === 'add') {
      const res = await gatewayFlowApi.create(currentRule.value)
      if (res.code === 0) { ElMessage.success('新增成功'); dialogVisible.value = false; await getRuleList() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    } else {
      const res = await gatewayFlowApi.save(currentRule.value)
      if (res.code === 0) { ElMessage.success('保存成功'); dialogVisible.value = false; await getRuleList() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    }
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(rule: GatewayFlowRule) {
  try {
    await ElMessageBox.confirm(`资源名: ${rule.resource}, 阈值: ${rule.count}`, '请确认是否删除', { confirmButtonText: '删除', type: 'warning' })
    const res = await gatewayFlowApi.delete(rule)
    if (res.code === 0) { ElMessage.success('删除成功'); await getRuleList() }
    else { ElMessage.error('删除失败：' + (res.msg || '未知错误')) }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getRuleList() })
</script>

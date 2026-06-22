<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
      <div class="col-md-6">
        <el-button type="primary" style="float: right; margin-right: 10px" :disabled="!selectedMachine" @click="openAddDialog">
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增流控规则
        </el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">流控规则</span>
              <el-button size="small" @click="getMachineRules" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column prop="resource" label="资源名" min-width="160" show-overflow-tooltip />
                <el-table-column prop="limitApp" label="来源应用" width="100" />
                <el-table-column label="流控模式" width="80">
                  <template #default="{ row }">{{ ['直接', '关联', '链路'][row.strategy] || '直接' }}</template>
                </el-table-column>
                <el-table-column label="阈值类型" width="80">
                  <template #default="{ row }">{{ row.grade === 0 ? '线程数' : 'QPS' }}</template>
                </el-table-column>
                <el-table-column prop="count" label="阈值" width="80" />
                <el-table-column label="阈值模式" width="80">
                  <template #default="{ row }">{{ generateThresholdTypeShow(row) }}</template>
                </el-table-column>
                <el-table-column label="流控效果" width="100">
                  <template #default="{ row }">{{ ['快速失败', 'Warm Up', '排队等待', '预热排队'][row.controlBehavior] || '快速失败' }}</template>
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
              <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize" :total="rules.length" layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" small />
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Flow Rule Dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="资源名">
          <el-input v-model="currentRule.resource" :disabled="dialogType === 'edit'" placeholder="资源名" />
        </el-form-item>
        <el-form-item label="针对来源">
          <el-input v-model="currentRule.limitApp" placeholder='调用来源，"default"表示所有应用' />
        </el-form-item>
        <el-form-item label="阈值类型">
          <el-radio-group v-model="currentRule.grade">
            <el-radio :value="1">QPS</el-radio>
            <el-radio :value="0">并发线程数</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="thresholdLabel">
          <el-input-number v-model="currentRule.count" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="是否集群">
          <el-switch v-model="currentRule.clusterMode" />
        </el-form-item>
        <template v-if="currentRule.clusterMode">
          <el-form-item label="集群阈值模式">
            <el-radio-group v-model="currentRule.clusterConfig!.thresholdType">
              <el-radio :value="0">单机均摊</el-radio>
              <el-radio :value="1">总体阈值</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="失败退化">
            <el-switch v-model="currentRule.clusterConfig!.fallbackToLocalWhenFail" />
            <span style="margin-left: 5px; color: #999">如果 Token Server 不可用是否退化到单机限流</span>
          </el-form-item>
        </template>
        <template v-if="!currentRule.clusterMode && showAdvance">
          <el-form-item label="流控模式">
            <el-radio-group v-model="currentRule.strategy">
              <el-radio :value="0">直接</el-radio>
              <el-radio :value="1">关联</el-radio>
              <el-radio :value="2">链路</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="currentRule.strategy === 1" label="关联资源">
            <el-input v-model="currentRule.refResource" placeholder="关联资源" />
          </el-form-item>
          <el-form-item v-if="currentRule.strategy === 2" label="入口资源">
            <el-input v-model="currentRule.refResource" placeholder="入口资源" />
          </el-form-item>
          <template v-if="currentRule.grade === 1">
            <el-form-item label="流控效果">
              <el-radio-group v-model="currentRule.controlBehavior">
                <el-radio :value="0">快速失败</el-radio>
                <el-radio :value="1">Warm Up</el-radio>
                <el-radio :value="2">排队等待</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="currentRule.controlBehavior === 1" label="预热时长">
              <el-input-number v-model="currentRule.warmUpPeriodSec" :min="0" controls-position="right" /> <span style="margin-left: 5px">秒</span>
            </el-form-item>
            <el-form-item v-if="currentRule.controlBehavior === 2" label="超时时间">
              <el-input-number v-model="currentRule.maxQueueingTimeMs" :min="0" controls-position="right" /> <span style="margin-left: 5px">毫秒</span>
            </el-form-item>
          </template>
        </template>
        <el-form-item v-if="!currentRule.clusterMode">
          <el-link type="primary" @click="showAdvance = !showAdvance">{{ showAdvance ? '关闭高级选项' : '高级选项' }}</el-link>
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
import { flowApiV1, type FlowRule } from '@/api/flow'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const rules = ref<FlowRule[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const showAdvance = ref(true)
const currentRule = ref<FlowRule>(defaultRule())

function defaultRule(): FlowRule {
  return { grade: 1, strategy: 0, controlBehavior: 0, app, limitApp: 'default', clusterMode: false, clusterConfig: { thresholdType: 0 }, count: undefined }
}

const thresholdLabel = computed(() => {
  if (!currentRule.value.clusterMode) return '单机阈值'
  return currentRule.value.clusterConfig?.thresholdType === 0 ? '均摊阈值' : '集群阈值'
})

function generateThresholdTypeShow(rule: FlowRule): string {
  if (!rule.clusterMode) return '单机'
  if (rule.clusterConfig?.thresholdType === 0) return '集群均摊'
  if (rule.clusterConfig?.thresholdType === 1) return '集群总体'
  return '集群'
}

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => r.resource?.toLowerCase().includes(key) || r.limitApp?.toLowerCase().includes(key))
})

async function getMachineRules() {
  if (!selectedMachine.value) return
  try {
    const res = await flowApiV1.queryRules(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) { rules.value = res.data } else { rules.value = [] }
  } catch { rules.value = [] }
}

function openAddDialog() {
  dialogType.value = 'add'; dialogTitle.value = '新增流控规则'; showAdvance.value = true
  const [ip, port] = selectedMachine.value.split(':')
  currentRule.value = { ...defaultRule(), ip, port: Number(port) }
  dialogVisible.value = true
}

function openEditDialog(rule: FlowRule) {
  dialogType.value = 'edit'; dialogTitle.value = '编辑流控规则'
  showAdvance.value = rule.controlBehavior === 0 && rule.strategy === 0
  currentRule.value = JSON.parse(JSON.stringify(rule))
  dialogVisible.value = true
}

function checkRuleValid(rule: FlowRule): boolean {
  if (!rule.resource) { ElMessage.warning('资源名称不能为空'); return false }
  if (rule.count === undefined || rule.count < 0) { ElMessage.warning('限流阈值必须大于等于 0'); return false }
  if (rule.strategy === undefined || rule.strategy < 0) { ElMessage.warning('无效的流控模式'); return false }
  if ((rule.strategy === 1 || rule.strategy === 2) && !rule.refResource) { ElMessage.warning('请填写关联资源或入口'); return false }
  if (rule.controlBehavior === undefined || rule.controlBehavior < 0) { ElMessage.warning('无效的流控整形方式'); return false }
  if (rule.controlBehavior === 1 && (!rule.warmUpPeriodSec || rule.warmUpPeriodSec <= 0)) { ElMessage.warning('预热时长必须大于 0'); return false }
  if (rule.controlBehavior === 2 && (!rule.maxQueueingTimeMs || rule.maxQueueingTimeMs <= 0)) { ElMessage.warning('排队超时时间必须大于 0'); return false }
  if (rule.clusterMode && rule.clusterConfig?.thresholdType === undefined) { ElMessage.warning('集群限流配置不正确'); return false }
  return true
}

async function saveRule() {
  const rule = currentRule.value
  if (!checkRuleValid(rule)) return
  try {
    if (dialogType.value === 'add') {
      const res = await flowApiV1.newRule(rule)
      if (res.code === 0) { ElMessage.success('新增成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    } else {
      const res = await flowApiV1.saveRule(rule)
      if (res.code === 0) { ElMessage.success('保存成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    }
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(rule: FlowRule) {
  try {
    await ElMessageBox.confirm(`资源名: ${rule.resource}, 流控应用: ${rule.limitApp}, 阈值类型: ${rule.grade === 0 ? '线程数' : 'QPS'}, 阈值: ${rule.count}`, '请确认是否删除如下流控规则', { confirmButtonText: '删除', type: 'warning' })
    const res = await flowApiV1.deleteRule(rule)
    if (res.code === 0) { ElMessage.success('删除成功'); await getMachineRules() }
    else { ElMessage.error('删除失败：' + (res.msg || '未知错误')) }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getMachineRules() })
</script>

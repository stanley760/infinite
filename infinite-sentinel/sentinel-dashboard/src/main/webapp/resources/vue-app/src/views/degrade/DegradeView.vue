<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px">
        <span style="font-size: 30px; font-weight: bold">{{ app }}</span>
      </div>
      <div class="col-md-6">
        <el-button type="primary" style="float: right; margin-right: 10px" :disabled="!selectedMachine" @click="openAddDialog">
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增降级规则
        </el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">降级规则</span>
              <el-button size="small" @click="getMachineRules" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column prop="resource" label="资源名" min-width="160" show-overflow-tooltip />
                <el-table-column label="熔断策略" width="100">
                  <template #default="{ row }">
                    {{ row.grade === 0 ? '慢调用比例' : row.grade === 1 ? '异常比例' : '异常数' }}
                  </template>
                </el-table-column>
                <el-table-column label="阈值" width="100">
                  <template #default="{ row }">
                    <span v-if="row.grade === 0">{{ row.count }}ms</span>
                    <span v-else>{{ row.count }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="比例阈值" width="100">
                  <template #default="{ row }">
                    <span v-if="row.grade === 0">{{ row.slowRatioThreshold }}</span>
                    <span v-else>-</span>
                  </template>
                </el-table-column>
                <el-table-column label="熔断时长" width="100">
                  <template #default="{ row }">{{ row.timeWindow }}s</template>
                </el-table-column>
                <el-table-column label="最小请求数" width="100">
                  <template #default="{ row }">{{ row.minRequestAmount }}</template>
                </el-table-column>
                <el-table-column label="统计时长" width="100">
                  <template #default="{ row }">{{ row.statIntervalMs }}ms</template>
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

    <!-- Degrade Rule Dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="资源名">
          <el-input v-model="currentRule.resource" :disabled="dialogType === 'edit'" placeholder="资源名" />
        </el-form-item>
        <el-form-item label="熔断策略">
          <el-radio-group v-model="currentRule.grade">
            <el-radio :value="0">慢调用比例</el-radio>
            <el-radio :value="1">异常比例</el-radio>
            <el-radio :value="2">异常数</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="currentRule.grade === 0 ? '最大 RT' : currentRule.grade === 1 ? '比例阈值' : '异常数'">
          <el-input-number v-model="currentRule.count" :min="0" :precision="2" controls-position="right" :placeholder="currentRule.grade === 0 ? 'RT (毫秒)' : currentRule.grade === 1 ? '取值 [0.0,1.0]' : '异常数'" />
        </el-form-item>
        <el-form-item v-if="currentRule.grade === 0" label="比例阈值">
          <el-input-number v-model="currentRule.slowRatioThreshold" :min="0" :max="1" :step="0.1" :precision="2" controls-position="right" placeholder="取值 [0.0, 1.0]" />
        </el-form-item>
        <el-form-item label="熔断时长">
          <el-input-number v-model="currentRule.timeWindow" :min="0" controls-position="right" /> <span style="margin-left: 5px">s</span>
        </el-form-item>
        <el-form-item label="最小请求数">
          <el-input-number v-model="currentRule.minRequestAmount" :min="1" controls-position="right" placeholder="触发熔断的最小请求数目" />
        </el-form-item>
        <el-form-item label="统计时长">
          <el-input-number v-model="currentRule.statIntervalMs" :min="1" controls-position="right" placeholder="统计时长(ms)" /> <span style="margin-left: 5px">ms</span>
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
import { degradeApi, type DegradeRule } from '@/api/degrade'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const rules = ref<DegradeRule[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<Partial<DegradeRule>>({ grade: 0, count: undefined, timeWindow: undefined, minRequestAmount: 5, slowRatioThreshold: undefined, statIntervalMs: 1000 })

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => r.resource?.toLowerCase().includes(key))
})

async function getMachineRules() {
  if (!selectedMachine.value) return
  try {
    const res = await degradeApi.queryRules(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) {
      rules.value = res.data
    } else {
      rules.value = []
    }
  } catch { rules.value = [] }
}

function openAddDialog() {
  dialogType.value = 'add'
  dialogTitle.value = '新增降级规则'
  currentRule.value = { grade: 0, app, ip: getMachineIp(), port: Number(getMachinePort()), count: undefined, timeWindow: undefined, minRequestAmount: 5, slowRatioThreshold: undefined, statIntervalMs: 1000 }
  dialogVisible.value = true
}

function openEditDialog(rule: DegradeRule) {
  dialogType.value = 'edit'
  dialogTitle.value = '编辑降级规则'
  currentRule.value = { ...rule }
  dialogVisible.value = true
}

async function saveRule() {
  const rule = currentRule.value as DegradeRule
  if (!rule.resource) { ElMessage.warning('资源名不能为空'); return }
  if (rule.count === undefined || rule.count < 0) { ElMessage.warning('阈值必须大于等于 0'); return }
  try {
    if (dialogType.value === 'add') {
      const res = await degradeApi.newRule(rule)
      if (res.code === 0) { ElMessage.success('新增成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    } else {
      const res = await degradeApi.saveRule(rule.id!, rule)
      if (res.code === 0) { ElMessage.success('保存成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    }
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(rule: DegradeRule) {
  try {
    await ElMessageBox.confirm(`资源名: ${rule.resource}, 阈值类型: ${rule.grade === 0 ? '慢调用比例' : rule.grade === 1 ? '异常比例' : '异常数'}, 阈值: ${rule.count}`, '请确认是否删除如下降级规则', { confirmButtonText: '删除', type: 'warning' })
    const res = await degradeApi.deleteRule(rule.id!)
    if (res.code === 0) { ElMessage.success('删除成功'); await getMachineRules() }
    else { ElMessage.error('删除失败：' + (res.msg || '未知错误')) }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getMachineRules() })
</script>

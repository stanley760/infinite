<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
      <div class="col-md-6">
        <el-button type="primary" style="float: right; margin-right: 10px" :disabled="!selectedMachine" @click="openAddDialog">
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增热点规则
        </el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">热点规则</span>
              <el-button size="small" @click="getMachineRules" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column prop="resource" label="资源名" min-width="160" show-overflow-tooltip />
                <el-table-column label="参数索引" width="90">
                  <template #default="{ row }">{{ row.paramIdx }}</template>
                </el-table-column>
                <el-table-column label="阈值类型" width="80">
                  <template #default="{ row }">{{ row.grade === 1 ? 'QPS' : '线程数' }}</template>
                </el-table-column>
                <el-table-column prop="count" label="阈值" width="80" />
                <el-table-column label="流控模式" width="80">
                  <template #default="{ row }">{{ row.clusterMode ? '集群' : '单机' }}</template>
                </el-table-column>
                <el-table-column label="参数例外项" min-width="120">
                  <template #default="{ row }">
                    <span v-if="row.paramFlowItemList?.length">
                      {{ row.paramFlowItemList.map((i: any) => `${i.object}:${i.count}`).join(', ') }}
                    </span>
                    <span v-else>-</span>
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
              <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize" :total="rules.length" layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" small />
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Param Flow Rule Dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="资源名">
          <el-input v-model="currentRule.resource" :disabled="dialogType === 'edit'" placeholder="资源名" />
        </el-form-item>
        <el-form-item label="参数索引">
          <el-input-number v-model="currentRule.paramIdx" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="阈值类型">
          <el-radio-group v-model="currentRule.grade">
            <el-radio :value="1">QPS</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="阈值">
          <el-input-number v-model="currentRule.count" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="统计窗口时长">
          <el-input-number v-model="currentRule.durationInSec" :min="1" controls-position="right" /> <span style="margin-left: 5px">秒</span>
        </el-form-item>
        <el-form-item label="是否集群">
          <el-switch v-model="currentRule.clusterMode" />
        </el-form-item>
        <el-form-item label="参数例外项">
          <div v-for="(item, idx) in currentRule.paramFlowItemList" :key="idx" style="display: flex; gap: 8px; margin-bottom: 8px">
            <el-input v-model="item.object" placeholder="参数值" size="small" style="width: 120px" />
            <el-select v-model="item.classType" placeholder="类型" size="small" style="width: 120px">
              <el-option label="int" value="int" />
              <el-option label="double" value="double" />
              <el-option label="String" value="java.lang.String" />
            </el-select>
            <el-input-number v-model="item.count" :min="0" size="small" controls-position="right" style="width: 120px" />
            <el-button type="danger" size="small" @click="currentRule.paramFlowItemList!.splice(idx, 1)" :icon="Delete" />
          </div>
          <el-button size="small" @click="currentRule.paramFlowItemList!.push({ object: '', classType: 'int', count: 0 })">+ 添加例外项</el-button>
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
import { Plus, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paramFlowApi, type ParamFlowRule } from '@/api/param-flow'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const rules = ref<ParamFlowRule[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<ParamFlowRule>({ grade: 1, paramIdx: 0, count: undefined, durationInSec: 1, paramFlowItemList: [], clusterMode: false })

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => r.resource?.toLowerCase().includes(key))
})

async function getMachineRules() {
  if (!selectedMachine.value) return
  try {
    const res = await paramFlowApi.queryRules(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) { rules.value = res.data } else { rules.value = [] }
  } catch { rules.value = [] }
}

function openAddDialog() {
  dialogType.value = 'add'; dialogTitle.value = '新增热点规则'
  const [ip, port] = selectedMachine.value.split(':')
  currentRule.value = { grade: 1, paramIdx: 0, app, ip, port: Number(port), count: undefined, durationInSec: 1, paramFlowItemList: [], clusterMode: false }
  dialogVisible.value = true
}

function openEditDialog(rule: ParamFlowRule) {
  dialogType.value = 'edit'; dialogTitle.value = '编辑热点规则'
  currentRule.value = JSON.parse(JSON.stringify(rule))
  if (!currentRule.value.paramFlowItemList) currentRule.value.paramFlowItemList = []
  dialogVisible.value = true
}

async function saveRule() {
  const rule = currentRule.value
  if (!rule.resource) { ElMessage.warning('资源名不能为空'); return }
  if (rule.paramIdx === undefined || rule.paramIdx < 0) { ElMessage.warning('参数索引必须大于等于 0'); return }
  if (rule.count === undefined || rule.count < 0) { ElMessage.warning('阈值必须大于等于 0'); return }
  try {
    if (dialogType.value === 'add') {
      const res = await paramFlowApi.newRule(rule)
      if (res.code === 0) { ElMessage.success('新增成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    } else {
      const res = await paramFlowApi.saveRule(rule.id!, rule)
      if (res.code === 0) { ElMessage.success('保存成功'); dialogVisible.value = false; await getMachineRules() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    }
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(rule: ParamFlowRule) {
  try {
    await ElMessageBox.confirm(`资源名: ${rule.resource}, 参数索引: ${rule.paramIdx}, 阈值: ${rule.count}`, '请确认是否删除如下热点规则', { confirmButtonText: '删除', type: 'warning' })
    const res = await paramFlowApi.deleteRule(rule.id!)
    if (res.code === 0) { ElMessage.success('删除成功'); await getMachineRules() }
    else { ElMessage.error('删除失败：' + (res.msg || '未知错误')) }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getMachineRules() })
</script>

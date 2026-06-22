<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
      <div class="col-md-6">
        <el-button type="primary" style="float: right; margin-right: 10px" :disabled="!selectedMachine" @click="openAddDialog">
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增 API 分组
        </el-button>
      </div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">API 管理</span>
              <el-button size="small" @click="getApiList" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column prop="apiName" label="API 名称" min-width="160" show-overflow-tooltip />
                <el-table-column label="匹配模式" min-width="200">
                  <template #default="{ row }">
                    <div v-for="(item, idx) in row.predicateItems" :key="idx">
                      {{ item.matchStrategy === 0 ? '精确' : item.matchStrategy === 1 ? '前缀' : '正则' }}: {{ item.pattern }}
                    </div>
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
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="API 名称">
          <el-input v-model="currentRule.apiName" :disabled="dialogType === 'edit'" placeholder="API 名称" />
        </el-form-item>
        <el-form-item label="匹配规则">
          <div v-for="(item, idx) in currentRule.predicateItems" :key="idx" style="display: flex; gap: 8px; margin-bottom: 8px">
            <el-select v-model="item.matchStrategy" size="small" style="width: 100px">
              <el-option label="精确" :value="0" />
              <el-option label="前缀" :value="1" />
              <el-option label="正则" :value="2" />
            </el-select>
            <el-input v-model="item.pattern" placeholder="匹配串" size="small" style="flex: 1" />
            <el-button type="danger" size="small" :icon="Delete" @click="currentRule.predicateItems!.splice(idx, 1)" />
          </div>
          <el-button size="small" @click="currentRule.predicateItems!.push({ matchStrategy: 0, pattern: '' })">+ 添加匹配规则</el-button>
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
import { gatewayApiApi, type ApiDefinition } from '@/api/gateway-api'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const rules = ref<ApiDefinition[]>([])
const searchKey = ref('')
const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<ApiDefinition>({ apiName: '', predicateItems: [{ matchStrategy: 0, pattern: '' }] })

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) => r.apiName?.toLowerCase().includes(key))
})

async function getApiList() {
  if (!selectedMachine.value) return
  try {
    const res = await gatewayApiApi.list(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) { rules.value = res.data } else { rules.value = [] }
  } catch { rules.value = [] }
}

function openAddDialog() {
  dialogType.value = 'add'; dialogTitle.value = '新增 API 分组'
  const [ip, port] = selectedMachine.value.split(':')
  currentRule.value = { apiName: '', app, ip, port: Number(port), predicateItems: [{ matchStrategy: 0, pattern: '' }] }
  dialogVisible.value = true
}

function openEditDialog(rule: ApiDefinition) {
  dialogType.value = 'edit'; dialogTitle.value = '编辑 API 分组'
  currentRule.value = JSON.parse(JSON.stringify(rule))
  if (!currentRule.value.predicateItems?.length) currentRule.value.predicateItems = [{ matchStrategy: 0, pattern: '' }]
  dialogVisible.value = true
}

async function saveRule() {
  if (!currentRule.value.apiName) { ElMessage.warning('API 名称不能为空'); return }
  try {
    if (dialogType.value === 'add') {
      const res = await gatewayApiApi.create(currentRule.value)
      if (res.code === 0) { ElMessage.success('新增成功'); dialogVisible.value = false; await getApiList() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    } else {
      const res = await gatewayApiApi.save(currentRule.value)
      if (res.code === 0) { ElMessage.success('保存成功'); dialogVisible.value = false; await getApiList() }
      else { ElMessage.error('失败：' + (res.msg || '未知错误')) }
    }
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(rule: ApiDefinition) {
  try {
    await ElMessageBox.confirm(`API 名称: ${rule.apiName}`, '请确认是否删除', { confirmButtonText: '删除', type: 'warning' })
    const res = await gatewayApiApi.delete(rule)
    if (res.code === 0) { ElMessage.success('删除成功'); await getApiList() }
    else { ElMessage.error('删除失败：' + (res.msg || '未知错误')) }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getApiList() })
</script>

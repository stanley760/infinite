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
          <el-icon><Plus /></el-icon>&nbsp;&nbsp;新增授权规则
        </el-button>
      </div>
    </div>

    <div class="separator"></div>
    <div class="container-fluid">
      <div class="row" style="margin-top: 20px; margin-bottom: 20px">
        <div class="col-md-12">
          <div class="sentinel-card">
            <div class="card-header">
              <span class="brand" style="font-size: 13px">授权规则</span>
              <el-button size="small" @click="getMachineRules" style="float: right">刷新</el-button>
              <el-input v-model="searchKey" placeholder="关键字" clearable size="small" style="width: 200px; float: right; margin-right: 10px" />
              <el-select v-model="selectedMachine" placeholder="机器" size="small" style="width: 200px; float: right; margin-right: 10px">
                <el-option v-for="opt in macOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
            </div>
            <div class="card-body" style="padding: 0">
              <el-table :data="filteredRules" stripe style="width: 100%">
                <el-table-column label="资源名" min-width="200">
                  <template #default="{ row }">{{ row.rule?.resource }}</template>
                </el-table-column>
                <el-table-column label="流控应用" min-width="120">
                  <template #default="{ row }">{{ row.rule?.limitApp }}</template>
                </el-table-column>
                <el-table-column label="授权类型" width="100">
                  <template #default="{ row }">
                    {{ row.rule?.strategy === 0 ? '白名单' : '黑名单' }}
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

    <!-- Authority Rule Dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form label-width="100px">
        <el-form-item label="资源名">
          <el-input v-model="currentRule.rule.resource" :disabled="dialogType === 'edit'" placeholder="资源名称" />
        </el-form-item>
        <el-form-item label="流控应用">
          <el-input v-model="currentRule.rule.limitApp" placeholder="指调用方，多个调用方名称用半角英文逗号（,）分隔" />
        </el-form-item>
        <el-form-item label="授权类型">
          <el-radio-group v-model="currentRule.rule.strategy">
            <el-radio :value="0">白名单</el-radio>
            <el-radio :value="1">黑名单</el-radio>
          </el-radio-group>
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
import { authorityApi, type AuthorityRule } from '@/api/authority'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string

const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

interface AuthorityRuleEntity extends AuthorityRule {
  rule: { resource: string; limitApp: string; strategy: number }
}

const rules = ref<AuthorityRuleEntity[]>([])
const searchKey = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const dialogTitle = ref('')
const currentRule = ref<AuthorityRuleEntity>({
  app,
  rule: { resource: '', limitApp: '', strategy: 0 },
})

const filteredRules = computed(() => {
  if (!searchKey.value) return rules.value
  const key = searchKey.value.toLowerCase()
  return rules.value.filter((r) =>
    r.rule?.resource?.toLowerCase().includes(key) ||
    r.rule?.limitApp?.toLowerCase().includes(key)
  )
})

async function getMachineRules() {
  if (!selectedMachine.value) return
  try {
    const res = await authorityApi.queryRules(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) {
      rules.value = res.data as AuthorityRuleEntity[]
    } else {
      rules.value = []
    }
  } catch {
    rules.value = []
  }
}

function openAddDialog() {
  dialogType.value = 'add'
  dialogTitle.value = '新增授权规则'
  currentRule.value = {
    app,
    ip: getMachineIp(),
    port: Number(getMachinePort()),
    rule: { resource: '', limitApp: '', strategy: 0 },
  }
  dialogVisible.value = true
}

function openEditDialog(rule: AuthorityRuleEntity) {
  dialogType.value = 'edit'
  dialogTitle.value = '编辑授权规则'
  currentRule.value = JSON.parse(JSON.stringify(rule))
  dialogVisible.value = true
}

async function saveRule() {
  const rule = currentRule.value
  if (!rule.rule.resource) { ElMessage.warning('资源名不能为空'); return }
  if (!rule.rule.limitApp) { ElMessage.warning('流控应用不能为空'); return }

  try {
    if (dialogType.value === 'add') {
      const res = await authorityApi.newRule(rule)
      if (res.code === 0) {
        ElMessage.success('新增成功')
        dialogVisible.value = false
        await getMachineRules()
      } else {
        ElMessage.error('失败：' + (res.msg || '未知错误'))
      }
    } else {
      const res = await authorityApi.saveRule(rule.id!, rule)
      if (res.code === 0) {
        ElMessage.success('修改成功')
        dialogVisible.value = false
        await getMachineRules()
      } else {
        ElMessage.error('失败：' + (res.msg || '未知错误'))
      }
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

async function handleDelete(ruleEntity: AuthorityRuleEntity) {
  try {
    await ElMessageBox.confirm(
      `资源名: ${ruleEntity.rule.resource}, 流控应用: ${ruleEntity.rule.limitApp}, 类型: ${ruleEntity.rule.strategy === 0 ? '白名单' : '黑名单'}`,
      '请确认是否删除如下授权规则',
      { confirmButtonText: '删除', type: 'warning' }
    )
    const res = await authorityApi.deleteRule(ruleEntity.id!)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      await getMachineRules()
    } else {
      ElMessage.error('删除失败：' + (res.msg || '未知错误'))
    }
  } catch { /* cancelled */ }
}

watch(selectedMachine, (val) => { if (val) getMachineRules() })
</script>

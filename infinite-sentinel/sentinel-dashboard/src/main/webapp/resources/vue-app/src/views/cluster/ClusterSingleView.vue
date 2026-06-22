<template>
  <div>
    <div class="row" style="margin-left: 1px; margin-top: 10px; height: 50px">
      <div class="col-md-6" style="margin-bottom: 10px"><span style="font-size: 30px; font-weight: bold">{{ app }}</span></div>
    </div>
    <div class="separator"></div>
    <div class="container-fluid" style="margin-top: 20px">
      <el-card>
        <template #header><span style="font-weight: bold">集群流控单机配置</span></template>
        <el-form label-width="120px" v-if="clusterState">
          <el-form-item label="当前模式">
            <el-tag>{{ ['未嵌入', 'Client', 'Server'][clusterState.state.mode] || '未知' }}</el-tag>
          </el-form-item>
          <el-form-item label="修改模式为">
            <el-radio-group v-model="modifyMode">
              <el-radio :value="0">未嵌入</el-radio>
              <el-radio :value="1">Client</el-radio>
              <el-radio :value="2">Server</el-radio>
            </el-radio-group>
          </el-form-item>
          <template v-if="modifyMode === 1">
            <el-form-item label="Server Host">
              <el-input v-model="clientConfig.serverHost" />
            </el-form-item>
            <el-form-item label="Server Port">
              <el-input-number v-model="clientConfig.serverPort" :min="1" controls-position="right" />
            </el-form-item>
            <el-form-item label="请求超时">
              <el-input-number v-model="clientConfig.requestTimeout" :min="1" controls-position="right" /> ms
            </el-form-item>
          </template>
          <template v-if="modifyMode === 2">
            <el-form-item label="Server Port">
              <el-input-number v-model="serverTransport.port" :min="1" controls-position="right" />
            </el-form-item>
            <el-form-item label="空闲连接超时">
              <el-input-number v-model="serverTransport.idleSeconds" :min="1" controls-position="right" /> 秒
            </el-form-item>
            <el-form-item label="最大允许 QPS">
              <el-input-number v-model="serverFlow.maxAllowedQps" :min="0" controls-position="right" />
            </el-form-item>
          </template>
          <el-form-item>
            <el-button type="primary" @click="modifyConfig" :loading="saving">保存修改</el-button>
          </el-form-item>
        </el-form>
        <el-empty v-else description="请选择机器" />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clusterConfigApi, type ClusterUniversalStatePairVO, type ClusterClientConfig, type ServerTransportConfig, type ServerFlowConfig } from '@/api/cluster'
import { useMachineSelector } from '@/composables/useRule'

const route = useRoute()
const app = route.params.app as string
const { macOptions, selectedMachine, getMachineIp, getMachinePort } = useMachineSelector(app)

const clusterState = ref<ClusterUniversalStatePairVO | null>(null)
const modifyMode = ref(0)
const saving = ref(false)

const clientConfig = ref<ClusterClientConfig>({ serverHost: '', serverPort: 0, requestTimeout: 0 })
const serverTransport = ref<ServerTransportConfig>({ port: 0, idleSeconds: 0 })
const serverFlow = ref<ServerFlowConfig>({ maxAllowedQps: 0, intervalMs: 0, sampleCount: 0 })

async function loadState() {
  if (!selectedMachine.value) return
  try {
    const res = await clusterConfigApi.getStateSingle(app, getMachineIp(), getMachinePort())
    if (res.code === 0 && res.data) {
      clusterState.value = res.data
      modifyMode.value = res.data.state?.mode || 0
      if (res.data.state?.clientConfig) {
        clientConfig.value = { ...res.data.state.clientConfig }
      }
      if (res.data.state?.serverConfig?.transport) {
        serverTransport.value = { ...res.data.state.serverConfig.transport }
      }
      if (res.data.state?.serverConfig?.flow) {
        serverFlow.value = { ...res.data.state.serverConfig.flow }
      }
    }
  } catch { /* ignore */ }
}

async function modifyConfig() {
  saving.value = true
  try {
    const request: any = {
      app,
      ip: getMachineIp(),
      port: Number(getMachinePort()),
      mode: modifyMode.value,
    }
    if (modifyMode.value === 1) {
      request.clientConfig = clientConfig.value
    }
    if (modifyMode.value === 2) {
      request.serverConfig = { transport: serverTransport.value, flow: serverFlow.value }
    }
    const res = await clusterConfigApi.modifySingle(request)
    if (res.code === 0) {
      ElMessage.success('修改成功')
      await loadState()
    } else {
      ElMessage.error('修改失败：' + (res.msg || '未知错误'))
    }
  } catch { ElMessage.error('修改失败') }
  finally { saving.value = false }
}

onMounted(() => { loadState() })
</script>

import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

/** Machine selector composable - shared across rule pages */
export function useMachineSelector(appName: string) {
  const machines = ref<any[]>([])
  const macOptions = ref<{ label: string; value: string }[]>([])
  const selectedMachine = ref('')
  const loading = ref(false)

  async function fetchMachines() {
    loading.value = true
    try {
      const { appApi } = await import('@/api/app')
      const res = await appApi.getMachines(appName)
      if (res.code === 0 && res.data) {
        machines.value = res.data
        macOptions.value = res.data
          .filter((m) => m.healthy)
          .map((m) => ({
            label: `${m.ip}:${m.port}`,
            value: `${m.ip}:${m.port}`,
          }))
        if (macOptions.value.length > 0 && !selectedMachine.value) {
          selectedMachine.value = macOptions.value[0].value
        }
      } else {
        machines.value = []
        macOptions.value = []
      }
    } catch {
      machines.value = []
      macOptions.value = []
    } finally {
      loading.value = false
    }
  }

  function getMachineIp(): string {
    return selectedMachine.value.split(':')[0]
  }

  function getMachinePort(): string {
    return selectedMachine.value.split(':')[1]
  }

  onMounted(() => {
    fetchMachines()
  })

  return {
    machines,
    macOptions,
    selectedMachine,
    loading,
    fetchMachines,
    getMachineIp,
    getMachinePort,
  }
}

/** Confirm delete dialog */
export async function confirmDelete(message: string): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    return true
  } catch {
    return false
  }
}

/** Show success message */
export function showSuccess(message = '操作成功') {
  ElMessage.success(message)
}

/** Show error message */
export function showError(message = '操作失败') {
  ElMessage.error(message)
}

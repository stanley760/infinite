import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { appApi, type AppInfo, type MachineInfo } from '@/api/app'

export const useAppStore = defineStore('app', () => {
  const apps = ref<AppInfo[]>([])
  const currentApp = ref<string>('')
  const loading = ref(false)

  const healthyApps = computed(() =>
    apps.value.filter((app) => app.shown !== false)
  )

  async function fetchApps(): Promise<AppInfo[]> {
    loading.value = true
    try {
      const res = await appApi.getBriefInfos()
      if (res.code === 0 && res.data) {
        // Preserve active state from existing apps when refreshing
        const existingMap = new Map(apps.value.map(a => [a.app, a]))
        apps.value = res.data.map((item) => {
          let healthyCount = 0
          if (item.machines) {
            for (const machine of item.machines) {
              if (machine.healthy) {
                healthyCount++
              }
            }
          }
          const existing = existingMap.get(item.app)
          return {
            ...item,
            healthyCount,
            isGateway: item.appType === 1 || item.appType === 11 || item.appType === 12,
            active: existing?.active ?? false,
          }
        })
        return apps.value
      }
      return []
    } catch {
      return []
    } finally {
      loading.value = false
    }
  }

  async function fetchMachines(app: string): Promise<MachineInfo[]> {
    try {
      const res = await appApi.getMachines(app)
      if (res.code === 0) {
        return res.data || []
      }
      return []
    } catch {
      return []
    }
  }

  function setCurrentApp(app: string) {
    currentApp.value = app
  }

  return {
    apps,
    currentApp,
    loading,
    healthyApps,
    fetchApps,
    fetchMachines,
    setCurrentApp,
  }
})

import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi, type LoginParam } from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const isLoggedIn = ref(!!localStorage.getItem('session_sentinel_admin'))
  const username = ref('')

  async function login(params: LoginParam): Promise<boolean> {
    try {
      const res = await authApi.login(params)
      if (res.code === 0) {
        localStorage.setItem('session_sentinel_admin', JSON.stringify(res.data))
        isLoggedIn.value = true
        username.value = res.data?.username || params.username
        return true
      }
      return false
    } catch {
      return false
    }
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      localStorage.removeItem('session_sentinel_admin')
      isLoggedIn.value = false
      username.value = ''
    }
  }

  async function check(): Promise<boolean> {
    try {
      const res = await authApi.check()
      if (res.code === 0) {
        isLoggedIn.value = true
        username.value = res.data?.username || ''
        return true
      }
      return false
    } catch {
      return false
    }
  }

  function initFromStorage() {
    const session = localStorage.getItem('session_sentinel_admin')
    if (session) {
      try {
        const data = JSON.parse(session)
        username.value = data.username || ''
        isLoggedIn.value = true
      } catch {
        isLoggedIn.value = false
      }
    }
  }

  // Initialize on store creation
  initFromStorage()

  return {
    isLoggedIn,
    username,
    login,
    logout,
    check,
  }
})

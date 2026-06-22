import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElNotification } from 'element-plus'

// Base URL from <base> tag, matching original Angular AuthInterceptor behavior
function getBaseUrl(): string {
  const baseTag = document.getElementsByTagName('base')[0]
  return baseTag ? baseTag.href : '/'
}

const httpClient: AxiosInstance = axios.create({
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor - handle base URL prepending (matching Angular AuthInterceptor)
httpClient.interceptors.request.use(
  (config) => {
    const baseUrl = getBaseUrl()
    if (config.url) {
      // Avoid double slash
      if (baseUrl.endsWith('/') && config.url.startsWith('/')) {
        config.url = baseUrl + config.url.substring(1)
      } else {
        config.url = baseUrl + config.url
      }
    }
    return config
  },
  (error) => Promise.reject(error)
)

// Response interceptor - handle 401 auth errors (matching Angular AuthInterceptor)
httpClient.interceptors.response.use(
  (response: AxiosResponse) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // Clear session and redirect to login
      localStorage.removeItem('session_sentinel_admin')
      // Use window.location to avoid circular router dependency
      const baseUrl = getBaseUrl()
      const loginUrl = baseUrl.endsWith('/')
        ? baseUrl + '#/login'
        : baseUrl + '/#/login'
      window.location.href = loginUrl
      return Promise.reject(error)
    }

    const msg = error.response?.data?.msg || error.message || '请求失败'
    ElNotification.error({
      title: '错误',
      message: msg,
      duration: 3000,
    })
    return Promise.reject(error)
  }
)

// API response wrapper type matching backend Result<T>
export interface ApiResult<T = any> {
  code: number
  msg: string
  data: T
}

// Generic request methods
export function get<T = any>(url: string, params?: Record<string, any>): Promise<ApiResult<T>> {
  return httpClient.get(url, { params }).then((res) => res.data)
}

export function post<T = any>(url: string, data?: any, params?: Record<string, any>): Promise<ApiResult<T>> {
  return httpClient.post(url, data, { params }).then((res) => res.data)
}

export function put<T = any>(url: string, data?: any, params?: Record<string, any>): Promise<ApiResult<T>> {
  return httpClient.put(url, data, { params }).then((res) => res.data)
}

export function del<T = any>(url: string, params?: Record<string, any>): Promise<ApiResult<T>> {
  return httpClient.delete(url, { params }).then((res) => res.data)
}

export default httpClient

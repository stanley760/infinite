import axios from 'axios';
import type { AxiosInstance } from 'axios';

const SESSION_KEY = 'session_sentinel_admin';

/** 创建 Axios 实例 */
const request: AxiosInstance = axios.create({
  timeout: 10000,
});

/** 请求拦截器：添加 ContextPath 前缀 */
request.interceptors.request.use((config) => {
  const base = document.getElementsByTagName('base')[0]?.href || '/';
  // 确保不以 // 开头
  const baseUrl = base.endsWith('/') ? base.slice(0, -1) : base;
  if (config.url && !config.url.startsWith('http')) {
    config.url = baseUrl + config.url;
  }
  return config;
});

/** 响应拦截器：401 跳转登录 */
request.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem(SESSION_KEY);
      window.location.href = '/login';
    }
    return Promise.reject(error);
  },
);

export { request, SESSION_KEY };

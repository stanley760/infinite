import { fileURLToPath, URL } from 'node:url';
import { defineConfig, loadEnv, type Plugin } from 'vite';
import react from '@vitejs/plugin-react';
import { mockMiddleware } from './mock';

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  // 用 loadEnv 显式加载 .env.[mode]：vite 不会把 .env 变量自动注入配置文件进程的
  // process.env，故此处从 env 读取网关地址（mock 开关维持原语义，仍读 process.env）
  const env = loadEnv(mode, process.cwd(), 'VITE_');
  const enableMock = process.env.VITE_ENABLE_MOCK !== 'false';
  return {
    base: './',
    plugins: [react(), enableMock ? mockPlugin() : null].filter(Boolean),
    resolve: {
      alias: {
        // 与 tsconfig.app.json 的 paths("@/*" -> "src/*") 保持一致，Vite 不读 tsconfig 的 paths
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      host: true,
      // 直连 infinite-gateway (默认 9000) 的代理，VITE_ENABLE_MOCK=false 时生效
      proxy: {
        '/admin-api': {
          target: env.VITE_GATEWAY_URL || 'http://127.0.0.1:9000',
          changeOrigin: true,
        },
      },
    },
    build: {
      outDir: 'dist',
      chunkSizeWarningLimit: 1600,
    },
  };
});

/**
 * 开发期 Mock 中间件：无后端环境（未启动 nacos/gateway/system）下拦截
 * /admin-api/** 请求并返回模拟数据，方便前端独立演示。
 */
function mockPlugin(): Plugin {
  return {
    name: 'infinite-admin-mock',
    configureServer(server) {
      server.middlewares.use('/admin-api', mockMiddleware);
    },
  };
}

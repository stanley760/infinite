import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/app': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/v1': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/v2': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/degrade': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/system': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/authority': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/paramFlow': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/metric': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/resource': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/gateway': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/cluster': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/registry': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/version': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: resolve(__dirname, '../dist'),
    emptyOutDir: true,
    assetsDir: 'assets',
  },
  base: './',
})

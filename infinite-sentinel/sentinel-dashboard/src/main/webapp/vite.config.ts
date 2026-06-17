import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src'),
    },
  },
  base: './',
  build: {
    outDir: '../webapp/resources/dist',
    emptyOutDir: true,
    rollupOptions: {
      output: {
        manualChunks: {
          'vendor-react': ['react', 'react-dom', 'react-router-dom'],
          'vendor-antd': ['antd', '@ant-design/icons'],
          'vendor-charts': ['@ant-design/charts'],
        },
      },
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/auth': 'http://localhost:8080',
      '/app': 'http://localhost:8080',
      '/v1': 'http://localhost:8080',
      '/v2': 'http://localhost:8080',
      '/cluster': 'http://localhost:8080',
      '/gateway': 'http://localhost:8080',
      '/resource': 'http://localhost:8080',
      '/system': 'http://localhost:8080',
      '/degrade': 'http://localhost:8080',
      '/authority': 'http://localhost:8080',
      '/paramFlow': 'http://localhost:8080',
      '/metric': 'http://localhost:8080',
      '/version': 'http://localhost:8080',
      '/session': 'http://localhost:8080',
      '/registry': 'http://localhost:8080',
    },
  },
});

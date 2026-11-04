import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue(), vueDevTools()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 3001,
    // 后端 CORS 白名单只认固定端口，静默漂移到 3002/3003 会让所有接口变成
    // 无法定位的 "Network Error"（403 且无 Access-Control-Allow-Origin）
    strictPort: true,
    open: true,
  },
  build: {
    chunkSizeWarningLimit: 1500,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) {
            return undefined
          }

          if (id.includes('element-plus') || id.includes('@element-plus/icons-vue')) {
            return 'ui-element'
          }

          if (id.includes('ant-design-vue')) {
            return 'ui-antd'
          }

          if (id.includes('echarts')) {
            return 'vendor-charts'
          }

          if (
            id.includes('@vueup/vue-quill') ||
            id.includes('quill') ||
            id.includes('vditor') ||
            id.includes('highlight.js') ||
            id.includes('marked') ||
            id.includes('katex')
          ) {
            return 'vendor-editor'
          }

          return 'vendor'
        },
      },
    },
  },
})

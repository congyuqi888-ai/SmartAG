import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src')
    }
  },
    server: {
    proxy: {
      // 用户类接口后端自带 /api 前缀（如 /api/user/login），不重写
      '/api/user': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false
      },
      // 文件上传后端为 /api/common/upload，不重写
      '/api/common': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false
      },
      // 传感器 / 告警 / 大棚类接口后端“不带” /api 前缀，需去掉 /api 再转发
      '/api/sensor': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/api/alert': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/api/greenhouse': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // AI 助手：后端控制器本身就是 /api/ai/**，所以不重写路径
      '/api/ai': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false
      },
      '/uploads': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false
      }
    }
  }
})

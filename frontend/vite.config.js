import { fileURLToPath, URL } from 'node:url'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      // '@/...' = 'src/...' (깊은 폴더에서 ../../../ 대신 씀)
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    proxy: {
      // 개발 전용: 5173으로 온 /api 요청을 Tomcat(8080)으로 넘김
      // changeOrigin을 쓰지 않아 요청 안의 Host 줄은 5173 그대로 둠
      // (운영 Nginx의 proxy_set_header Host $host와 같은 모양. 바꾸면 Spring이 다른 출처로 봄)
      '/api': 'http://localhost:8080',
    },
  },
})

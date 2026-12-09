import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// The Vue app runs on http://localhost:5173
// Any request starting with /api is passed on to Spring Boot on port 8080
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})

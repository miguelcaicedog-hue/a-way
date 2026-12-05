import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 80,
    strictPort: true,
    allowedHosts: ['away'],
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})

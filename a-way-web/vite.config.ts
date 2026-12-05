import fs from 'node:fs'
import path from 'node:path'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const certDir = 'C:\\Users\\Usuario\\a_way\\VOLUMNS\\certs'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 443,
    strictPort: true,
    allowedHosts: ['away'],
    https: {
      key: fs.readFileSync(path.join(certDir, 'away-key.pem')),
      cert: fs.readFileSync(path.join(certDir, 'away.pem')),
    },
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        headers: {
          'X-Forwarded-Proto': 'https',
        },
      },
    },
  },
})

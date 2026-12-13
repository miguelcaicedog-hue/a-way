import fs from 'node:fs'
import path from 'node:path'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const certDir = 'C:\\Users\\Usuario\\a_way\\VOLUMNS\\certs'

function calverVersion(): string {
  const now = new Date()
  const yyyy = now.getFullYear()
  const mm = String(now.getMonth() + 1).padStart(2, '0')
  const dd = String(now.getDate()).padStart(2, '0')
  const buildNumber = process.env.BUILD_NUMBER || '1'
  return `${yyyy}.${mm}.${dd}.${buildNumber}`
}

export default defineConfig(({ command }) => ({
  plugins: [react()],
  define: {
    __APP_VERSION__: JSON.stringify(calverVersion()),
  },
  server: {
    port: 443,
    strictPort: true,
    allowedHosts: ['away'],
    https:
      command === 'serve'
        ? {
            key: fs.readFileSync(path.join(certDir, 'away-key.pem')),
            cert: fs.readFileSync(path.join(certDir, 'away.pem')),
          }
        : undefined,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        headers: {
          'X-Forwarded-Proto': 'https',
        },
      },
    },
  },
}))

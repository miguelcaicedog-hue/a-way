import { useEffect, useState } from 'react'
import { APP_VERSION } from './version'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

type AppFooterProps = {
  className: string
}

export function AppFooter({ className }: AppFooterProps) {
  const [apiVersion, setApiVersion] = useState<string | null>(null)

  useEffect(() => {
    let cancelado = false
    fetch(`${apiBase}/api/version`, { credentials: 'include' })
      .then(async (response) => {
        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`)
        }
        return response.json() as Promise<{ version?: string }>
      })
      .then((body) => {
        if (!cancelado) {
          setApiVersion(body.version?.trim() || '—')
        }
      })
      .catch(() => {
        if (!cancelado) {
          setApiVersion('—')
        }
      })
    return () => {
      cancelado = true
    }
  }, [])

  return (
    <footer className={className}>
      <div>Created by Miguel Caicedo © All rights reserved</div>
      <div className="pie-versiones">
        Web {APP_VERSION}
        {'  |  '}
        API {apiVersion ?? '…'}
      </div>
    </footer>
  )
}

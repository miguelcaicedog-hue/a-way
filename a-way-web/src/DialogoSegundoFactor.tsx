import { useEffect, useState, type FormEvent } from 'react'
import { registrarPedidoSegundoFactor } from './segundoFactorAccion'

export function DialogoSegundoFactor() {
  const [abierto, setAbierto] = useState(false)
  const [codigo, setCodigo] = useState('')
  const [resolver, setResolver] = useState<((valor: string | null) => void) | null>(null)

  useEffect(() => {
    registrarPedidoSegundoFactor(() => new Promise((resolve) => {
      setCodigo('')
      setAbierto(true)
      setResolver(() => resolve)
    }))
    return () => registrarPedidoSegundoFactor(null)
  }, [])

  function cerrar(valor: string | null) {
    setAbierto(false)
    resolver?.(valor)
    setResolver(null)
  }

  function enviar(event: FormEvent) {
    event.preventDefault()
    if (!codigo.trim()) {
      return
    }
    cerrar(codigo.trim())
  }

  if (!abierto) {
    return null
  }

  return (
    <div className="modal-fondo" role="presentation">
      <form className="modal" role="dialog" aria-modal="true" aria-labelledby="segundo-factor-accion-titulo" onSubmit={enviar}>
        <h2 id="segundo-factor-accion-titulo">Segundo factor</h2>
        <p>Ingresa el código de Google Authenticator o un código de respaldo para continuar.</p>
        <label>
          Código
          <input value={codigo} onChange={(event) => setCodigo(event.target.value)} autoFocus autoComplete="one-time-code" />
        </label>
        <div className="actions">
          <button type="submit">Continuar</button>
          <button type="button" className="ghost" onClick={() => cerrar(null)}>Cancelar</button>
        </div>
      </form>
    </div>
  )
}

import { useEffect, useRef, useState } from 'react'
import { api } from './api'

type PagoPendiente = {
  idSuscripcion: string
  idPago: string
  nombreLiga: string
  periodoVigencia: string
  fechaCreacion: string
}

const PERIODOS = [
  { id: 'MENSUAL', label: 'Mensual' },
  { id: 'TRIMESTRAL', label: 'Trimestral' },
  { id: 'SEMESTRAL', label: 'Semestral' },
  { id: 'ANUAL', label: 'Anual' },
]

function etiquetaPeriodo(periodo: string) {
  return PERIODOS.find((item) => item.id === periodo)?.label ?? periodo
}

export function AlertaPagos({
  recarga,
  onAbrir,
}: {
  recarga: number
  onAbrir: (idSuscripcion: string) => void
}) {
  const [pagos, setPagos] = useState<PagoPendiente[]>([])
  const [abierta, setAbierta] = useState(false)
  const caja = useRef<HTMLDivElement>(null)

  function cargar() {
    return api<PagoPendiente[]>('/api/suscripciones/pagos-pendientes')
      .then((lista) => setPagos(Array.isArray(lista) ? lista : []))
      .catch(() => setPagos([]))
  }

  useEffect(() => {
    void cargar()
  }, [recarga])

  useEffect(() => {
    if (!abierta) {
      return
    }
    function cerrar(event: MouseEvent) {
      if (caja.current && !caja.current.contains(event.target as Node)) {
        setAbierta(false)
      }
    }
    document.addEventListener('mousedown', cerrar)
    return () => document.removeEventListener('mousedown', cerrar)
  }, [abierta])

  const cantidad = pagos.length

  return (
    <div className="alerta-pagos" ref={caja}>
      <button
        type="button"
        className={`alerta-pagos-boton${cantidad > 0 ? ' pendiente' : ''}`}
        aria-label={cantidad > 0 ? `${cantidad} pagos pendientes de validar` : 'Sin pagos pendientes de validar'}
        aria-expanded={abierta}
        onClick={() => {
          setAbierta((actual) => !actual)
          void cargar()
        }}
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M6 9a6 6 0 1 1 12 0c0 4 1.5 5.5 1.5 5.5H4.5S6 13 6 9z" />
          <path d="M10 18a2 2 0 0 0 4 0" />
        </svg>
        {cantidad > 0 && <span className="alerta-pagos-cantidad">{cantidad}</span>}
      </button>
      {abierta && (
        <div className="alerta-pagos-lista" role="menu">
          {pagos.length === 0 && <p>No hay pagos pendientes de validar.</p>}
          {pagos.map((pago) => (
            <button
              key={pago.idPago}
              type="button"
              role="menuitem"
              onClick={() => {
                setAbierta(false)
                onAbrir(pago.idSuscripcion)
              }}
            >
              {pago.nombreLiga} - {etiquetaPeriodo(pago.periodoVigencia)}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

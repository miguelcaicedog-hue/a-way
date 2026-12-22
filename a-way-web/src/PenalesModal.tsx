import { useEffect, useState } from 'react'
import { api } from './api'
import { puedeFuncionalidad } from './funcionalidades'
import { aDia } from './Fecha'

type Penales = {
  local: string
  visita: string
  jornadaNombre: string
  fecha: string | null
  hora: string | null
  canchaNombre: string | null
  golesLocal: number | null
  golesVisita: number | null
  penalesLocal: number | null
  penalesVisita: number | null
  editable: boolean
}

function texto(valor: number | null) {
  return valor == null ? '' : String(valor)
}

export function PenalesModal({ partidoId, onClose }: { partidoId: string; onClose: () => void }) {
  const [penales, setPenales] = useState<Penales | null>(null)
  const [local, setLocal] = useState('')
  const [visita, setVisita] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [grabado, setGrabado] = useState(false)

  useEffect(() => {
    let activo = true
    api<Penales>(`/api/resultados/partido/${partidoId}/penales`)
      .then((respuesta) => {
        if (!activo) return
        setPenales(respuesta)
        setLocal(texto(respuesta.penalesLocal))
        setVisita(texto(respuesta.penalesVisita))
      })
      .catch((caught: Error) => {
        if (activo) setError(caught.message)
      })
    return () => {
      activo = false
    }
  }, [partidoId])

  function cambiar(lado: 'local' | 'visita', valor: string) {
    if (valor !== '' && !/^\d+$/.test(valor)) return
    setGrabado(false)
    if (lado === 'local') setLocal(valor)
    else setVisita(valor)
  }

  async function grabar() {
    setError(null)
    if ((local === '') !== (visita === '')) {
      setError('Debe ingresar los penales de los dos equipos')
      return
    }
    if (local !== '' && Number(local) === Number(visita)) {
      setError('Los penales deben definir un ganador')
      return
    }
    setOcupado(true)
    try {
      const guardado = await api<Penales>(`/api/resultados/partido/${partidoId}/penales`, {
        method: 'PUT',
        body: JSON.stringify({
          penalesLocal: local === '' ? null : Number(local),
          penalesVisita: visita === '' ? null : Number(visita),
        }),
      })
      setPenales(guardado)
      setLocal(texto(guardado.penalesLocal))
      setVisita(texto(guardado.penalesVisita))
      setGrabado(true)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'No se pudieron guardar los penales')
    } finally {
      setOcupado(false)
    }
  }

  const editable = Boolean(penales?.editable)

  return (
    <div className="modal-fondo" role="presentation">
      <section className="modal partido penales" role="dialog" aria-modal="true" aria-label="MARCADOR PENALES">
        <h2 className="penales-titulo">MARCADOR PENALES</h2>
        <div className="partido-cabecera">
          <h2>
            {penales ? (
              <>
                <span className="equipo-local">{penales.local}</span>
                <span className="vs">VS</span>
                <span className="equipo-visita">{penales.visita}</span>
                <span className="dato-partido jornada">{penales.jornadaNombre}</span>
                <span className="dato-partido">{[aDia(penales.fecha), penales.hora].filter(Boolean).join(' ')}</span>
                {penales.canchaNombre && <span className="dato-partido jornada">{penales.canchaNombre}</span>}
              </>
            ) : 'Partido'}
          </h2>
          <div className="actions">
            {grabado && <span className="aviso-grabado">Grabado</span>}
            <button type="button" className="ghost" onClick={onClose}>Cerrar</button>
            {editable && puedeFuncionalidad('resultados:grabar-penales') && <button type="button" disabled={ocupado} onClick={() => void grabar()}>Grabar</button>}
          </div>
        </div>
        {error && <p className="down">{error}</p>}
        <div className="partido-cuerpo">
          {penales && (
            <>
              <p className="penales-marcador">
                Resultado del partido: {texto(penales.golesLocal)} - {texto(penales.golesVisita)}
              </p>
              <div className="penales-campos">
                <label>
                  <span className="equipo-local">{penales.local}</span>
                  <input
                    className="marcador"
                    inputMode="numeric"
                    aria-label={`Penales ${penales.local}`}
                    value={local}
                    disabled={!editable || ocupado}
                    onChange={(event) => cambiar('local', event.target.value)}
                  />
                </label>
                <label>
                  <span className="equipo-visita">{penales.visita}</span>
                  <input
                    className="marcador"
                    inputMode="numeric"
                    aria-label={`Penales ${penales.visita}`}
                    value={visita}
                    disabled={!editable || ocupado}
                    onChange={(event) => cambiar('visita', event.target.value)}
                  />
                </label>
              </div>
            </>
          )}
        </div>
      </section>
    </div>
  )
}

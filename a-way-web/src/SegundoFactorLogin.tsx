import { type FormEvent } from 'react'

export function SegundoFactorLogin({
  respaldo,
  codigo,
  error,
  enviando,
  onCodigo,
  onSubmit,
  onAlternarRespaldo,
  onVolver,
}: {
  respaldo: boolean
  codigo: string
  error: string | null
  enviando: boolean
  onCodigo: (valor: string) => void
  onSubmit: (event: FormEvent) => void
  onAlternarRespaldo: () => void
  onVolver: () => void
}) {
  return (
    <form onSubmit={onSubmit}>
      <p>
        {respaldo
          ? 'Ingresa un código de respaldo.'
          : 'Ingresa el código de 6 dígitos de Google Authenticator.'}
      </p>
      <label>
        {respaldo ? 'Código de respaldo' : 'Código'}
        <input
          name="codigoSegundoFactor"
          inputMode={respaldo ? 'text' : 'numeric'}
          autoComplete={respaldo ? 'off' : 'one-time-code'}
          value={codigo}
          onChange={(event) => onCodigo(event.target.value)}
        />
      </label>
      {error && <p className="down">{error}</p>}
      <button type="submit" disabled={enviando || codigo.trim() === ''}>
        Continuar
      </button>
      <button type="button" className="ghost" onClick={onAlternarRespaldo}>
        {respaldo ? 'Usar código de Google Authenticator' : 'Usar un código de respaldo'}
      </button>
      <button type="button" className="ghost" disabled={enviando} onClick={onVolver}>
        Volver
      </button>
    </form>
  )
}

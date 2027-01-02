type Pedido = (funcionalidad: string) => Promise<string | null>

let pedir: Pedido | null = null

export function registrarPedidoSegundoFactor(siguiente: Pedido | null) {
  pedir = siguiente
}

export async function pedirCodigoSegundoFactor(): Promise<string | null> {
  if (!pedir) {
    return null
  }
  return pedir('')
}

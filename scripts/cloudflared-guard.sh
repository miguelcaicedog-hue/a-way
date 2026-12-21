#!/bin/sh
# Vigila away-cloudflared (quick tunnel). Si el hostname murió o Cloudflare
# reporta "Tunnel not found", recrea el túnel, actualiza la URL y reinicia
# a-way-core con TIKTOK_REDIRECT_URI / CORS nuevos.
# Sin internet no recrea el túnel ni a-way-core.
set -eu

CONTAINER="${CLOUDFLARED_CONTAINER:-away-cloudflared}"
COMPOSE_FILE="${COMPOSE_FILE:-/work/docker-compose.yml}"
URL_FILE="${URL_FILE:-/work/.tiktok-tunnel-url}"
INTERVAL_SEC="${CHECK_INTERVAL_SEC:-60}"
COOLDOWN_SEC="${RECREATE_COOLDOWN_SEC:-120}"
LAST_RECREATE=0
HAVE_CURL=0

log() {
  echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) [cloudflared-guard] $*"
}

internet_available() {
  if [ "${AWAY_SIMULAR_SIN_INTERNET:-0}" = "1" ]; then
    return 1
  fi
  if command -v nc >/dev/null 2>&1; then
    nc -z -w 4 1.1.1.1 443 >/dev/null 2>&1
    return $?
  fi
  if command -v curl >/dev/null 2>&1; then
    curl -sS -o /dev/null --connect-timeout 4 --max-time 4 https://1.1.1.1/ >/dev/null 2>&1
    code=$?
    # Cualquier respuesta HTTP implica salida a internet; fallo de conexión es distinto.
    [ "$code" -eq 0 ] || [ "$code" -eq 22 ]
    return $?
  fi
  if command -v wget >/dev/null 2>&1; then
    wget -q -T 4 -O /dev/null https://1.1.1.1/ >/dev/null 2>&1
    return $?
  fi
  return 1
}

if command -v curl >/dev/null 2>&1; then
  HAVE_CURL=1
elif internet_available; then
  log "instalando curl..."
  if apk add --no-cache curl >/dev/null 2>&1 && command -v curl >/dev/null 2>&1; then
    HAVE_CURL=1
  else
    log "aviso: no se pudo instalar curl; se omite la comprobación HTTP del túnel"
  fi
else
  log "sin internet: no se instala curl"
fi

running() {
  [ "$(docker inspect -f '{{.State.Running}}' "$CONTAINER" 2>/dev/null || echo false)" = "true" ]
}

latest_url() {
  docker logs "$CONTAINER" 2>&1 | grep -oE 'https://[a-zA-Z0-9-]+\.trycloudflare\.com' | tail -n 1 || true
}

logs_unhealthy() {
  tail_txt="$(docker logs --tail 80 "$CONTAINER" 2>&1 || true)"
  echo "$tail_txt" | grep -qE 'Tunnel not found|Unauthorized:[[:space:]]*Tunnel not found'
}

url_reachable() {
  url="$1"
  [ -n "$url" ] || return 1
  if [ "$HAVE_CURL" -ne 1 ]; then
    return 0
  fi
  code="$(curl -sS -o /dev/null -w '%{http_code}' --connect-timeout 8 --max-time 15 "${url}/api/health" 2>/dev/null || echo 000)"
  case "$code" in
    000) return 1 ;;
    *) return 0 ;;
  esac
}

tunnel_healthy() {
  running || return 1
  url="$(latest_url)"
  [ -n "$url" ] || return 1
  logs_unhealthy && return 1
  url_reachable "$url"
}

core_encryption_key() {
  if [ -n "${APP_CIFRADO_LLAVE:-}" ]; then
    printf '%s' "$APP_CIFRADO_LLAVE"
    return 0
  fi
  cid="$(docker compose -f "$COMPOSE_FILE" ps -aq a-way-core 2>/dev/null | head -n 1 || true)"
  if [ -z "$cid" ]; then
    cid="$(docker ps -aq --filter name=a-way-core | head -n 1 || true)"
  fi
  [ -n "$cid" ] || return 0
  docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$cid" 2>/dev/null \
    | sed -n 's/^APP_CIFRADO_LLAVE=//p' \
    | head -n 1
}

recreate_tunnel() {
  if ! internet_available; then
    log "sin internet: el túnel de TikTok no está disponible; no se recrea el túnel ni a-way-core"
    return 0
  fi

  now="$(date +%s)"
  if [ "$LAST_RECREATE" -gt 0 ]; then
    elapsed=$((now - LAST_RECREATE))
    if [ "$elapsed" -lt "$COOLDOWN_SEC" ]; then
      log "cooldown ${elapsed}s/${COOLDOWN_SEC}s; no recrear aún"
      return 0
    fi
  fi

  log "recreando $CONTAINER (túnel muerto o ausente)..."
  docker compose -f "$COMPOSE_FILE" stop cloudflared >/dev/null 2>&1 || true
  docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
  docker compose -f "$COMPOSE_FILE" up -d --pull never cloudflared

  url=""
  i=0
  while [ "$i" -lt 10 ]; do
    i=$((i + 1))
    if running; then
      url="$(latest_url)"
      if [ -n "$url" ] && ! logs_unhealthy; then
        sleep 2
        if url_reachable "$url"; then
          break
        fi
        log "esperando DNS/HTTP del túnel ($i): $url"
      else
        log "esperando URL en logs ($i)"
      fi
    else
      log "esperando contenedor ($i)"
    fi
    sleep 2
  done

  if [ -z "$url" ]; then
    log "aviso: no se obtuvo URL tras recrear; el túnel de TikTok no está disponible"
    LAST_RECREATE="$now"
    return 1
  fi

  printf '%s' "$url" > "$URL_FILE"
  redirect="${url}/api/tiktok/oauth/callback"
  cors="https://away,https://localhost,http://away,http://localhost,${url}"

  log "túnel nuevo: $url"
  log "tiktok-redirect: $redirect"
  log "actualiza Redirect URI en TikTok Developers si cambió"

  # Reinyectar redirect/CORS en la API si el servicio está definido/corriendo.
  if docker compose -f "$COMPOSE_FILE" ps --status running --services 2>/dev/null | grep -qx 'a-way-core'; then
    key="$(core_encryption_key)"
    if [ -z "$key" ]; then
      log "aviso: no se encontró APP_CIFRADO_LLAVE; no se recrea a-way-core para no dejar la API sin la llave"
    else
      log "recreando a-way-core con TIKTOK_REDIRECT_URI nuevo..."
      TIKTOK_REDIRECT_URI="$redirect" \
        APP_CORS_ALLOWED_ORIGINS="$cors" \
        APP_CIFRADO_LLAVE="$key" \
        docker compose -f "$COMPOSE_FILE" up -d --no-deps --force-recreate a-way-core
    fi
  else
    log "a-way-core no está running; solo se guardó $URL_FILE (el próximo up inyectará el redirect)"
  fi

  LAST_RECREATE="$(date +%s)"
}

log "iniciado; intervalo=${INTERVAL_SEC}s contenedor=$CONTAINER"
sleep 15

while true; do
  if ! internet_available; then
    log "sin internet: el túnel de TikTok no está disponible; no se recrea el túnel ni a-way-core"
  elif tunnel_healthy; then
    url="$(latest_url)"
    printf '%s' "$url" > "$URL_FILE"
    log "ok $url"
  else
    log "túnel no saludable; recuperando..."
    recreate_tunnel || true
  fi
  sleep "$INTERVAL_SEC"
done

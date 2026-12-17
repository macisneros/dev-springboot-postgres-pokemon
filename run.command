#!/usr/bin/env bash
set -euo pipefail

on_error() {
  local exit_code=$?
  if [ "$exit_code" -ne 0 ] && [ "$exit_code" -ne 130 ]; then
    echo ""
    echo "El servidor terminó con error (código $exit_code)."
    if [ -t 0 ]; then
      read -r -p "Presiona Enter para cerrar..." _
    fi
  fi
}
trap on_error EXIT

# Cambiar al directorio del proyecto (necesario al abrir con doble clic desde Finder)
cd "$(dirname "$0")"

# Detectar JAVA_HOME en macOS si Finder no cargó las variables de la terminal
if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME_DETECTED="$(/usr/libexec/java_home 2>/dev/null || true)"
  if [ -n "$JAVA_HOME_DETECTED" ]; then
    export JAVA_HOME="$JAVA_HOME_DETECTED"
  fi
fi

# Cargar variables de entorno desde .env si existe (sin evaluar caracteres especiales como '&')
if [ -f ".env" ]; then
  echo "Cargando variables desde .env..."
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|\#*) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    export "$key=$value"
  done < ".env"
fi

chmod +x ./mvnw

echo "=========================================================="
echo " Levantando dev-springboot-postgres-pokemon (puerto 8080)"
echo " Presiona Ctrl+C para detener el servidor"
echo "=========================================================="

./mvnw spring-boot:run "$@"

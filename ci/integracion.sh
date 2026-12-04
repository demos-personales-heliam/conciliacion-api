#!/usr/bin/env bash
# Prueba de integración de conciliacion-api con un pagos-api real (Karate).
# La usan dos pipelines: el de conciliacion-api (contra el pagos-api que está en QA) y el de pagos-api
# (contra el build nuevo, antes de promoverlo). Recibe la URL del pagos-api real en PAGOS_API_URL.
set -euo pipefail
: "${PAGOS_API_URL:?Falta PAGOS_API_URL: la URL del pagos-api real}"
KARATE_VERSION="${KARATE_VERSION:-1.5.1}"
KARATE_JAR="${KARATE_JAR:-.herramientas/karate.jar}"
mkdir -p build "$(dirname "$KARATE_JAR")"

if [ ! -f "$KARATE_JAR" ]; then
  echo "Descargando Karate ${KARATE_VERSION}"
  curl -fsSL -o "$KARATE_JAR" "https://github.com/karatelabs/karate/releases/download/v${KARATE_VERSION}/karate-${KARATE_VERSION}.jar"
fi
if [ ! -f target/quarkus-app/quarkus-run.jar ]; then
  echo "Compilando conciliacion-api"
  mvn -B -ntp -q package -DskipTests
fi

echo "Levantando conciliacion-api contra ${PAGOS_API_URL}"
PAGOS_API_URL="$PAGOS_API_URL" nohup java -jar target/quarkus-app/quarkus-run.jar > build/conciliacion-api.log 2>&1 &
PID=$!
trap 'kill $PID 2>/dev/null || true' EXIT
for i in $(seq 1 60); do
  curl -s -o /dev/null "http://localhost:8081/conciliaciones?estado=APROBADO" && break
  [ "$i" = 60 ] && { echo "conciliacion-api no respondió"; tail -40 build/conciliacion-api.log; exit 1; }
  sleep 1
done

rm -rf build/integracion
java -DbaseUrl=http://localhost:8081 -DpagosUrl="$PAGOS_API_URL" \
  -jar "$KARATE_JAR" -g src/test/karate -o build/integracion -f cucumber:json src/test/karate/integracion

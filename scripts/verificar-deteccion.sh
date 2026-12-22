#!/usr/bin/env bash
# Ejecuta los casos con un defecto del emulador y comprueba que fallan los previstos y ningún otro.
# Con "ninguno" comprueba que, si el backend funciona bien, todo pasa.
# Uso: bash scripts/verificar-deteccion.sh A
# Autor: Fredy Ardila
set -euo pipefail
cd "$(dirname "$0")/.."

defecto="${1:?Indica un defecto: ninguno, A, B, PAGO_SIN_CLAVE, COBRO_PRIMER_DIA o CUPO_SIN_BLOQUEO}"
posibles="" # Casos que también pueden detectarlo, según cómo coincidan dos ejecuciones simultáneas.
case "$defecto" in
  ninguno)          esperados="" ;;
  A)                esperados="4" ;;
  B)                esperados="1 2" ;;
  PAGO_SIN_CLAVE)   esperados="2"; posibles="1" ;;
  COBRO_PRIMER_DIA) esperados="3" ;;
  CUPO_SIN_BLOQUEO) esperados="6" ;;
  *) echo "Defecto desconocido: $defecto" >&2; exit 2 ;;
esac

rm -rf target/failsafe-reports
# El resultado se decide con el reporte y no con el código de salida: con un defecto, debe fallar.
sh ./mvnw -B -ntp -q test-compile failsafe:integration-test -Ddefectos="$defecto" || true

reporte=target/failsafe-reports/TEST-com.membresias.pruebas.EjecutarCasosIT.xml
if ! grep -q '<testcase ' "$reporte" 2> /dev/null; then
  echo "Las pruebas no llegaron a ejecutarse" >&2
  exit 2
fi

fallidos=$(awk '/<testcase /{caso=$0} /<(failure|error)[ >]/{print caso}' "$reporte" \
  | sed -E 's/.*name="Caso ([0-9]+).*/\1/' | sort -un | tr '\n' ' ' | sed 's/ $//')

echo "Error reproducido:      $defecto"
echo "Casos que deben fallar: ${esperados:-ninguno}"
echo "Casos que fallaron:     ${fallidos:-ninguno}"

for caso in $esperados; do
  [[ " $fallidos " == *" $caso "* ]] || { echo "El caso $caso NO lo detectó"; exit 1; }
done
for caso in $fallidos; do
  [[ " $esperados $posibles " == *" $caso "* ]] || { echo "Falló un caso no previsto: $caso"; exit 1; }
done
echo "Correcto"

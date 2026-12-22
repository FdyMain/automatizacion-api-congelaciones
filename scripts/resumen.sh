#!/usr/bin/env bash
# Escribe en Markdown el resumen que se ve en la página de la ejecución de GitHub Actions.
# Autor: Fredy Ardila
set -euo pipefail
cd "$(dirname "$0")/.."

resumen=target/failsafe-reports/failsafe-summary.xml
detalle=target/failsafe-reports/TEST-com.membresias.pruebas.EjecutarCasosIT.xml
echo "## Pruebas de API: congelación de membresías"
echo
if [ ! -f "$resumen" ] || [ ! -f "$detalle" ]; then
  echo "Las pruebas no llegaron a ejecutarse. Revisa el paso anterior."
  exit 0
fi

valor() { sed -nE "s/.*<$1>([0-9]+)<\/$1>.*/\1/p" "$resumen" | head -1; }
total=$(valor completed); fallidas=$(valor failures); errores=$(valor errors); omitidas=$(valor skipped)

echo "| Total | Aprobadas | Fallidas | Con error | Omitidas |"
echo "|---|---|---|---|---|"
echo "| $total | $((total - fallidas - errores - omitidas)) | $fallidas | $errores | $omitidas |"
echo

if [ "$((fallidas + errores))" -gt 0 ]; then
  echo "**Escenarios que no pasaron**"
  echo
  awk '/<testcase /{caso=$0} /<(failure|error)[ >]/{print caso}' "$detalle" \
    | sed -E 's/.*<testcase name="([^"]*)".*/- \1/; s/ - .* - Ejemplos - Example #[0-9.]+: / - /; s/&lt;/</g; s/&gt;/>/g; s/&quot;/"/g; s/&amp;/\&/g'
  echo
fi

case "${DEFECTOS:-A,B}" in
  ninguno) echo "El emulador se ejecutó con el comportamiento correcto: todo debe pasar." ;;
  A,B) echo "El emulador reproduce los hallazgos A y B del backend. **Es correcto que fallen los casos 1, 2 y 4** (este último, solo con 60 días). Cualquier otro fallo es nuevo." ;;
  *) echo "El emulador se ejecutó con estos errores: **$DEFECTOS**." ;;
esac
echo
echo "El informe completo está en **Artifacts > ${INFORME}**. Descárgalo, descomprímelo y abre \`index.html\`."

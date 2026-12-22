# Pruebas de API

**Autor:** Fredy Ardila

## Qué se prueba

Cinco casos del documento de escenarios, que producen 14 ejecuciones. Cada uno está en un archivo `.feature` de `src/test/resources/features`.

| Caso | Qué comprueba | Ejecuciones | Resultado hoy |
|---|---|---|---|
| **1** | Procesar dos veces la misma congelación corre el vencimiento una sola vez | 2: seguidas y simultáneas | **Falla** por el hallazgo B |
| **2** | Un fallo al avisar a Pagos se recupera sin duplicar efectos | 4: una por fallo | **Falla** por el hallazgo B |
| **3** | No se cobra el primer día aunque la Lambda no haya corrido | 2: el caso y su control | Pasa |
| **4** | La API acepta de 7 a 60 días | 5: 6, 7, 59, 60 y 61 días | **Falla con 60 días** por el hallazgo A |
| **6** | Dos solicitudes simultáneas no superan el cupo de 90 días | 1 | Pasa |

Los fallos son esperados: el emulador reproduce los errores del backend. Con `-Ddefectos=ninguno` pasan los 14.

**Diferencias con el documento de casos:**

- El caso 1 suma una variante con dos ejecuciones simultáneas de la Lambda.
- El caso 3 suma un escenario de control.
- El caso 4 solo incluye las filas de la API. Las de la Web no se automatizan aquí.

## Del .feature al código

```gherkin
Entonces GET /membresias/{id} responde 200 con vencimiento 20/04/2026
```

Cucumber busca el método cuya expresión coincide con ese texto y le pasa los valores:

```java
@Entonces("^GET /membresias/\\{id} responde (\\d+) con vencimiento (\\d{2}/\\d{2}/\\d{4})$")
public void vencimiento(int codigo, LocalDate esperado) {
    assertThat(consultarMembresia(codigo).fecha("vencimiento"))
            .as("vencimiento de la membresía")
            .isEqualTo(esperado);
}
```

| Pieza | Responsabilidad |
|---|---|
| `EjecutarCasosIT` | Punto de entrada: ejecuta todos los `.feature` |
| `PasosDePreparacion` | Pasos `Dado`: datos y fecha |
| `PasosDeAccion` | Pasos `Cuando`: solicitudes, Lambda y cobros |
| `PasosDeVerificacion` | Pasos `Entonces`: comparan el resultado con la regla |
| `Contexto` | Lo que comparten los pasos de un escenario |
| `Ganchos` | Arranca un emulador nuevo antes de cada escenario y lo cierra al final |
| `CongelacionesCliente` | Rutas de negocio: las que tendría el servicio real |
| `ControlCliente` y `PagosCliente` | Preparan el emulador y consultan qué recibió Pagos |
| `ClienteHttp` | Envía con Playwright y adjunta cada petición y respuesta a Allure |

## Decisiones técnicas

- **Playwright sin navegador.** Se usa `APIRequestContext`, su cliente HTTP, y se desactiva la descarga de navegadores.
- **Escenarios aislados.** Cada uno estrena emulador, puertos y datos. Se pueden ejecutar en cualquier orden.
- **Sin esperas fijas.** La fecha se fija a mano, así que nada depende del reloj del equipo ni de la 1:00 a. m.
- **Concurrencia real.** En los casos 1 y 6, dos hilos esperan en una barrera (`CyclicBarrier`) y salen a la vez. Cada hilo crea su propio Playwright, porque una instancia no se puede compartir entre hilos.
- **El caso 2 comprueba que el fallo ocurrió.** Antes de reintentar, revisa el estado intermedio. Sin eso, la prueba pasaría aunque el fallo nunca se hubiera producido.
- **El caso 3 tiene un escenario de control.** Un afiliado sin congelación, al que sí se le cobra. Sin él, el caso pasaría aunque el proceso de cobros no hiciera nada.
- **Failsafe en lugar de Surefire.** Permite generar el informe después de las pruebas y antes de marcar el resultado, así que también existe cuando algo falla. Por eso el comando es `verify` y no `test`.

## Informe de Allure

Se genera en `target/informe-allure/index.html`: un solo archivo que se abre con doble clic y se puede compartir. Cada ejecución guarda además una copia en `informes/<fecha>_<hora>/`.

- **Resultados:** las pruebas agrupadas por caso, con sus pasos y el JSON de cada petición y respuesta.
- **Categorías:** agrupa los fallos en hallazgo A, hallazgo B, otra regla que no se cumple y problema de la prueba o del emulador. Las dos últimas deberían estar vacías: si aparece algo ahí, es nuevo.
- **Gráficas** (menú *Report*, arriba a la izquierda): resultado, severidad, duración y evolución entre ejecuciones.
- **Variables:** entorno, rama y errores del backend reproducidos.

La presentación se configura en `allurerc.mjs`.

## ¿Falla el backend o falla la automatización?

Tres pruebas de que el rojo viene del backend:

1. **El mensaje compara contra la regla.** Por ejemplo, vencimiento esperado 20/04/2026 y obtenido 10/05/2026, con el JSON de la respuesta adjunto.
2. **Sin los errores, todo pasa**, con los mismos `.feature` y el mismo código: `-Ddefectos=ninguno`. El pipeline hace las dos ejecuciones.
3. **Cada error lo detectan los casos previstos y ningún otro.** Se comprueba en local, un error a la vez:

```bash
bash scripts/verificar-deteccion.sh A     # en Windows, desde Git Bash
```

| Error | Casos que fallan |
|---|---|
| `ninguno` | Ninguno |
| `A` | 4, solo con 60 días |
| `B` | 1 y 2 |
| `PAGO_SIN_CLAVE` | 2, y a veces el 1 |
| `COBRO_PRIMER_DIA` | 3 |
| `CUPO_SIN_BLOQUEO` | 6 |

Los tres últimos son hipotéticos y nunca se activan solos: demuestran que los casos 3 y 6, que hoy pasan, también saben fallar.

## Qué demuestran y qué no

Demuestran que los casos están bien planteados y que detectan estos errores. **No certifican el sistema real:** se ejecutan contra un emulador, y las rutas, los códigos y los nombres de error son supuestos, porque no se cuenta con el contrato de la API.

Para usarlas contra un ambiente real habría que cambiar las direcciones en `Contexto`, ajustar `CongelacionesCliente` al contrato y reemplazar `ControlCliente` por la forma real de preparar datos y ejecutar la Lambda. Los `.feature` casi no cambiarían.

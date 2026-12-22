# Pruebas de API: congelación de membresías

Cinco casos de prueba escritos en Gherkin (`.feature`) y automatizados con **Cucumber** y **Playwright para Java**, con informe en **Allure**. Se ejecutan contra un emulador incluido en el proyecto: no hay que desplegar ni instalar ningún servicio.

> **Es normal que la ejecución termine en rojo.** El emulador reproduce los hallazgos A y B del backend, y los casos 1, 2 y 4 los detectan. Con el backend corregido (`-Ddefectos=ninguno`) todo pasa.

| Documento | Contenido |
|---|---|
| [docs/API-TESTING.md](docs/API-TESTING.md) | Qué se prueba, cómo está organizado y cómo leer el informe |
| [docs/EMULADOR.md](docs/EMULADOR.md) | Qué simula el emulador, sus rutas y los errores del backend que reproduce |

## Ejecutar en tu computador

Solo necesitas **Java 17 o superior** e internet la primera vez. Maven no hace falta: el proyecto trae su propio lanzador.

```bash
./mvnw clean verify        # Linux, macOS o Git Bash
.\mvnw.cmd clean verify    # Windows
```

Al terminar, abre **`target/informe-allure/index.html`** con doble clic. El informe se genera aunque haya pruebas fallidas.

Ese archivo es siempre el último. Además, cada ejecución guarda una copia en **`informes/<fecha>_<hora>/index.html`**, fuera de `target` para que `clean` no la borre. La carpeta no se sube a git y no se limpia sola: borra las copias que no necesites.

**Resultado esperado: 14 escenarios, 7 aprobados y 7 fallidos.** Maven termina con `BUILD FAILURE` porque hay pruebas fallidas, no porque el proyecto esté roto.

| Caso | Resultado | Motivo |
|---|---|---|
| 1. Doble proceso de la Lambda | Falla (2 de 2) | Hallazgo B: el vencimiento queda en 10/05/2026 y no en 20/04/2026 |
| 2. Fallos al avisar a Pagos | Falla (4 de 4) | Hallazgo B: el reintento vuelve a correr el vencimiento |
| 3. Cobro del primer día | Pasa (2 de 2) | |
| 4. Límites de duración | Falla 1 de 5 | Hallazgo A: con 60 días responde 422 y no 201 |
| 6. Cupo anual | Pasa (1 de 1) | |

La primera ejecución descarga las dependencias y Allure (unos 300 MB en la carpeta `.allure`), así que tarda más.

| Para                                  | Comando                                               |
|---------------------------------------|-------------------------------------------------------|
| Backend corregido: todo debe pasar    | `./mvnw clean verify -Ddefectos=ninguno`              |
| Solo el hallazgo A                    | `./mvnw clean verify -Ddefectos=A`                    |
| Un solo caso                          | `./mvnw clean verify "-Dcucumber.filter.tags=@caso4"` |
| Por etiqueta                          | `./mvnw clean verify "-Dcucumber.filter.tags=@pagos"` |
| Ejecutar simulando resultados project | `./mvnw clean verify`                                 |
| Levantar solo el emulador             | `./mvnw compile exec:java`                            |

En IntelliJ también puedes ejecutar la clase `EjecutarCasosIT`; así no se genera el informe, solo los resultados.

## Ejecutar en GitHub Actions

El flujo [`pruebas-api.yml`](.github/workflows/pruebas-api.yml) corre al subir cambios a `main` o `feature`, al abrir un pull request hacia `main` y a mano:

1. Abre **Actions > Pruebas de API > Run workflow**.
2. Elige qué errores del backend reproducir (por defecto, A y B) y ejecuta.
3. Al terminar, descarga **informe-allure** en la sección *Artifacts* y abre `index.html`.

El flujo tiene dos partes:

- **Pruebas e informe:** ejecuta los casos con los hallazgos A y B. **Queda en rojo mientras el backend tenga esos errores**, y el informe se publica igual. El resumen de la ejecución dice qué escenarios fallaron y si era lo previsto.
- **Verificación:** debe quedar en **verde**. Comprueba que sin errores todo pasa, y que cada error lo detectan los casos previstos y ningún otro. Así se demuestra que el rojo viene del backend y no de la automatización.

**Informe en línea (opcional).** Para publicarlo en GitHub Pages, elige *GitHub Actions* en **Settings > Pages** y crea la variable `PUBLICAR_INFORME` con valor `true` en **Settings > Secrets and variables > Actions > Variables**. La página será pública.

## Estructura

```
src/main/java/.../emulador      Emulador
  congelaciones/                API y reglas de negocio, Lambda y cobros
  pagos/                        Proveedor de pagos, con fallos a pedido
  http/                         Servidor y cliente HTTP mínimos
src/test/resources/features     Casos de prueba en Gherkin
src/test/java/.../pruebas       Automatización
  EjecutarCasosIT               Punto de entrada
  pasos/                        Traducen cada paso del .feature a código
  clientes/                     Peticiones HTTP con Playwright
  datos/                        Afiliados ficticios
scripts/                        Verificación y resumen del pipeline
allurerc.mjs                    Presentación del informe
```

## Ramas

- `main`: versión estable.
- `feature`: desarrollo. Los cambios llegan a `main` por pull request, con la verificación en verde.

# Pruebas de API: congelación de membresías

Cinco casos de prueba escritos en Gherkin (`.feature`) y automatizados con **Cucumber** y **Playwright para Java**, con informe en **Allure**. Se ejecutan contra un emulador incluido en el proyecto: no hay que desplegar ni instalar ningún servicio.

**Autor:** Fredy Ardila · **Repositorio:** [github.com/FdyMain/automatizacion-api-congelaciones](https://github.com/FdyMain/automatizacion-api-congelaciones) · **Ejecuciones:** [GitHub Actions](https://github.com/FdyMain/automatizacion-api-congelaciones/actions/workflows/pruebas-api.yml)

> **Es normal que la ejecución termine en rojo.** El emulador reproduce los hallazgos A y B del backend, y los casos 1, 2 y 4 los detectan. Con el backend corregido (`-Ddefectos=ninguno`) todo pasa.

| Documento | Contenido |
|---|---|
| [docs/API-TESTING.md](docs/API-TESTING.md) | Qué se prueba, cómo está organizado y cómo leer el informe |
| [docs/EMULADOR.md](docs/EMULADOR.md) | Qué simula el emulador, sus rutas y los errores del backend que reproduce |

## Ejecutar en tu computador

Solo necesitas **Java 17 o superior** e internet la primera vez. Maven no hace falta: el proyecto trae su propio lanzador.

```bash
git clone https://github.com/FdyMain/automatizacion-api-congelaciones.git
cd automatizacion-api-congelaciones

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

1. Abre [**Pruebas de API**](https://github.com/FdyMain/automatizacion-api-congelaciones/actions/workflows/pruebas-api.yml) en Actions, pulsa **Run workflow** y ejecuta. Requiere permiso de escritura en el repositorio; sin él, puedes consultar la última ejecución.
2. Al terminar, descarga el informe en la sección *Artifacts*, descomprímelo y abre `index.html`.

Hace dos ejecuciones de los mismos casos:

| Trabajo | Comando | Resultado esperado | Informe |
|---|---|---|---|
| **Con hallazgos A y B** | `./mvnw clean verify` | **Rojo:** 7 de 14 fallan | `informe-allure-con-hallazgos-a-y-b` |
| **Todos exitosos (sin hallazgos)** | `./mvnw clean verify -Ddefectos=ninguno` | **Verde:** pasan los 14 | `informe-allure-todos-exitosos` |

El rojo es correcto mientras el backend tenga los hallazgos. El verde, con los mismos casos y el mismo código, demuestra que el error está en el backend y no en la automatización. El resumen de cada ejecución dice qué escenarios fallaron.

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
- `feature`: desarrollo. Los cambios llegan a `main` por pull request, con el trabajo "Todos exitosos (sin hallazgos)" en verde.

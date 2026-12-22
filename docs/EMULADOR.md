# Emulador

**Autor:** Fredy Ardila

Reemplaza dos sistemas que no están disponibles para las pruebas: la **API de congelaciones** (con su Lambda y el proceso de cobros) y el **proveedor de pagos**. Está escrito en Java, usa el servidor HTTP del JDK y guarda los datos en memoria.

No es un conjunto de respuestas fijas: **aplica las reglas**, y reproduce los dos errores del backend que afectan a estos casos: los hallazgos A y B.

## Cómo funciona

```
Pruebas ──HTTP──> API de congelaciones ──HTTP──> Pagos
                          ^                        │
                          └──── confirmación ──────┘
```

Son dos servidores separados que se hablan por HTTP. Así se pueden provocar fallos reales de comunicación, como una conexión que se corta sin respuesta.

En las pruebas arranca y se apaga solo, en puertos libres. Para explorarlo con Postman:

```bash
./mvnw compile exec:java                      # con los hallazgos A y B
./mvnw compile exec:java -Ddefectos=ninguno   # comportamiento correcto
```

La API queda en `http://127.0.0.1:8080` y Pagos en `http://127.0.0.1:8081`. Se detiene con Ctrl+C.

## Reglas que aplica

Este es el comportamiento correcto. Los errores que se reproducen sobre él están en [Errores del backend](#errores-del-backend).

| Regla | Respuesta si no se cumple |
|---|---|
| Membresía activa | 422 `MEMBRESIA_INACTIVA` |
| Sin pagos pendientes | 422 `PAGO_PENDIENTE` |
| De 7 a 60 días | 422 `DURACION_INVALIDA` |
| Empieza entre mañana y 30 días después | 422 `FECHA_INICIO_INVALIDA` |
| No se cruza con otra congelación | 409 `CONGELACION_CRUZADA` |
| Máximo 90 días por año calendario | 422 `CUPO_ANUAL_SUPERADO` |

**Al activar**, la Lambda sigue este orden:

1. Corre el vencimiento y el próximo cobro, y marca la congelación para no volver a hacerlo.
2. Pide a Pagos suspender el cobro, con el identificador de la congelación como clave de idempotencia (`Idempotency-Key`).
3. Cuando Pagos confirma, la congelación pasa de `PROGRAMADA` a `ACTIVA`.

Si algo falla en el camino, la siguiente ejecución retoma lo que falta. La marca del paso 1 y la clave del paso 2 evitan duplicar efectos.

## Rutas

**API de congelaciones**

| Ruta | Uso |
|---|---|
| `POST /congelaciones` | Solicitar: `{"afiliadoId":"AF-1","inicio":"2026-03-10","dias":20}` |
| `GET /congelaciones/{id}` | Consultar una |
| `GET /congelaciones?afiliado={id}` | Listar las de un afiliado |
| `GET /membresias/{id}` | Vencimiento, próximo cobro y cupo disponible |
| `POST /pagos/confirmaciones` | Recibir la confirmación de Pagos |

**Proveedor de pagos**

| Ruta | Uso |
|---|---|
| `POST /suspensiones` | Suspender los cobros de un afiliado |
| `POST /cobros` | Registrar un cobro |

**Control de la prueba.** Empiezan por `/emulador` y no existirían en el sistema real.

| Servicio | Ruta | Uso |
|---|---|---|
| API | `POST /emulador/afiliados` | Crear un afiliado ficticio |
| API | `PUT /emulador/reloj` | Fijar fecha y hora: `{"fechaHora":"2026-03-10T01:00:00"}` |
| API | `POST /emulador/lambda/ejecuciones` | Ejecutar la Lambda |
| API | `PUT /emulador/lambda/caida` | Hacer que la próxima ejecución se caiga antes de avisar a Pagos |
| API | `POST /emulador/cobros/ejecuciones` | Ejecutar el proceso de cobros |
| Pagos | `GET /emulador/suspensiones`, `/cobros` y `/confirmaciones` | Ver qué recibió y qué envió |
| Pagos | `PUT /emulador/fallo` | Programar un fallo: `{"tipo":"ERROR_500"}` |

**Fallos de Pagos.** Cada uno ocurre una sola vez, en la siguiente suspensión:

| Tipo | Qué pasa |
|---|---|
| `RESPUESTA_PERDIDA` | Suspende el cobro, pero corta la conexión sin contestar |
| `ERROR_500` | Contesta 500 y no suspende |
| `CONFIRMACION_DOBLE` | Suspende y confirma dos veces |

## Errores del backend

La opción `-Ddefectos` elige qué errores reproduce. **Si no se indica, son `A,B`**, el estado del backend según el caso. Se combinan con comas, y `ninguno` da el comportamiento correcto.

| Valor | Qué hace mal | Origen |
|---|---|---|
| `A` | Rechaza 60 días exactos | Hallazgo A |
| `B` | Procesar dos veces corre las fechas dos veces | Hallazgo B |
| `PAGO_SIN_CLAVE` | Cada reintento usa una clave nueva y duplica la suspensión | Hipotético |
| `COBRO_PRIMER_DIA` | Cobra si la congelación empezó pero la Lambda no ha corrido | Hipotético |
| `CUPO_SIN_BLOQUEO` | No protege el cupo ante solicitudes simultáneas | Hipotético |

Están en `CongelacionesServicio`, junto a la regla que rompen. Se encuentran buscando `Defecto.`

### Por qué el hallazgo B falla siempre y no 1 de cada 20 veces

En el caso, la Lambda procesó dos veces la misma congelación en 1 de 20 ejecuciones. Son dos cosas distintas:

- **El doble proceso** es lo que ocurre a veces.
- **Correr las fechas dos veces** es lo que ocurre siempre que hay doble proceso, porque nada lo impide.

La prueba provoca el doble proceso a propósito, así que el error aparece en cada ejecución. Dejarlo al azar haría que la prueba pasara 19 de cada 20 veces con el error presente.

El emulador reproduce el efecto. La causa del doble proceso en el sistema real sigue por confirmar.

## Supuestos

- El caso no trae el contrato de la API: rutas, códigos y nombres de error son propuestos.
- La Lambda es quien avisa a Pagos, y Pagos acepta una clave de idempotencia. **Hay que confirmarlo con el proveedor:** si no la admite, un reintento podría duplicar la suspensión.
- El próximo cobro se corre los mismos días que el vencimiento.
- El primer y el último día de la congelación cuentan.

## Qué no simula

La terminación anticipada, el cierre de congelaciones y la reanudación de cobros, la aprobación médica, Salesforce (hallazgo D), la autenticación y la página web (hallazgo C). Tampoco demuestra cómo se comporta el proveedor real.

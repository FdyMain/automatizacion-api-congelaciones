# language: es
# Autor: Fredy Ardila
@caso2 @api @lambda @pagos @hallazgo_B @severity=critical
Característica: Caso 2. Fallos al avisar a Pagos
  Sin ambiente de Pagos, nadie ha visto cómo se comporta el sistema ante sus fallos.

  Esquema del escenario: Un fallo al avisar a Pagos se recupera sin duplicar efectos: <fallo>
    Dado un afiliado cuya membresía vence el 31/03/2026
    Y una congelación de 20 días que empieza el 10/03/2026
    Y que durante la activación ocurre este fallo: <fallo>
    Cuando la Lambda se ejecuta de nuevo el mismo día
    Entonces GET /congelaciones/{id} responde 200 con estado "ACTIVA"
    Y GET /membresias/{id} responde 200 con vencimiento 20/04/2026
    Y el simulador de Pagos registra una sola suspensión

    Ejemplos:
      | fallo                                               |
      | Pagos suspende el cobro, pero su respuesta no llega |
      | Pagos responde con error 500                        |
      | Pagos envía dos veces la misma confirmación         |
      | la Lambda se cae tras correr la fecha y sin avisar  |

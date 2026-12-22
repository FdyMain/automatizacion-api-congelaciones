# language: es
# Autor: Fredy Ardila
@caso1 @api @lambda @hallazgo_B @severity=blocker
Característica: Caso 1. Doble proceso de la Lambda
  Ya ocurrió: es el hallazgo B. Regala días y nadie lo nota en pantalla.

  Escenario: Procesar dos veces la misma congelación corre el vencimiento una sola vez
    Dado un afiliado cuya membresía vence el 31/03/2026
    Y una congelación de 20 días que empieza el 10/03/2026
    Cuando la Lambda procesa esa congelación dos veces el 10/03/2026
    Entonces GET /membresias/{id} responde 200 con vencimiento 20/04/2026
    Y el simulador de Pagos registra una sola suspensión

  # Variante: el doble proceso también puede venir de dos ejecuciones a la vez.
  @concurrencia
  Escenario: Procesar la misma congelación al mismo tiempo corre el vencimiento una sola vez
    Dado un afiliado cuya membresía vence el 31/03/2026
    Y una congelación de 20 días que empieza el 10/03/2026
    Cuando dos ejecuciones de la Lambda procesan esa congelación a la vez el 10/03/2026
    Entonces GET /membresias/{id} responde 200 con vencimiento 20/04/2026
    Y el simulador de Pagos registra una sola suspensión

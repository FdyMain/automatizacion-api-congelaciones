# language: es
# Autor: Fredy Ardila
@caso3 @api @lambda @pagos @severity=critical
Característica: Caso 3. Cobro del primer día
  Entre las 00:00 y la 01:00 la congelación ya empezó, pero aún no está activa.

  Escenario: No se cobra el primer día aunque la Lambda todavía no haya corrido
    Dado un afiliado con fecha de cobro el 10/03/2026
    Y una congelación de 20 días que empieza el 10/03/2026
    Cuando el proceso de cobros se ejecuta el 10/03/2026 a las 00:15
    Y la Lambda se ejecuta a la 01:00
    Entonces el simulador de Pagos no registra cobros el 10/03/2026
    Y GET /membresias/{id} responde 200 con próximo cobro 30/03/2026

  # Control: sin este escenario, el anterior pasaría aunque el proceso de cobros no hiciera nada.
  Escenario: Sin congelación, el proceso de cobros sí cobra ese día
    Dado un afiliado con fecha de cobro el 10/03/2026
    Cuando el proceso de cobros se ejecuta el 10/03/2026 a las 00:15
    Entonces el simulador de Pagos registra un cobro el 10/03/2026

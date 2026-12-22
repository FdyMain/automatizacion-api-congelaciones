# language: es
# Autor: Fredy Ardila
@caso6 @api @concurrencia @severity=critical
Característica: Caso 6. Cupo anual con solicitudes simultáneas
  Validar cada solicitud por separado no protege el máximo de 90 días.

  Escenario: Dos solicitudes simultáneas no superan el cupo anual
    Dado un afiliado que ya usó 50 días de congelación en 2026
    Cuando el 01/08/2026 envía al mismo tiempo dos POST /congelaciones:
      | inicio     | dias |
      | 02/08/2026 | 25   |
      | 31/08/2026 | 25   |
    Entonces una responde 201 y la otra 422 con CUPO_ANUAL_SUPERADO
    Y GET /congelaciones?afiliado={id} muestra solo una de las dos
    Y al afiliado le quedan 15 días de cupo en 2026

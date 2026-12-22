# language: es
# Autor: Fredy Ardila
@caso4 @api @hallazgo_A @severity=critical
Característica: Caso 4. Límites de duración
  Falla hoy con 60 días: es el hallazgo A. Puede haber otro límite mal puesto.

  # Las filas de la Web del caso original no se automatizan aquí.
  Esquema del escenario: La API respeta los límites de duración: <dias> días
    Dado un afiliado activo, sin pagos pendientes y sin congelaciones en el año
    Cuando solicita <dias> días por <canal>
    Entonces el resultado es <resultado>
    Y quedan <guardadas> congelaciones guardadas

    Ejemplos:
      | canal | dias | resultado                     | guardadas |
      | API   | 6    | código 422, DURACION_INVALIDA | 0         |
      | API   | 7    | código 201                    | 1         |
      | API   | 59   | código 201                    | 1         |
      | API   | 60   | código 201                    | 1         |
      | API   | 61   | código 422, DURACION_INVALIDA | 0         |

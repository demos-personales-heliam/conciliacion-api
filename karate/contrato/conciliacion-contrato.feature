Feature: conciliacion-api · prueba de contrato del consumer

  conciliacion-api corre con pagos-api.url apuntando al mock de Microcks de la versión fijada en contrato.json.
  Cada escenario usa una casuística del contrato (los ejemplos de cada respuesta) y valida cómo responde
  la app ante ella: éxito, error y lista vacía. No se repiten las pruebas del provider.

  Background:
    * url baseUrl

  Scenario: Concilia un pago aprobado (ejemplo pago_aprobado de obtenerPago 200)
    Given path 'conciliaciones', 'pag-001'
    When method get
    Then status 200
    And match response == { pagoId: 'pag-001', estadoPago: 'APROBADO', monto: 150000, moneda: 'CLP', conciliado: true }

  Scenario: Un pago que pagos-api no conoce (ejemplo pago_inexistente de obtenerPago 404)
    Given path 'conciliaciones', 'pag-999'
    When method get
    Then status 404
    And match response.codigo == 'PAGO_NO_ENCONTRADO'

  Scenario: Resume los pagos aprobados (ejemplo aprobados de listarPagos 200)
    Given path 'conciliaciones'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match response == { estado: 'APROBADO', cantidad: 1, totalPorMoneda: { CLP: 150000 } }

  Scenario: Resume un estado sin pagos (ejemplo sin_resultados de listarPagos: lista vacía)
    Given path 'conciliaciones'
    And param estado = 'RECHAZADO'
    When method get
    Then status 200
    And match response == { estado: 'RECHAZADO', cantidad: 0, totalPorMoneda: {} }

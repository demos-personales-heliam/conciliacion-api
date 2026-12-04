Feature: conciliacion-api · pruebas de componente (reglas de negocio)

  conciliacion-api levantada sola, con un doble propio de pagos-api (src/test/karate/dobles/doble-pagos.feature).
  Prueba las reglas de conciliación con datos elegidos para eso. Cómo trata cada respuesta del contrato (404,
  lista vacía, campos) lo prueba la prueba de contrato del consumer contra el mock de Microcks.

  Background:
    * url baseUrl

  Scenario: Un pago aprobado está conciliado
    Given path 'conciliaciones', 'pag-101'
    When method get
    Then status 200
    And match response == { pagoId: 'pag-101', estadoPago: 'APROBADO', monto: 150000, moneda: 'CLP', conciliado: true }

  Scenario: Un pago pendiente no está conciliado
    Given path 'conciliaciones', 'pag-105'
    When method get
    Then status 200
    And match response contains { pagoId: 'pag-105', estadoPago: 'PENDIENTE', conciliado: false }

  Scenario: El resumen cuenta los pagos y suma los montos por moneda, sin mezclar monedas
    Given path 'conciliaciones'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match response == { estado: 'APROBADO', cantidad: 4, totalPorMoneda: { CLP: 158900, USD: 125.5 } }

  Scenario: Un estado que no existe se rechaza sin llamar a pagos-api
    Given path 'conciliaciones'
    And param estado = 'ANULADO'
    When method get
    Then status 400
    And match response.codigo == 'ESTADO_INVALIDO'

  Scenario: Si pagos-api se cae, conciliacion-api responde 503 y no inventa un resultado
    Given path 'conciliaciones', 'pag-caido'
    When method get
    Then status 503
    And match response.codigo == 'PAGOS_NO_DISPONIBLE'

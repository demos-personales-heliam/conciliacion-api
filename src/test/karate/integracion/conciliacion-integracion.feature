Feature: conciliacion-api · prueba de integración con pagos-api real (ambiente QA)

  Ya no es contract testing: conciliacion-api habla con el pagos-api real que está en QA.
  Valida lo que un mock no puede: datos reales y secuencias con estado.

  Background:
    * url baseUrl

  Scenario: Concilia un pago aprobado con los datos reales
    Given path 'conciliaciones', 'pag-001'
    When method get
    Then status 200
    And match response contains { pagoId: 'pag-001', estadoPago: 'APROBADO', conciliado: true }

  Scenario: Un pago recién creado en pagos-api todavía no está conciliado
    Given url pagosUrl
    And path 'pagos'
    And request { monto: 75000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
    * def id = response.id
    Given url baseUrl
    And path 'conciliaciones', id
    When method get
    Then status 200
    And match response contains { pagoId: '#(id)', estadoPago: 'PENDIENTE', monto: 75000, conciliado: false }

  Scenario: El resumen de aprobados coincide con lo que informa pagos-api
    Given url pagosUrl
    And path 'pagos'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    * def esperados = response.length
    Given url baseUrl
    And path 'conciliaciones'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match response.cantidad == esperados

  Scenario: Un pago inexistente responde 404
    Given path 'conciliaciones', 'pag-999'
    When method get
    Then status 404
    And match response.codigo == 'PAGO_NO_ENCONTRADO'

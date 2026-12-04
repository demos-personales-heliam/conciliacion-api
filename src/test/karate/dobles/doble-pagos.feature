Feature: Doble de pagos-api para las pruebas de componente de conciliacion-api

  Un doble propio, con datos pensados para las reglas de negocio de conciliación (varias monedas, varios estados).
  No sale del contrato: para probar cada casuística del contrato está la prueba de contrato contra Microcks.
  Lo levanta el pipeline con: java -jar karate.jar -m src/test/karate/dobles/doble-pagos.feature -p 8090

  Background:
    * def pagos =
      """
      {
        'pag-101': { id: 'pag-101', monto: 150000, moneda: 'CLP', estado: 'APROBADO', creadoEn: '2026-10-01T12:30:00Z' },
        'pag-102': { id: 'pag-102', monto: 8900, moneda: 'CLP', estado: 'APROBADO', creadoEn: '2026-10-02T09:15:00Z' },
        'pag-103': { id: 'pag-103', monto: 25.5, moneda: 'USD', estado: 'APROBADO', creadoEn: '2026-10-03T17:45:00Z' },
        'pag-104': { id: 'pag-104', monto: 100, moneda: 'USD', estado: 'APROBADO', creadoEn: '2026-10-04T08:00:00Z' },
        'pag-105': { id: 'pag-105', monto: 4000, moneda: 'CLP', estado: 'PENDIENTE', creadoEn: '2026-10-05T10:00:00Z' }
      }
      """

  # Simula una caída de pagos-api: el contrato no la documenta, pero conciliacion-api tiene que manejarla
  Scenario: pathMatches('/pagos/pag-caido') && methodIs('get')
    * def responseStatus = 500
    * def response = { codigo: 'ERROR_INTERNO', mensaje: 'falla simulada' }

  Scenario: pathMatches('/pagos/{id}') && methodIs('get')
    * def pago = pagos[pathParams.id]
    * def responseStatus = pago ? 200 : 404
    * def response = pago ? pago : { codigo: 'PAGO_NO_ENCONTRADO', mensaje: 'No existe' }

  Scenario: pathMatches('/pagos') && methodIs('get')
    * def estado = paramValue('estado')
    * def response = karate.filter(karate.valuesOf(pagos), function(p){ return p.estado == estado })

  Scenario:
    * def responseStatus = 404
    * def response = { codigo: 'NO_EXISTE', mensaje: 'ruta no simulada' }

# conciliacion-api

Consumer backend de la demo de contract testing: servicio en Java con Quarkus que consume pagos-api.
Expone `GET /conciliaciones/{pagoId}` (¿el pago está conciliado?) y `GET /conciliaciones?estado=APROBADO`
(cuántos pagos hay y el total por moneda). La versión del contrato que usa y lo que usa están en `contrato.json`.

## Pipeline del consumer backend (`.github/workflows/pipeline.yml`)

| Cuándo | Job | Qué hace |
| --- | --- | --- |
| Pull request y main | 1. Prueba de contrato del consumer | Compila y corre las pruebas unitarias; revisa `contrato.json` contra el contrato; publica en Microcks el mock de esa versión; levanta el servicio apuntando al mock y corre Karate ante cada casuística; registra el resultado y qué usa |
| Solo main | 2. Despliegue en QA | can-i-deploy: el pagos-api que está en QA implementa una versión compatible |
| Solo main | 3. Prueba de integración | Levanta el pagos-api real que está en QA y corre `karate/integracion` (componentes reales) |
| Solo main | 4. Despliegue en Producción | Espera aprobación; can-i-deploy: mismo build que en QA, integración aprobada y pagos-api compatible en Producción |

## Pruebas (Karate)

| Carpeta | Contra qué | Qué valida |
| --- | --- | --- |
| `karate/contrato` | El servicio, con pagos-api simulado por el mock de Microcks | Cómo responde ante cada casuística del contrato: pago aprobado, pago inexistente, lista con pagos y lista vacía |
| `karate/integracion` | El servicio, con el pagos-api real | Datos reales y secuencias con estado (crear un pago y conciliarlo) |

`ci/integracion.sh` corre la prueba de integración. La usan este pipeline y el de pagos-api.

## Ramas para la demo

| Rama | Qué cambia | Resultado esperado |
| --- | --- | --- |
| `defecto/no-maneja-404` | Trata cualquier respuesta distinta de 200 como "no disponible" | Falla la prueba de contrato: ante el 404 del contrato responde 503. Corrige el consumer |

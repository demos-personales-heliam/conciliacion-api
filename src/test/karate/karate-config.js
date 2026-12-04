function fn() {
  var p = karate.properties;
  return {
    // conciliacion-api levantada por el pipeline
    baseUrl: p['baseUrl'] || 'http://localhost:8081',
    // Solo en la prueba de integración: el pagos-api real, para preparar datos con estado
    pagosUrl: p['pagosUrl'] || 'http://localhost:8080'
  };
}

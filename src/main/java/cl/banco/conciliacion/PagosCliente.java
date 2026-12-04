package cl.banco.conciliacion;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

// ================================================================================================================
// RAMA defecto/no-maneja-404 · DEFECTO INTRODUCIDO A PROPÓSITO PARA LA DEMO
//
// Qué pasó: un "refactor" simplificó obtenerPago() y borró el manejo del 404. Ahora, si pagos-api responde
// "ese pago no existe" (404), conciliacion-api lo trata como si pagos-api estuviera caído y responde 503.
//
// Quién lo detecta: la PRUEBA DE CONTRATO DEL CONSUMER (src/test/karate/contrato, escenario "Un pago que pagos-api
// no conoce"). El mock de Microcks responde el ejemplo 404 que documenta el contrato 2.0.0 (pago_inexistente, id
// pag-999); la prueba espera 404 PAGO_NO_ENCONTRADO y recibe 503 PAGOS_NO_DISPONIBLE.
//
// Quién NO lo ve: las unitarias (prueban Conciliador, no esta clase) y las de componente (su doble no tiene un
// pago inexistente: ese caso es del contrato, no una regla de negocio propia).
//
// De quién es la falla: del consumer. pagos-api cumple el contrato; este cliente dejó de manejar una respuesta
// que el contrato documenta. Busca "❌" para ver el error..
// ================================================================================================================

/** Cliente de pagos-api (operaciones obtenerPago y listarPagos del contrato). */
@ApplicationScoped
public class PagosCliente {

    @ConfigProperty(name = "pagos-api.url")
    String url;

    @Inject
    ObjectMapper json;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** obtenerPago. Refactor: toda respuesta distinta de 200 se trata como "pagos-api no disponible". */
    public Optional<PagoRemoto> obtenerPago(String id) {
        HttpResponse<String> r = get("/pagos/" + URLEncoder.encode(id, StandardCharsets.UTF_8));
        // ❌ ERROR (adrede): aquí se borró el manejo del 404. En main estas líneas existen:
        //
        //        if (r.statusCode() == 404) {
        //            return Optional.empty();     // "pagos-api dice que no existe" → conciliacion-api responde 404
        //        }
        //
        //    Sin ellas, un 404 de pagos-api llega directo a exigir200(), que lanza PagosNoDisponible, y
        //    ConciliacionResource lo convierte en 503 PAGOS_NO_DISPONIBLE: "pagos-api está caído".
        //    Para quien usa el servicio es la diferencia entre "revisa el id" y "hay una caída, llama a soporte".
        exigir200(r);
        return Optional.of(leer(r.body(), new TypeReference<PagoRemoto>() { }));
    }

    /** listarPagos: puede devolver una lista vacía. */
    public List<PagoRemoto> listarPagos(String estado) {
        HttpResponse<String> r = get("/pagos?estado=" + URLEncoder.encode(estado, StandardCharsets.UTF_8));
        exigir200(r);
        return leer(r.body(), new TypeReference<List<PagoRemoto>>() { });
    }

    private HttpResponse<String> get(String ruta) {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(url + ruta))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        try {
            return http.send(pedido, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new PagosNoDisponible("pagos-api no responde: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PagosNoDisponible("se interrumpió la llamada a pagos-api");
        }
    }

    // ℹ️ Esta función está bien: ante algo inesperado, avisa que pagos-api no está disponible.
    //    El problema es que, sin el if del 404 de arriba, ahora también recibe una respuesta que SÍ estaba esperada.
    private static void exigir200(HttpResponse<String> r) {
        if (r.statusCode() != 200) {
            throw new PagosNoDisponible("pagos-api respondió " + r.statusCode());
        }
    }

    private <T> T leer(String cuerpo, TypeReference<T> tipo) {
        try {
            return json.readValue(cuerpo, tipo);
        } catch (IOException e) {
            throw new PagosNoDisponible("respuesta de pagos-api que no cumple el contrato: " + e.getMessage());
        }
    }

    /** pagos-api no está disponible o respondió algo inesperado. */
    public static class PagosNoDisponible extends RuntimeException {
        public PagosNoDisponible(String mensaje) {
            super(mensaje);
        }
    }
}

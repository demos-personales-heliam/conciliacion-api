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

/** Cliente de pagos-api (operaciones obtenerPago y listarPagos del contrato). */
@ApplicationScoped
public class PagosCliente {

    @ConfigProperty(name = "pagos-api.url")
    String url;

    @Inject
    ObjectMapper json;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** obtenerPago: vacío si pagos-api responde 404. */
    public Optional<PagoRemoto> obtenerPago(String id) {
        HttpResponse<String> r = get("/pagos/" + URLEncoder.encode(id, StandardCharsets.UTF_8));
        if (r.statusCode() == 404) {
            return Optional.empty();
        }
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

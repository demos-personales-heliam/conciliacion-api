package cl.banco.conciliacion;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.Set;

/** API propia de conciliacion-api. Usa pagos-api para saber el estado de cada pago. */
@Path("/conciliaciones")
@Produces(MediaType.APPLICATION_JSON)
public class ConciliacionResource {

    private static final Set<String> ESTADOS = Set.of("PENDIENTE", "APROBADO", "RECHAZADO");

    @Inject
    PagosCliente pagos;

    @GET
    @Path("/{pagoId}")
    public Response conciliar(@PathParam("pagoId") String pagoId) {
        try {
            return pagos.obtenerPago(pagoId)
                    .map(p -> Response.ok(Conciliador.conciliar(p)).build())
                    .orElseGet(() -> error(404, "PAGO_NO_ENCONTRADO", "pagos-api no tiene el pago " + pagoId));
        } catch (PagosCliente.PagosNoDisponible e) {
            return error(503, "PAGOS_NO_DISPONIBLE", e.getMessage());
        }
    }

    @GET
    public Response resumen(@QueryParam("estado") String estado) {
        if (estado == null || !ESTADOS.contains(estado)) {
            return error(400, "ESTADO_INVALIDO", "El estado debe ser PENDIENTE, APROBADO o RECHAZADO");
        }
        try {
            return Response.ok(Conciliador.resumir(estado, pagos.listarPagos(estado))).build();
        } catch (PagosCliente.PagosNoDisponible e) {
            return error(503, "PAGOS_NO_DISPONIBLE", e.getMessage());
        }
    }

    private static Response error(int estado, String codigo, String mensaje) {
        return Response.status(estado).entity(Map.of("codigo", codigo, "mensaje", mensaje)).build();
    }
}

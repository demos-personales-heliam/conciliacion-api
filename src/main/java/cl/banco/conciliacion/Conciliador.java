package cl.banco.conciliacion;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Reglas de negocio de conciliación. No depende de pagos-api: se prueba con pruebas unitarias. */.
public final class Conciliador {

    private Conciliador() {
    }

    /** Un pago está conciliado cuando pagos-api lo informa APROBADO. */
    public static Conciliacion conciliar(PagoRemoto pago) {
        return new Conciliacion(pago.id(), pago.estado(), pago.monto(), pago.moneda(), "APROBADO".equals(pago.estado()));
    }

    /** Resumen de los pagos en un estado: cuántos son y el total por moneda. Lista vacía: cantidad 0. */
    public static Resumen resumir(String estado, List<PagoRemoto> pagos) {
        Map<String, BigDecimal> totales = new TreeMap<>();
        for (PagoRemoto p : pagos) {
            totales.merge(p.moneda(), p.monto(), BigDecimal::add);
        }
        return new Resumen(estado, pagos.size(), totales);
    }

    public record Conciliacion(String pagoId, String estadoPago, BigDecimal monto, String moneda, boolean conciliado) {
    }

    public record Resumen(String estado, int cantidad, Map<String, BigDecimal> totalPorMoneda) {
    }
}

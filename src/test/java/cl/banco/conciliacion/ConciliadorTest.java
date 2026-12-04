package cl.banco.conciliacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de las reglas de conciliación: la clase Conciliador sola, sin levantar Quarkus ni llamar a
 * pagos-api. Son las más rápidas y baratas: se corren en cada commit, en el gate "1 · pruebas unitarias".
 */
@DisplayName("Conciliador")
class ConciliadorTest {

    @Test
    @DisplayName("un pago aprobado queda conciliado")
    void unPagoAprobadoQuedaConciliado() {
        assertTrue(Conciliador.conciliar(new PagoRemoto("pag-001", new BigDecimal("150000"), "CLP", "APROBADO")).conciliado());
    }

    @Test
    @DisplayName("un pago pendiente no queda conciliado")
    void unPagoPendienteNoQuedaConciliado() {
        assertFalse(Conciliador.conciliar(new PagoRemoto("pag-002", new BigDecimal("10"), "USD", "PENDIENTE")).conciliado());
    }

    @Test
    @DisplayName("el resumen suma los montos por moneda")
    void sumaPorMoneda() {
        var resumen = Conciliador.resumir("APROBADO", List.of(
                new PagoRemoto("a", new BigDecimal("100"), "CLP", "APROBADO"),
                new PagoRemoto("b", new BigDecimal("50"), "CLP", "APROBADO"),
                new PagoRemoto("c", new BigDecimal("2.5"), "USD", "APROBADO")));
        assertEquals(3, resumen.cantidad());
        assertEquals(new BigDecimal("150"), resumen.totalPorMoneda().get("CLP"));
        assertEquals(new BigDecimal("2.5"), resumen.totalPorMoneda().get("USD"));
    }

    @Test
    @DisplayName("una lista vacía da cantidad cero y sin totales")
    void unaListaVaciaDaCantidadCero() {
        var resumen = Conciliador.resumir("RECHAZADO", List.of());
        assertEquals(0, resumen.cantidad());
        assertTrue(resumen.totalPorMoneda().isEmpty());
    }

    @Test
    @DisplayName("un pago rechazado no queda conciliado")
    void unPagoRechazadoNoQuedaConciliado() {
        assertFalse(Conciliador.conciliar(new PagoRemoto("pag-009", new BigDecimal("500"), "CLP", "RECHAZADO")).conciliado());
    }

    @Test
    @DisplayName("la conciliación conserva el id, el monto y la moneda del pago")
    void conservaLosDatosDelPago() {
        var c = Conciliador.conciliar(new PagoRemoto("pag-001", new BigDecimal("150000"), "CLP", "APROBADO"));
        assertEquals("pag-001", c.pagoId());
        assertEquals("APROBADO", c.estadoPago());
        assertEquals(new BigDecimal("150000"), c.monto());
        assertEquals("CLP", c.moneda());
    }

    @Test
    @DisplayName("el resumen no inventa monedas que no vinieron")
    void noInventaMonedas() {
        var resumen = Conciliador.resumir("APROBADO", List.of(new PagoRemoto("a", new BigDecimal("100"), "CLP", "APROBADO")));
        assertEquals(1, resumen.totalPorMoneda().size());
        assertNull(resumen.totalPorMoneda().get("USD"));
    }

    @Test
    @DisplayName("el resumen suma decimales sin perder precisión")
    void sumaDecimalesSinPerderPrecision() {
        var resumen = Conciliador.resumir("APROBADO", List.of(
                new PagoRemoto("a", new BigDecimal("0.10"), "USD", "APROBADO"),
                new PagoRemoto("b", new BigDecimal("0.20"), "USD", "APROBADO")));
        assertEquals(new BigDecimal("0.30"), resumen.totalPorMoneda().get("USD"));
    }

    @Test
    @DisplayName("el resumen informa el estado que se pidió")
    void informaElEstado() {
        assertEquals("PENDIENTE", Conciliador.resumir("PENDIENTE", List.of()).estado());
    }
}

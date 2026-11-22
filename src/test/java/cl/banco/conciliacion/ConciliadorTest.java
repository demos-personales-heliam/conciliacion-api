package cl.banco.conciliacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de las reglas de conciliación (sin pagos-api). */
class ConciliadorTest {

    @Test
    void unPagoAprobadoQuedaConciliado() {
        assertTrue(Conciliador.conciliar(new PagoRemoto("pag-001", new BigDecimal("150000"), "CLP", "APROBADO")).conciliado());
    }

    @Test
    void unPagoPendienteNoQuedaConciliado() {
        assertFalse(Conciliador.conciliar(new PagoRemoto("pag-002", new BigDecimal("10"), "USD", "PENDIENTE")).conciliado());
    }

    @Test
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
    void unaListaVaciaDaCantidadCero() {
        var resumen = Conciliador.resumir("RECHAZADO", List.of());
        assertEquals(0, resumen.cantidad());
        assertTrue(resumen.totalPorMoneda().isEmpty());
    }
}

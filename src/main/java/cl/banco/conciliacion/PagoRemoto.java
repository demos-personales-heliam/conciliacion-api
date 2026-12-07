package cl.banco.conciliacion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

/**
 * Lo que conciliacion-api lee de un Pago de pagos-api: solo los campos que declara en contrato.json.
 * Ignora el resto, así un campo nuevo y opcional (por ejemplo canal en 2.1.0) no la rompe..
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PagoRemoto(String id, BigDecimal monto, String moneda, String estado) {
}

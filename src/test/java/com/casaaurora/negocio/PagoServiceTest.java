package com.casaaurora.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.modelo.Pedido;
import com.casaaurora.negocio.PagoService.CuentaPedido;

/**
 * Pruebas de anticipos, pagos y saldos con los datos de ejemplo.
 * El primer pedido de ejemplo (María López, 6 botellas) ya está entregado y no tiene pagos.
 */
@SpringBootTest
@Transactional
class PagoServiceTest {

    @Autowired
    private PagoService servicio;

    @Autowired
    private PedidoRepository pedidos;

    private Pedido primerPedido() {
        return pedidos.findAllByOrderByIdAsc().get(0);
    }

    private BigDecimal totalDe(Pedido pedido) {
        return pedido.getPrecioUnitario().multiply(BigDecimal.valueOf(pedido.getCantidad()));
    }

    private NuevoPago pago(String monto) {
        return new NuevoPago(new BigDecimal(monto), "Efectivo", null);
    }

    @Test
    void unAnticipoDejaElSaldoPendiente() {
        Pedido pedido = primerPedido();

        CuentaPedido cuenta = servicio.registrar(pedido.getId(), pago("500"));

        assertEquals(0, new BigDecimal("500").compareTo(cuenta.pagado()));
        assertEquals(0, totalDe(pedido).subtract(new BigDecimal("500")).compareTo(cuenta.saldo()));
    }

    @Test
    void pagarElRestoDejaElPedidoPagadoCompleto() {
        Pedido pedido = primerPedido();
        servicio.registrar(pedido.getId(), pago("500"));
        String resto = totalDe(pedido).subtract(new BigDecimal("500")).toPlainString();

        CuentaPedido cuenta = servicio.registrar(pedido.getId(), pago(resto));

        assertEquals(0, BigDecimal.ZERO.compareTo(cuenta.saldo()));
    }

    @Test
    void noPermitePagarMasDeLoQueSeDebe() {
        Long id = primerPedido().getId();
        NuevoPago demasiado = pago("999999");

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(id, demasiado));

        assertTrue(error.getMessage().contains("supera el saldo pendiente"));
    }

    @Test
    void noPermitePagarUnPedidoQueYaEstaPagado() {
        Pedido pedido = primerPedido();
        servicio.registrar(pedido.getId(), pago(totalDe(pedido).toPlainString()));
        Long id = pedido.getId();
        NuevoPago otroPago = pago("1");

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(id, otroPago));

        assertTrue(error.getMessage().contains("ya está pagado completo"));
    }

    @Test
    void elTotalPorCobrarBajaConCadaPago() {
        BigDecimal antes = servicio.cobros().porCobrar();

        servicio.registrar(primerPedido().getId(), pago("300"));

        assertEquals(0, antes.subtract(new BigDecimal("300")).compareTo(servicio.cobros().porCobrar()));
    }

    @Test
    void avisaCuandoUnPedidoEntregadoTodaviaDebe() {
        Pedido pedido = primerPedido();
        assertTrue(pedido.isEntregado());

        boolean hayAlerta = servicio.cobros().alertas().stream()
                .anyMatch(a -> a.startsWith("Pedido #" + pedido.getId() + " ") && a.contains("entregado con saldo pendiente"));

        assertTrue(hayAlerta);
    }

    @Test
    void avisaCuandoElPedidoNoExiste() {
        NuevoPago unPago = pago("100");

        NoSuchElementException error = assertThrows(NoSuchElementException.class, () -> servicio.registrar(9999L, unPago));

        assertEquals("No existe el pedido #9999", error.getMessage());
    }
}
package com.casaaurora.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.modelo.Lote;
import com.casaaurora.modelo.Pedido;
import com.casaaurora.modelo.SolicitudPedido;
import com.casaaurora.negocio.Vistas.LoteVista;
import com.casaaurora.negocio.Vistas.PedidoVista;

/**
 * Pruebas para corregir errores: editar y cancelar pedidos, y borrar lotes registrados por error.
 * El primer pedido de ejemplo (María López) ya está entregado.
 */
@SpringBootTest
@Transactional
class CorreccionesTest {

    @Autowired private PedidoService pedidoService;
    @Autowired private LoteService loteService;
    @Autowired private PagoService pagoService;
    @Autowired private SolicitudService solicitudService;
    @Autowired private NegocioService negocio;
    @Autowired private PedidoRepository pedidos;
    @Autowired private LoteRepository lotes;
    @Autowired private SolicitudRepository solicitudes;

    private LocalDate enDias(int dias) {
        return negocio.hoy().plusDays(dias);
    }

    private PedidoVista nuevoPedido(int cantidad) {
        return pedidoService.crear(new NuevoPedido("Cliente de prueba", "9555-0001", "WhatsApp", cantidad, enDias(10)));
    }

    private Long pedidoEntregado() {
        Pedido pedido = pedidos.findAllByOrderByIdAsc().get(0);
        assertTrue(pedido.isEntregado());
        return pedido.getId();
    }

    @Test
    void editarDe6a7BotellasAplicaElPrecioDeMayoreo() {
        PedidoVista pedido = nuevoPedido(6);
        assertEquals(0, new BigDecimal("300").compareTo(pedido.precioUnitario()));

        PedidoVista editado = pedidoService.editar(pedido.id(), new EdicionPedido(7, enDias(12)));

        assertEquals(7, editado.cantidad());
        assertEquals(0, new BigDecimal("280").compareTo(editado.precioUnitario()));
        assertEquals(enDias(12), editado.fechaEntrega());
    }

    @Test
    void noPermiteBajarElTotalPorDebajoDeLoQueYaPago() {
        PedidoVista pedido = nuevoPedido(10);
        pagoService.registrar(pedido.id(), new NuevoPago(new BigDecimal("2800"), "Efectivo", null));
        EdicionPedido menos = new EdicionPedido(1, enDias(10));

        assertThrows(ReglaNegocioException.class, () -> pedidoService.editar(pedido.id(), menos));
    }

    @Test
    void noPermiteEditarNiCancelarUnPedidoEntregado() {
        Long id = pedidoEntregado();
        EdicionPedido edicion = new EdicionPedido(3, enDias(5));

        assertThrows(ReglaNegocioException.class, () -> pedidoService.editar(id, edicion));
        assertThrows(ReglaNegocioException.class, () -> pedidoService.cancelar(id));
    }

    @Test
    void cancelarUnPedidoSinPagosLoBorra() {
        PedidoVista pedido = nuevoPedido(4);

        pedidoService.cancelar(pedido.id());

        assertFalse(pedidos.existsById(pedido.id()));
    }

    @Test
    void noPermiteCancelarUnPedidoConPagos() {
        PedidoVista pedido = nuevoPedido(4);
        pagoService.registrar(pedido.id(), new NuevoPago(new BigDecimal("100"), "Efectivo", null));

        assertThrows(ReglaNegocioException.class, () -> pedidoService.cancelar(pedido.id()));
        assertTrue(pedidos.existsById(pedido.id()));
    }

    @Test
    void cancelarUnPedidoQueVinoDeLaPaginaDejaSuSolicitudRechazada() {
        solicitudService.enviar(new NuevaSolicitud("Cliente Web", "9444-0001", 2, enDias(5), null, null), "visitante-cancelar");
        var porConfirmar = solicitudService.porConfirmar();
        Long solicitudId = porConfirmar.get(porConfirmar.size() - 1).id();
        PedidoVista pedido = solicitudService.aceptar(solicitudId);

        pedidoService.cancelar(pedido.id());

        SolicitudPedido solicitud = solicitudes.findById(solicitudId).orElseThrow();
        assertEquals(SolicitudPedido.Estado.RECHAZADA, solicitud.getEstado());
        assertNull(solicitud.getPedido());
        assertFalse(pedidos.existsById(pedido.id()));
    }

    @Test
    void borraUnLoteRegistradoPorError() {
        LoteVista lote = loteService.crear(new NuevoLote(negocio.hoy(), new BigDecimal("19"), "Lote de prueba"));

        loteService.eliminar(lote.id());

        assertFalse(lotes.existsById(lote.id()));
    }

    @Test
    void noPermiteBorrarUnLoteEmbotellado() {
        Lote embotellado = lotes.findAll().stream()
                .filter(l -> l.getFechaEmbotellado() != null)
                .findFirst().orElseThrow();
        Long id = embotellado.getId();

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> loteService.eliminar(id));

        assertTrue(error.getMessage().contains("ya fue embotellado"));
        assertTrue(lotes.existsById(id));
    }

    @Test
    void avisaCuandoElPedidoOElLoteNoExisten() {
        assertThrows(NoSuchElementException.class, () -> pedidoService.cancelar(9999L));
        assertThrows(NoSuchElementException.class, () -> loteService.eliminar(9999L));
    }
}
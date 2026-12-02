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

import com.casaaurora.negocio.Vistas.EstadoPedido;
import com.casaaurora.negocio.Vistas.PedidoVista;

/**
 * Pruebas de las reglas para anotar y entregar pedidos, con los datos de ejemplo
 * (100 botellas libres en bodega). Cada prueba se deshace al terminar.
 */
@SpringBootTest
@Transactional
class PedidoServiceTest {

    @Autowired
    private PedidoService servicio;

    @Autowired
    private NegocioService negocio;

    @Autowired
    private ClienteRepository clientes;

    private PedidoVista anotar(String cliente, int cantidad) {
        return servicio.crear(new NuevoPedido(cliente, "9999-0000", "WhatsApp", cantidad, negocio.hoy().plusDays(3)));
    }

    @Test
    void menosDe7BotellasPagaPrecioNormal() {
        PedidoVista pedido = anotar("Cliente Nuevo", 3);

        assertEquals(0, new BigDecimal("300.00").compareTo(pedido.precioUnitario()));
        assertEquals(0, new BigDecimal("900.00").compareTo(pedido.total()));
    }

    @Test
    void desde7BotellasPagaPrecioDeMayoreo() {
        PedidoVista pedido = anotar("Cliente Mayorista", 7);

        assertEquals(0, new BigDecimal("280.00").compareTo(pedido.precioUnitario()));
        assertEquals(0, new BigDecimal("1960.00").compareTo(pedido.total()));
    }

    @Test
    void reconoceAlClienteExistenteSinDuplicarlo() {
        int antes = clientes.findAll().size();

        anotar("maría lópez", 2);

        assertEquals(antes, clientes.findAll().size());
    }

    @Test
    void entregaUnPedidoCubiertoConBotellasDeBodega() {
        PedidoVista pedido = anotar("Cliente Nuevo", 2);
        assertEquals(EstadoPedido.CUBIERTO, pedido.estado());

        PedidoVista entregado = servicio.entregar(pedido.id());

        assertEquals(EstadoPedido.ENTREGADO, entregado.estado());
    }

    @Test
    void noPermiteEntregarDosVecesElMismoPedido() {
        Long id = anotar("Cliente Nuevo", 2).id();
        servicio.entregar(id);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.entregar(id));

        assertTrue(error.getMessage().contains("ya fue entregado"));
    }

    @Test
    void noPermiteEntregarUnPedidoSinBotellasSuficientes() {
        PedidoVista pedido = anotar("Feria Grande", 500);
        assertEquals(EstadoPedido.SIN_PRODUCCION, pedido.estado());
        Long id = pedido.id();

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.entregar(id));

        assertTrue(error.getMessage().contains("todavía no tiene todas sus botellas en bodega"));
    }

    @Test
    void avisaCuandoElPedidoNoExiste() {
        NoSuchElementException error = assertThrows(NoSuchElementException.class, () -> servicio.entregar(9999L));

        assertEquals("No existe el pedido #9999", error.getMessage());
    }
}
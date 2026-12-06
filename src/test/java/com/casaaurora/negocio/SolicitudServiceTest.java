package com.casaaurora.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.negocio.SolicitudService.Recibo;
import com.casaaurora.negocio.Vistas.PedidoVista;

/**
 * Pruebas de los pedidos que los clientes envían desde la página pública.
 * Cada prueba usa su propio "visitante" para que el límite por hora no se mezcle entre pruebas.
 */
@SpringBootTest
@Transactional
class SolicitudServiceTest {

    @Autowired
    private SolicitudService servicio;

    @Autowired
    private NegocioService negocio;

    @Autowired
    private PedidoRepository pedidos;

    private NuevaSolicitud solicitud(String telefono, int cantidad, LocalDate entrega, String trampa) {
        return new NuevaSolicitud("Cliente Web", telefono, cantidad, entrega, "Para un regalo", trampa);
    }

    private NuevaSolicitud solicitud(String telefono) {
        return solicitud(telefono, 4, negocio.hoy().plusDays(5), null);
    }

    @Test
    void guardaLaSolicitudComoPorConfirmarYRespondeElTotal() {
        int antes = servicio.porConfirmar().size();

        Recibo recibo = servicio.enviar(solicitud("9111-0001"), "visitante-guardar");

        assertEquals(antes + 1, servicio.porConfirmar().size());
        assertEquals(0, new BigDecimal("1200.00").compareTo(recibo.total()));
        assertTrue(recibo.mensaje().contains("Casa Aurora te va a confirmar por WhatsApp"));
    }

    @Test
    void siUnRobotLlenaElCampoTrampaNoSeGuardaNada() {
        int antes = servicio.porConfirmar().size();

        Recibo recibo = servicio.enviar(solicitud("9111-0002", 4, negocio.hoy().plusDays(5), "http://spam.com"), "visitante-robot");

        assertEquals(antes, servicio.porConfirmar().size());
        assertTrue(recibo.mensaje().startsWith("¡Gracias"));
    }

    @Test
    void frenaAlVisitanteQueEnviaMasDe5SolicitudesEnUnaHora() {
        for (int i = 1; i <= 5; i++) {
            servicio.enviar(solicitud("9222-000" + i), "visitante-insistente");
        }
        NuevaSolicitud sexta = solicitud("9222-0006");

        assertThrows(DemasiadasSolicitudesException.class, () -> servicio.enviar(sexta, "visitante-insistente"));
    }

    @Test
    void unMismoTelefonoNoPuedeTenerMasDe3SolicitudesPendientes() {
        servicio.enviar(solicitud("9333-0001"), "visitante-telefono-1");
        servicio.enviar(solicitud("9333-0001"), "visitante-telefono-2");
        servicio.enviar(solicitud("9333-0001"), "visitante-telefono-3");
        NuevaSolicitud cuarta = solicitud("9333-0001");

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicio.enviar(cuarta, "visitante-telefono-4"));

        assertTrue(error.getMessage().contains("pedidos por confirmar"));
    }

    @Test
    void noAceptaFechasDeEntregaDeMasDe90Dias() {
        NuevaSolicitud lejana = solicitud("9444-0001", 4, negocio.hoy().plusDays(91), null);

        assertThrows(ReglaNegocioException.class, () -> servicio.enviar(lejana, "visitante-fecha"));
    }

    @Test
    void aceptarCreaElPedidoConCanalPaginaWeb() {
        servicio.enviar(solicitud("9555-0001"), "visitante-aceptar");
        Long id = servicio.porConfirmar().get(servicio.porConfirmar().size() - 1).id();

        PedidoVista pedido = servicio.aceptar(id);

        assertEquals("Página web", pedido.canal());
        assertEquals("Cliente Web", pedido.cliente());
        assertTrue(servicio.porConfirmar().stream().noneMatch(s -> s.id().equals(id)));
    }

    @Test
    void noPermiteAceptarDosVecesLaMismaSolicitud() {
        servicio.enviar(solicitud("9666-0001"), "visitante-doble");
        Long id = servicio.porConfirmar().get(servicio.porConfirmar().size() - 1).id();
        servicio.aceptar(id);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.aceptar(id));

        assertTrue(error.getMessage().contains("ya fue aceptada"));
    }

    @Test
    void rechazarNoCreaNingunPedido() {
        servicio.enviar(solicitud("9777-0001"), "visitante-rechazar");
        Long id = servicio.porConfirmar().get(servicio.porConfirmar().size() - 1).id();
        long pedidosAntes = pedidos.count();

        servicio.rechazar(id);

        assertEquals(pedidosAntes, pedidos.count());
        assertTrue(servicio.porConfirmar().stream().noneMatch(s -> s.id().equals(id)));
    }
}
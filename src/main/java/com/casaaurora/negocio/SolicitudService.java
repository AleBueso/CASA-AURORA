package com.casaaurora.negocio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.modelo.Pedido;
import com.casaaurora.modelo.SolicitudPedido;
import com.casaaurora.modelo.SolicitudPedido.Estado;
import com.casaaurora.negocio.Vistas.PedidoVista;

/**
 * Pedidos que los clientes envían desde la página pública.
 * Nunca entran directo a la fila: Ruth los acepta (se crea el Pedido) o los rechaza.
 * Cada solicitud nueva se le avisa a Ruth (hoy por Telegram).
 */
@Service
@Transactional
public class SolicitudService {

    static final String CANAL_WEB = "Página web";
    static final int DIAS_MAXIMOS_DE_ANTICIPACION = 90;
    static final int MAXIMO_PENDIENTES_POR_TELEFONO = 3;

    private static final ZoneId HONDURAS = ZoneId.of("America/Tegucigalpa");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Lo que ve el cliente después de enviar su pedido. */
    public record Recibo(String mensaje, BigDecimal precioUnitario, BigDecimal total) {
    }

    /** Solicitud como la ve Ruth en el panel. */
    public record SolicitudVista(Long id, String nombre, String telefono, int cantidad, BigDecimal precioUnitario,
                                 BigDecimal total, LocalDate fechaEntrega, String comentario,
                                 LocalDateTime recibidaEn, Estado estado) {
    }

    private final SolicitudRepository solicitudes;
    private final PedidoRepository pedidosRepo;
    private final PedidoService pedidos;
    private final NegocioService negocio;
    private final LimitadorSolicitudes limitador;
    private final AvisoNuevasSolicitudes aviso;

    public SolicitudService(SolicitudRepository solicitudes, PedidoRepository pedidosRepo, PedidoService pedidos,
                            NegocioService negocio, LimitadorSolicitudes limitador, AvisoNuevasSolicitudes aviso) {
        this.solicitudes = solicitudes;
        this.pedidosRepo = pedidosRepo;
        this.pedidos = pedidos;
        this.negocio = negocio;
        this.limitador = limitador;
        this.aviso = aviso;
    }

    /** El cliente envía su pedido desde la página pública. */
    public Recibo enviar(NuevaSolicitud datos, String visitante) {
        Recibo recibo = reciboPara(datos);
        if (datos.sitioWeb() != null && !datos.sitioWeb().isBlank()) {
            return recibo; // campo trampa lleno: es un robot. Se le responde igual, pero no se guarda nada.
        }
        if (!limitador.permitir(visitante)) {
            throw new DemasiadasSolicitudesException(
                    "Recibimos varias solicitudes desde tu conexión. Esperá un rato o escribinos por WhatsApp.");
        }
        if (datos.fechaEntrega().isAfter(negocio.hoy().plusDays(DIAS_MAXIMOS_DE_ANTICIPACION))) {
            throw new ReglaNegocioException("Podés pedir con hasta " + DIAS_MAXIMOS_DE_ANTICIPACION + " días de anticipación");
        }
        String telefono = datos.telefono().trim();
        if (solicitudes.countByTelefonoAndEstado(telefono, Estado.POR_CONFIRMAR) >= MAXIMO_PENDIENTES_POR_TELEFONO) {
            throw new ReglaNegocioException("Ya tenés pedidos por confirmar. Casa Aurora te va a escribir pronto por WhatsApp.");
        }
        String comentario = datos.comentario() == null || datos.comentario().isBlank() ? null : datos.comentario().trim();
        SolicitudPedido guardada = solicitudes.save(new SolicitudPedido(datos.nombre().trim(), telefono, datos.cantidad(),
                datos.fechaEntrega(), comentario, LocalDateTime.now(HONDURAS)));
        aviso.avisar(vista(guardada));
        return recibo;
    }

    /** Solicitudes que Ruth todavía no revisó, por orden de llegada. */
    @Transactional(readOnly = true)
    public List<SolicitudVista> porConfirmar() {
        return solicitudes.findAllByEstadoOrderByIdAsc(Estado.POR_CONFIRMAR).stream().map(SolicitudService::vista).toList();
    }

    /** Ruth acepta la solicitud: se crea el pedido y entra a la fila por orden de llegada. */
    public PedidoVista aceptar(Long id) {
        SolicitudPedido solicitud = porConfirmar(id);
        PedidoVista pedido = pedidos.crear(new NuevoPedido(solicitud.getNombre(), solicitud.getTelefono(), CANAL_WEB,
                solicitud.getCantidad(), solicitud.getFechaEntrega()));
        solicitud.aceptar(pedidosRepo.getReferenceById(pedido.id()));
        return pedido;
    }

    /** Ruth rechaza la solicitud: no afecta la fila de pedidos. */
    public void rechazar(Long id) {
        porConfirmar(id).rechazar();
    }

    private SolicitudPedido porConfirmar(Long id) {
        SolicitudPedido solicitud = solicitudes.findById(id)
                .orElseThrow(() -> new NoSuchElementException("No existe la solicitud #" + id));
        if (solicitud.getEstado() != Estado.POR_CONFIRMAR) {
            throw new ReglaNegocioException("La solicitud #" + id + " ya fue " + solicitud.getEstado().name().toLowerCase());
        }
        return solicitud;
    }

    private static Recibo reciboPara(NuevaSolicitud datos) {
        BigDecimal precio = Pedido.precioPara(datos.cantidad());
        BigDecimal total = precio.multiply(BigDecimal.valueOf(datos.cantidad()));
        String mensaje = "¡Gracias, " + datos.nombre().trim() + "! Recibimos tu pedido de " + datos.cantidad()
                + (datos.cantidad() == 1 ? " botella" : " botellas") + " para el " + datos.fechaEntrega().format(FECHA)
                + ". Casa Aurora te va a confirmar por WhatsApp.";
        return new Recibo(mensaje, precio, total);
    }

    private static SolicitudVista vista(SolicitudPedido s) {
        BigDecimal precio = Pedido.precioPara(s.getCantidad());
        return new SolicitudVista(s.getId(), s.getNombre(), s.getTelefono(), s.getCantidad(), precio,
                precio.multiply(BigDecimal.valueOf(s.getCantidad())), s.getFechaEntrega(), s.getComentario(),
                s.getRecibidaEn(), s.getEstado());
    }
}
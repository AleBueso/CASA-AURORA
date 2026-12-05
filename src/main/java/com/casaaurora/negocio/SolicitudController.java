package com.casaaurora.negocio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casaaurora.negocio.SolicitudService.Recibo;
import com.casaaurora.negocio.SolicitudService.SolicitudVista;
import com.casaaurora.negocio.Vistas.PedidoVista;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Pedidos de clientes desde la página pública.
 * - POST /api/publico/solicitudes es público (sin login), con token CSRF, validaciones y límite por visitante.
 * - Ver, aceptar y rechazar solicitudes requiere sesión de administradora (ver SecurityConfig).
 */
@RestController
public class SolicitudController {

    private final SolicitudService servicio;

    public SolicitudController(SolicitudService servicio) {
        this.servicio = servicio;
    }

    /** El cliente envía su pedido. La IP identifica al visitante para el límite de 5 por hora. */
    @PostMapping("/api/publico/solicitudes")
    @ResponseStatus(HttpStatus.CREATED)
    public Recibo enviar(@Valid @RequestBody NuevaSolicitud datos, HttpServletRequest request) {
        return servicio.enviar(datos, request.getRemoteAddr());
    }

    /** Solicitudes por confirmar, por orden de llegada. */
    @GetMapping("/api/solicitudes")
    public List<SolicitudVista> porConfirmar() {
        return servicio.porConfirmar();
    }

    /** Ruth acepta: se crea el pedido y entra a la fila. */
    @PutMapping("/api/solicitudes/{id}/aceptar")
    public PedidoVista aceptar(@PathVariable Long id) {
        return servicio.aceptar(id);
    }

    /** Ruth rechaza: no afecta la fila de pedidos. */
    @PutMapping("/api/solicitudes/{id}/rechazar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable Long id) {
        servicio.rechazar(id);
    }
}
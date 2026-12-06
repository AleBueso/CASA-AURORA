package com.casaaurora.negocio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casaaurora.negocio.PagoService.Cobros;
import com.casaaurora.negocio.PagoService.CuentaPedido;
import com.casaaurora.negocio.PagoService.PagoVista;

import jakarta.validation.Valid;

/** Anticipos, pagos y saldos. Requiere sesión de administradora y token CSRF (ver SecurityConfig). */
@RestController
public class PagoController {

    private final PagoService servicio;

    public PagoController(PagoService servicio) {
        this.servicio = servicio;
    }

    /** Registra un anticipo o pago de un pedido. Responde 201 con la cuenta actualizada. */
    @PostMapping("/api/pedidos/{id}/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    public CuentaPedido registrar(@PathVariable Long id, @Valid @RequestBody NuevoPago datos) {
        return servicio.registrar(id, datos);
    }

    /** Pagos de un pedido. */
    @GetMapping("/api/pedidos/{id}/pagos")
    public List<PagoVista> pagos(@PathVariable Long id) {
        return servicio.pagosDe(id);
    }

    /** Total por cobrar, cuenta de cada pedido y alertas de saldos pendientes. */
    @GetMapping("/api/cobros")
    public Cobros cobros() {
        return servicio.cobros();
    }
}
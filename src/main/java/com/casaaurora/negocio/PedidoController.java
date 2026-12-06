package com.casaaurora.negocio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casaaurora.negocio.Vistas.PedidoVista;

import jakarta.validation.Valid;

/**
 * Acciones del panel sobre pedidos y clientes. Requiere sesión con rol ADMIN
 * y el token CSRF (ver SecurityConfig); los errores los responde ManejadorErrores.
 */
@RestController
@RequestMapping("/api")
public class PedidoController {

    /** Datos del cliente que el panel usa para sugerir nombres y escribir por WhatsApp. */
    public record ClienteVista(String nombre, String telefono, String canal) {
    }

    private final PedidoService servicio;
    private final ClienteRepository clientes;

    public PedidoController(PedidoService servicio, ClienteRepository clientes) {
        this.servicio = servicio;
        this.clientes = clientes;
    }

    /** Anota un pedido nuevo. Responde 201 con el pedido y su estado. */
    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoVista crear(@Valid @RequestBody NuevoPedido datos) {
        return servicio.crear(datos);
    }

    /** Marca como entregado un pedido que ya tiene sus botellas en bodega. */
    @PutMapping("/pedidos/{id}/entregar")
    public PedidoVista entregar(@PathVariable Long id) {
        return servicio.entregar(id);
    }

    /** Cambia botellas y fecha de entrega de un pedido no entregado. */
    @PutMapping("/pedidos/{id}")
    public PedidoVista editar(@PathVariable Long id, @Valid @RequestBody EdicionPedido datos) {
        return servicio.editar(id, datos);
    }

    /** Cancela un pedido no entregado y sin pagos. Responde 204. */
    @DeleteMapping("/pedidos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Long id) {
        servicio.cancelar(id);
    }

    /** Clientes en orden alfabético. */
    @GetMapping("/clientes")
    public List<ClienteVista> clientes() {
        return clientes.findAllByOrderByNombreAsc().stream()
                .map(c -> new ClienteVista(c.getNombre(), c.getTelefono(), c.getCanalPreferido()))
                .toList();
    }
}
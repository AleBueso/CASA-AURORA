package com.casaaurora.negocio;

import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.modelo.Cliente;
import com.casaaurora.modelo.Pedido;
import com.casaaurora.negocio.Vistas.EstadoPedido;
import com.casaaurora.negocio.Vistas.PedidoVista;

/**
 * Acciones de Ruth sobre los pedidos: anotar un pedido o reserva y marcarlo como entregado.
 * El precio lo calcula Pedido (L.300, o L.280 desde 7 botellas) y el orden de llegada lo da el id.
 */
@Service
@Transactional
public class PedidoService {

    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final NegocioService negocio;

    public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, NegocioService negocio) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.negocio = negocio;
    }

    /** Anota un pedido nuevo; si el cliente no existe, lo registra. */
    public PedidoVista crear(NuevoPedido datos) {
        Cliente cliente = buscarOCrearCliente(datos);
        Pedido pedido = pedidos.save(new Pedido(cliente, datos.cantidad(), datos.canal(),
                negocio.hoy(), datos.fechaEntrega()));
        return vistaDe(pedido.getId());
    }

    /** Marca un pedido como entregado; solo si todas sus botellas ya están en bodega. */
    public PedidoVista entregar(Long id) {
        Pedido pedido = pedidos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("No existe el pedido #" + id));
        if (pedido.isEntregado()) {
            throw new ReglaNegocioException("El pedido #" + id + " ya fue entregado");
        }
        PedidoVista vista = vistaDe(id);
        if (vista.estado() != EstadoPedido.CUBIERTO) {
            throw new ReglaNegocioException("El pedido #" + id
                    + " todavía no tiene todas sus botellas en bodega: " + vista.detalle());
        }
        pedido.marcarEntregado();
        pedidos.save(pedido);
        return vistaDe(id);
    }

    private Cliente buscarOCrearCliente(NuevoPedido datos) {
        String nombre = datos.cliente().trim();
        String telefono = datos.telefono() == null || datos.telefono().isBlank() ? null : datos.telefono().trim();
        return clientes.findFirstByNombreIgnoreCase(nombre)
                .orElseGet(() -> clientes.save(new Cliente(nombre, telefono, datos.canal())));
    }

    /** Vista del pedido con su estado (cubierto, reservado, sin producción) según la asignación por orden de llegada. */
    private PedidoVista vistaDe(Long id) {
        return negocio.pedidos().stream()
                .filter(v -> v.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("No existe el pedido #" + id));
    }
}
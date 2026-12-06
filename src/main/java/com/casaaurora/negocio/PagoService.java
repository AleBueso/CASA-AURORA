package com.casaaurora.negocio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.modelo.Pago;
import com.casaaurora.modelo.Pedido;

/**
 * Anticipos, pagos y saldos de los pedidos.
 * Vive aparte de la lógica de pedidos y botellas: agrega los cobros sin modificar lo que ya funcionaba.
 */
@Service
@Transactional
public class PagoService {

    /** Un pago registrado. */
    public record PagoVista(Long id, Long pedidoId, BigDecimal monto, LocalDate fecha, String forma) {
    }

    /** Cuánto vale un pedido, cuánto se ha pagado y cuánto falta. */
    public record CuentaPedido(Long pedidoId, BigDecimal total, BigDecimal pagado, BigDecimal saldo) {
    }

    /** Resumen de cobros del negocio: lo que falta cobrar en total, la cuenta de cada pedido y alertas. */
    public record Cobros(BigDecimal porCobrar, List<CuentaPedido> cuentas, List<String> alertas) {
    }

    private final PagoRepository pagos;
    private final PedidoRepository pedidos;
    private final NegocioService negocio;

    public PagoService(PagoRepository pagos, PedidoRepository pedidos, NegocioService negocio) {
        this.pagos = pagos;
        this.pedidos = pedidos;
        this.negocio = negocio;
    }

    /** Registra un anticipo o pago; no permite cobrar más de lo que falta. */
    public CuentaPedido registrar(Long pedidoId, NuevoPago datos) {
        Pedido pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new NoSuchElementException("No existe el pedido #" + pedidoId));
        CuentaPedido cuenta = cuentaDe(pedido, pagadoDe(pedidoId));
        if (cuenta.saldo().signum() == 0) {
            throw new ReglaNegocioException("El pedido #" + pedidoId + " ya está pagado completo");
        }
        if (datos.monto().compareTo(cuenta.saldo()) > 0) {
            throw new ReglaNegocioException("El pago de " + lempiras(datos.monto())
                    + " supera el saldo pendiente de " + lempiras(cuenta.saldo()));
        }
        LocalDate fecha = datos.fecha() == null ? negocio.hoy() : datos.fecha();
        if (fecha.isBefore(pedido.getFechaPedido())) {
            throw new ReglaNegocioException("La fecha del pago no puede ser anterior a la del pedido");
        }
        pagos.save(new Pago(pedido, datos.monto(), fecha, datos.forma()));
        return cuentaDe(pedido, pagadoDe(pedidoId));
    }

    /** Pagos de un pedido, del más antiguo al más reciente. */
    @Transactional(readOnly = true)
    public List<PagoVista> pagosDe(Long pedidoId) {
        return pagos.findAllByPedidoIdOrderByFechaAscIdAsc(pedidoId).stream()
                .map(p -> new PagoVista(p.getId(), pedidoId, p.getMonto(), p.getFecha(), p.getForma()))
                .toList();
    }

    /** Cuenta de cada pedido, total por cobrar y alertas de pedidos entregados que todavía deben. */
    @Transactional(readOnly = true)
    public Cobros cobros() {
        Map<Long, BigDecimal> pagadoPorPedido = pagos.findAll().stream()
                .collect(Collectors.groupingBy(p -> p.getPedido().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Pago::getMonto, BigDecimal::add)));

        List<Pedido> todos = new ArrayList<>(pedidos.findAll());
        todos.sort(Comparator.comparing(Pedido::getId));

        List<CuentaPedido> cuentas = new ArrayList<>();
        List<String> alertas = new ArrayList<>();
        BigDecimal porCobrar = BigDecimal.ZERO;
        for (Pedido pedido : todos) {
            CuentaPedido cuenta = cuentaDe(pedido, pagadoPorPedido.getOrDefault(pedido.getId(), BigDecimal.ZERO));
            cuentas.add(cuenta);
            porCobrar = porCobrar.add(cuenta.saldo());
            if (pedido.isEntregado() && cuenta.saldo().signum() > 0) {
                alertas.add("Pedido #" + pedido.getId() + " de " + pedido.getCliente().getNombre()
                        + ": entregado con saldo pendiente de " + lempiras(cuenta.saldo()) + ".");
            }
        }
        return new Cobros(porCobrar, cuentas, alertas);
    }

    private BigDecimal pagadoDe(Long pedidoId) {
        return pagos.findAllByPedidoIdOrderByFechaAscIdAsc(pedidoId).stream()
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static CuentaPedido cuentaDe(Pedido pedido, BigDecimal pagado) {
        BigDecimal total = pedido.getPrecioUnitario().multiply(BigDecimal.valueOf(pedido.getCantidad()));
        return new CuentaPedido(pedido.getId(), total, pagado, total.subtract(pagado).max(BigDecimal.ZERO));
    }

    static String lempiras(BigDecimal monto) {
        return String.format(Locale.US, "L.%,.2f", monto);
    }
}
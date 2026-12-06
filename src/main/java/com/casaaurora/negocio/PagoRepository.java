package com.casaaurora.negocio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casaaurora.modelo.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Pagos de un pedido, del más antiguo al más reciente. */
    List<Pago> findAllByPedidoIdOrderByFechaAscIdAsc(Long pedidoId);

    /** ¿El pedido tiene pagos registrados? */
    boolean existsByPedidoId(Long pedidoId);
}
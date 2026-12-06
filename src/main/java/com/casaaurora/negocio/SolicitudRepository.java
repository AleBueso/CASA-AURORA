package com.casaaurora.negocio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casaaurora.modelo.SolicitudPedido;
import com.casaaurora.modelo.SolicitudPedido.Estado;

public interface SolicitudRepository extends JpaRepository<SolicitudPedido, Long> {

    /** Solicitudes en un estado, por orden de llegada (las por confirmar, para el panel). */
    List<SolicitudPedido> findAllByEstadoOrderByIdAsc(Estado estado);

    /** Cuántas hay en un estado (para la alerta del resumen). */
    long countByEstado(Estado estado);

    /** Cuántas tiene pendientes un mismo teléfono (para frenar envíos repetidos). */
    long countByTelefonoAndEstado(String telefono, Estado estado);

    /** Solicitud web que dio origen a un pedido (si la hay). */
    Optional<SolicitudPedido> findByPedidoId(Long pedidoId);
}
package com.casaaurora.negocio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.casaaurora.modelo.Lote;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    List<Lote> findAllByOrderByFechaInicioDescIdDesc();

    /** Borra los ingredientes (receta) registrados para un lote, antes de borrar el lote. */
    @Modifying
    @Query("delete from LoteInsumo li where li.lote.id = :loteId")
    void borrarInsumosDelLote(@Param("loteId") Long loteId);
}
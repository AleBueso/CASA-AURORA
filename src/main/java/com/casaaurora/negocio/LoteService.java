package com.casaaurora.negocio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.lotes.EstadoLote;
import com.casaaurora.modelo.Lote;
import com.casaaurora.negocio.Vistas.LoteVista;

/**
 * Acciones de Ruth sobre los lotes: registrar uno nuevo, alargar su fermentación
 * y embotellarlo. Cada acción valida las reglas del negocio antes de guardar.
 */
@Service
@Transactional
public class LoteService {

    /** Receta de Casa Aurora: 8 días de fermentación y 3 de reposo. */
    static final int DIAS_FERMENTACION = 8;
    static final int DIAS_REPOSO = 3;

    /** Un micro lote de 19 litros (5 galones) rinde 24 botellas. */
    private static final BigDecimal LITROS_POR_MICRO_LOTE = BigDecimal.valueOf(19);
    private static final BigDecimal BOTELLAS_POR_MICRO_LOTE = BigDecimal.valueOf(24);

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LoteRepository lotes;
    private final NegocioService negocio;

    public LoteService(LoteRepository lotes, NegocioService negocio) {
        this.lotes = lotes;
        this.negocio = negocio;
    }

    /** Registra un lote nuevo con la receta estándar y sus botellas estimadas. */
    public LoteVista crear(NuevoLote datos) {
        String observaciones = datos.observaciones() == null || datos.observaciones().isBlank()
                ? null : datos.observaciones().trim();
        Lote lote = new Lote(datos.fechaInicio(), datos.litros(), DIAS_FERMENTACION, DIAS_REPOSO,
                botellasEstimadas(datos.litros()), observaciones);
        return NegocioService.vista(lotes.save(lote), negocio.hoy());
    }

    /** Agrega días de fermentación; no se permite si el lote ya está embotellado. */
    public LoteVista alargarFermentacion(Long id, AlargarFermentacion datos) {
        Lote lote = buscar(id);
        LocalDate hoy = negocio.hoy();
        if (NegocioService.estadoDe(lote, hoy) == EstadoLote.EMBOTELLADO) {
            throw new ReglaNegocioException("El lote #" + id + " ya está embotellado: no se puede alargar su fermentación");
        }
        lote.alargarFermentacion(datos.dias());
        return NegocioService.vista(lotes.save(lote), hoy);
    }

    /** Registra las botellas obtenidas; solo se puede embotellar un lote que está LISTO. */
    public LoteVista embotellar(Long id, Embotellado datos) {
        Lote lote = buscar(id);
        LocalDate hoy = negocio.hoy();
        EstadoLote estado = NegocioService.estadoDe(lote, hoy);
        if (estado == EstadoLote.EMBOTELLADO) {
            throw new ReglaNegocioException("El lote #" + id + " ya fue embotellado");
        }
        if (estado != EstadoLote.LISTO) {
            throw new ReglaNegocioException("El lote #" + id + " todavía está " + estado.name().toLowerCase()
                    + ": estará listo el " + lote.fechaListaEstimada().format(FECHA));
        }
        LocalDate fecha = datos.fecha() == null ? hoy : datos.fecha();
        if (fecha.isBefore(lote.getFechaInicio())) {
            throw new ReglaNegocioException("La fecha de embotellado no puede ser anterior al inicio del lote");
        }
        lote.embotellar(fecha, datos.botellas());
        return NegocioService.vista(lotes.save(lote), hoy);
    }
    /** Borra un lote registrado por error; no se permite si ya fue embotellado. */
    public void eliminar(Long id) {
        Lote lote = buscar(id);
        if (lote.getFechaEmbotellado() != null) {
            throw new ReglaNegocioException("El lote #" + id
                    + " ya fue embotellado: sus botellas están en bodega o vendidas, no se puede borrar");
        }
        lotes.borrarInsumosDelLote(id);
        lotes.delete(lote);
    }
    /** Botellas estimadas según la receta: litros × 24 / 19, redondeado hacia abajo. */
    static int botellasEstimadas(BigDecimal litros) {
        return litros.multiply(BOTELLAS_POR_MICRO_LOTE)
                .divide(LITROS_POR_MICRO_LOTE, 0, RoundingMode.FLOOR)
                .intValue();
    }

    private Lote buscar(Long id) {
        return lotes.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el lote #" + id));
    }
}
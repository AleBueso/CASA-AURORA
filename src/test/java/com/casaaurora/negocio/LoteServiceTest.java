package com.casaaurora.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.casaaurora.lotes.EstadoLote;
import com.casaaurora.negocio.Vistas.LoteVista;

/**
 * Pruebas de las reglas para registrar, alargar y embotellar lotes.
 * Cada prueba corre en una transacción que se deshace al terminar,
 * así no cambia los datos iniciales que usan las demás pruebas.
 */
@SpringBootTest
@Transactional
class LoteServiceTest {

    @Autowired
    private LoteService servicio;

    @Autowired
    private NegocioService negocio;

    private LoteVista crearLote(LocalDate inicio, String litros) {
        return servicio.crear(new NuevoLote(inicio, new BigDecimal(litros), null));
    }

    @Test
    void calculaLasBotellasEstimadasConLaReceta() {
        assertEquals(24, LoteService.botellasEstimadas(new BigDecimal("19")));
        assertEquals(48, LoteService.botellasEstimadas(new BigDecimal("38")));
        assertEquals(12, LoteService.botellasEstimadas(new BigDecimal("10")));
    }

    @Test
    void registraUnLoteNuevoConLaRecetaEstandar() {
        LocalDate hoy = negocio.hoy();
        LoteVista lote = servicio.crear(new NuevoLote(hoy, new BigDecimal("19"), "  Flor de Danlí  "));

        assertEquals(EstadoLote.FERMENTANDO, lote.estado());
        assertEquals(24, lote.botellasEstimadas());
        assertEquals(hoy.plusDays(11), lote.fechaListaEstimada());
        assertEquals("Flor de Danlí", lote.observaciones());
    }

    @Test
    void alargarLaFermentacionCorreLaFechaDeListo() {
        LoteVista lote = crearLote(negocio.hoy(), "19");

        LoteVista alargado = servicio.alargarFermentacion(lote.id(), new AlargarFermentacion(2));

        assertEquals(2, alargado.diasExtra());
        assertEquals(lote.fechaListaEstimada().plusDays(2), alargado.fechaListaEstimada());
    }

    @Test
    void embotellaUnLoteQueEstaListo() {
        LoteVista lote = crearLote(negocio.hoy().minusDays(12), "19");
        assertEquals(EstadoLote.LISTO, lote.estado());

        LoteVista embotellado = servicio.embotellar(lote.id(), new Embotellado(23, null));

        assertEquals(EstadoLote.EMBOTELLADO, embotellado.estado());
        assertEquals(Integer.valueOf(23), embotellado.botellasObtenidas());
        assertEquals(negocio.hoy(), embotellado.fechaEmbotellado());
    }

    @Test
    void noPermiteEmbotellarUnLoteQueTodaviaFermenta() {
        LoteVista lote = crearLote(negocio.hoy(), "19");
        Embotellado datos = new Embotellado(24, null);
        Long id = lote.id();

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> servicio.embotellar(id, datos));

        assertTrue(error.getMessage().contains("todavía está fermentando"));
    }

    @Test
    void noPermiteAlargarNiEmbotellarDosVecesUnLoteEmbotellado() {
        LoteVista lote = crearLote(negocio.hoy().minusDays(12), "19");
        Long id = lote.id();
        servicio.embotellar(id, new Embotellado(24, null));
        AlargarFermentacion dosDias = new AlargarFermentacion(2);
        Embotellado otraVez = new Embotellado(24, null);

        assertThrows(ReglaNegocioException.class, () -> servicio.alargarFermentacion(id, dosDias));
        assertThrows(ReglaNegocioException.class, () -> servicio.embotellar(id, otraVez));
    }

    @Test
    void avisaCuandoElLoteNoExiste() {
        AlargarFermentacion dosDias = new AlargarFermentacion(2);

        NoSuchElementException error = assertThrows(NoSuchElementException.class,
                () -> servicio.alargarFermentacion(9999L, dosDias));

        assertEquals("No existe el lote #9999", error.getMessage());
    }
}
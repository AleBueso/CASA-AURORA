package com.casaaurora.avisos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.casaaurora.modelo.SolicitudPedido.Estado;
import com.casaaurora.negocio.SolicitudService.SolicitudVista;

/** Pruebas del aviso por Telegram, sin conectarse a Telegram. */
class AvisoTelegramTest {

    private static final String PANEL = "https://casa-aurora-eta.vercel.app/admin";

    private SolicitudVista solicitud(String comentario) {
        return new SolicitudVista(5L, "Ana Martínez", "9876-5432", 8, new BigDecimal("280"), new BigDecimal("2240"),
                LocalDate.of(2026, 12, 20), comentario, LocalDateTime.of(2026, 12, 6, 15, 0), Estado.POR_CONFIRMAR);
    }

    @Test
    void elMensajeTraeClienteTotalFechaYEnlaceAlPanel() {
        String mensaje = AvisoTelegram.mensaje(solicitud("Es para un regalo"), PANEL);

        assertTrue(mensaje.contains("Ana Martínez · 9876-5432"));
        assertTrue(mensaje.contains("8 botellas × L.280.00 = L.2,240.00"));
        assertTrue(mensaje.contains("Entrega: 20/12/2026"));
        assertTrue(mensaje.contains("\"Es para un regalo\""));
        assertTrue(mensaje.endsWith(PANEL));
    }

    @Test
    void sinComentarioNoAgregaLaLineaDeComentario() {
        String mensaje = AvisoTelegram.mensaje(solicitud(null), PANEL);

        assertFalse(mensaje.contains("\""));
    }

    @Test
    void sinTokenNiChatQuedaDesactivadoYNoFalla() {
        AvisoTelegram aviso = new AvisoTelegram("", "", PANEL);

        assertFalse(aviso.activo());
        assertDoesNotThrow(() -> aviso.avisar(solicitud(null)));
    }

    @Test
    void conTokenYChatQuedaActivo() {
        assertTrue(new AvisoTelegram("123:abc", "5782642012", PANEL).activo());
    }
}
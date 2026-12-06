package com.casaaurora.negocio;

import com.casaaurora.negocio.SolicitudService.SolicitudVista;

/**
 * Avisa a Ruth que llegó una solicitud nueva desde la página pública.
 * SolicitudService solo conoce esta interfaz; el canal (Telegram hoy, otro mañana) se puede cambiar sin tocarlo.
 */
public interface AvisoNuevasSolicitudes {

    void avisar(SolicitudVista solicitud);
}
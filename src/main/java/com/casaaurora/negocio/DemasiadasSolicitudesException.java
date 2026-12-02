package com.casaaurora.negocio;

/** Se lanza cuando un visitante supera el límite de solicitudes públicas (responde 429). */
public class DemasiadasSolicitudesException extends RuntimeException {

    public DemasiadasSolicitudesException(String mensaje) {
        super(mensaje);
    }
}
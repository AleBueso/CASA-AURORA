package com.casaaurora.negocio;

/**
 * Se lanza cuando una acción no respeta una regla del negocio de Casa Aurora,
 * por ejemplo embotellar un lote que todavía está fermentando.
 * El ManejadorErrores la convierte en una respuesta 400 con el mensaje para Ruth.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
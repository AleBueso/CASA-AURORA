package com.casaaurora.negocio;

import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convierte los errores de la API en respuestas JSON con un mensaje claro
 * para el panel, en lugar de la página de error técnica de Spring.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final String ERROR = "error";

    /** Una regla del negocio no se cumple (ej.: embotellar un lote que no está listo). */
    @ExceptionHandler(ReglaNegocioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> reglaNegocio(ReglaNegocioException e) {
        return Map.of(ERROR, e.getMessage());
    }

    /** Un dato del formulario no pasó la validación (ej.: litros en 0). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> datosInvalidos(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Los datos enviados no son válidos");
        return Map.of(ERROR, mensaje);
    }

    /** El cuerpo de la petición no se pudo leer (ej.: una fecha mal escrita). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> formatoInvalido(HttpMessageNotReadableException e) {
        return Map.of(ERROR, "Revisá el formato de los datos (fechas como AAAA-MM-DD y números sin letras)");
    }

    /** Se pidió un lote o pedido que no existe. */
    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> noEncontrado(NoSuchElementException e) {
        return Map.of(ERROR, e.getMessage());
    }
}
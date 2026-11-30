package com.casaaurora.negocio;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Días extra de fermentación que Ruth le agrega a un lote,
 * por ejemplo cuando la temperatura baja y el vino fermenta más lento.
 */
public record AlargarFermentacion(

        @Min(value = 1, message = "Agregá al menos 1 día de fermentación")
        @Max(value = 15, message = "No se pueden agregar más de 15 días de una sola vez")
        int dias) {
}
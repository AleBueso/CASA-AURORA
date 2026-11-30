package com.casaaurora.negocio;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;

/**
 * Botellas que realmente salieron de un lote al embotellarlo.
 * Si no se indica la fecha, LoteService usa la fecha de hoy.
 */
public record Embotellado(

        @Min(value = 1, message = "Indicá al menos 1 botella")
        @Max(value = 2000, message = "Un lote no puede dar más de 2000 botellas")
        int botellas,

        @PastOrPresent(message = "La fecha de embotellado no puede ser futura")
        LocalDate fecha) {
}
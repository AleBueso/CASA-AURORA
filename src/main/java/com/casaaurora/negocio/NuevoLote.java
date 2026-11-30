package com.casaaurora.negocio;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía el panel para registrar un lote nuevo.
 * Las anotaciones validan la entrada antes de que llegue a LoteService.
 */
public record NuevoLote(

        @NotNull(message = "Indicá la fecha en que inició el lote")
        @PastOrPresent(message = "La fecha de inicio no puede ser futura")
        LocalDate fechaInicio,

        @NotNull(message = "Indicá los litros del lote")
        @Positive(message = "Los litros deben ser mayores que 0")
        @DecimalMax(value = "1000", message = "Un lote no puede pasar de 1000 litros")
        BigDecimal litros,

        @Size(max = 300, message = "Las observaciones no pueden pasar de 300 caracteres")
        String observaciones) {
}
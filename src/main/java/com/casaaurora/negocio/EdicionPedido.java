package com.casaaurora.negocio;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Cambios que Ruth puede hacer a un pedido no entregado: botellas y fecha de entrega. */
public record EdicionPedido(

        @Min(value = 1, message = "El pedido debe tener al menos 1 botella")
        @Max(value = 500, message = "Un pedido no puede pasar de 500 botellas")
        int cantidad,

        @NotNull(message = "Indicá la fecha de entrega")
        @FutureOrPresent(message = "La nueva fecha de entrega no puede ser pasada")
        LocalDate fechaEntrega) {
}
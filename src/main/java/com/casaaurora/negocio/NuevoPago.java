package com.casaaurora.negocio;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;

/**
 * Pago o anticipo que Ruth registra para un pedido.
 * Si no se indica la fecha, se usa la de hoy.
 */
public record NuevoPago(

        @NotNull(message = "Indicá el monto del pago")
        @DecimalMin(value = "1", message = "El pago debe ser de al menos L.1")
        @DecimalMax(value = "100000", message = "El pago no puede pasar de L.100,000")
        @Digits(integer = 8, fraction = 2, message = "El monto puede tener hasta 2 decimales")
        BigDecimal monto,

        @NotBlank(message = "Indicá la forma de pago")
        @Pattern(regexp = "Efectivo|Transferencia|Depósito", message = "La forma de pago debe ser Efectivo, Transferencia o Depósito")
        String forma,

        @PastOrPresent(message = "La fecha del pago no puede ser futura")
        LocalDate fecha) {
}
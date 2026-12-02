    package com.casaaurora.negocio;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía el panel para anotar un pedido o reserva.
 * El precio no se envía: lo calcula el sistema (L.300 o L.280 desde 7 botellas).
 */
public record NuevoPedido(

        @NotBlank(message = "Indicá el nombre del cliente")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        String cliente,

        @Pattern(regexp = "^$|^[0-9+\\- ]{8,20}$", message = "El teléfono solo puede tener números, espacios, + o guiones (mínimo 8)")
        String telefono,

        @NotBlank(message = "Indicá por dónde llegó el pedido")
        @Pattern(regexp = "WhatsApp|Instagram|Facebook|Recomendación|Feria|En persona",
                message = "El canal debe ser WhatsApp, Instagram, Facebook, Recomendación, Feria o En persona")
        String canal,

        @Min(value = 1, message = "El pedido debe tener al menos 1 botella")
        @Max(value = 500, message = "Un pedido no puede pasar de 500 botellas")
        int cantidad,

        @NotNull(message = "Indicá la fecha de entrega")
        @FutureOrPresent(message = "La fecha de entrega no puede ser pasada")
        LocalDate fechaEntrega) {
}
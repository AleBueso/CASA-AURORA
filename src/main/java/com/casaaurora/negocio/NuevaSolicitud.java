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
 * Datos que un cliente envía desde la página pública para pedir botellas.
 * Los límites son más estrictos que en el panel porque cualquiera puede llenar el formulario.
 * sitioWeb es un campo trampa (honeypot): está oculto para las personas, así que solo un robot lo llena.
 */
public record NuevaSolicitud(

        @NotBlank(message = "Escribí tu nombre")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        String nombre,

        @NotBlank(message = "Escribí tu teléfono para confirmarte por WhatsApp")
        @Pattern(regexp = "^[0-9+\\- ]{8,20}$", message = "El teléfono solo puede tener números, espacios, + o guiones (mínimo 8)")
        String telefono,

        @Min(value = 1, message = "Pedí al menos 1 botella")
        @Max(value = 60, message = "Para más de 60 botellas escribinos por WhatsApp")
        int cantidad,

        @NotNull(message = "Elegí la fecha de entrega")
        @FutureOrPresent(message = "La fecha de entrega no puede ser pasada")
        LocalDate fechaEntrega,

        @Size(max = 300, message = "El comentario no puede pasar de 300 caracteres")
        String comentario,

        String sitioWeb) {
}
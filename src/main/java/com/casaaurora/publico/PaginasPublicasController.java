package com.casaaurora.publico;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Direcciones cortas y fáciles de compartir para las páginas públicas.
 * casa-aurora-eta.vercel.app/pedir es la que Ruth comparte en WhatsApp, Instagram, Facebook y en el QR de ferias.
 */
@Controller
public class PaginasPublicasController {

    /** Formulario para que los clientes hagan su pedido (sin iniciar sesión). */
    @GetMapping({"/pedir", "/pedir/"})
    public String pedir() {
        return "forward:/pedir.html";
    }
}
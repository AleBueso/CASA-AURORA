package com.casaaurora.negocio;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casaaurora.negocio.Vistas.LoteVista;

import jakarta.validation.Valid;

/**
 * Acciones del panel sobre los lotes. Requiere sesión con rol ADMIN
 * y el token CSRF (ver SecurityConfig); los errores los responde ManejadorErrores.
 */
@RestController
@RequestMapping("/api/lotes")
public class LoteController {

    private final LoteService servicio;

    public LoteController(LoteService servicio) {
        this.servicio = servicio;
    }

    /** Registra un lote nuevo. Responde 201 con el lote creado. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoteVista crear(@Valid @RequestBody NuevoLote datos) {
        return servicio.crear(datos);
    }

    /** Agrega días de fermentación a un lote que todavía no está embotellado. */
    @PutMapping("/{id}/fermentacion")
    public LoteVista alargarFermentacion(@PathVariable Long id, @Valid @RequestBody AlargarFermentacion datos) {
        return servicio.alargarFermentacion(id, datos);
    }

    /** Registra las botellas obtenidas de un lote que está listo. */
    @PutMapping("/{id}/embotellar")
    public LoteVista embotellar(@PathVariable Long id, @Valid @RequestBody Embotellado datos) {
        return servicio.embotellar(id, datos);
    }
    
    /** Borra un lote registrado por error (no embotellado). Responde 204. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
package com.casaaurora.negocio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casaaurora.modelo.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    /** Busca un cliente por nombre sin importar mayúsculas, para no duplicarlo. */
    Optional<Cliente> findFirstByNombreIgnoreCase(String nombre);

    /** Clientes en orden alfabético, para sugerirlos en el formulario del panel. */
    List<Cliente> findAllByOrderByNombreAsc();
}

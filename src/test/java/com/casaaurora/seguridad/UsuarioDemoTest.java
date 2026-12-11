package com.casaaurora.seguridad;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Pruebas del usuario demo: solo existe si se configura su contraseña y nunca reemplaza a la dueña. */
class UsuarioDemoTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    private UserDetailsService usuarios(String usuarioDemo, String passwordDemo) {
        return new SecurityConfig().usuarios("ruth", "clave-ruth", usuarioDemo, passwordDemo, encoder);
    }

    @Test
    void conContrasenaDemoElProfesorPuedeEntrar() {
        UserDetails demo = usuarios("demo", "Demo-Prueba").loadUserByUsername("demo");

        assertTrue(encoder.matches("Demo-Prueba", demo.getPassword()));
        assertTrue(demo.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void sinContrasenaDemoElUsuarioDemoNoExiste() {
        UserDetailsService sinDemo = usuarios("demo", "");

        assertThrows(UsernameNotFoundException.class, () -> sinDemo.loadUserByUsername("demo"));
    }

    @Test
    void laDuenaSigueEntrandoConSuPropiaContrasena() {
        UserDetails ruth = usuarios("demo", "Demo-Prueba").loadUserByUsername("ruth");

        assertTrue(encoder.matches("clave-ruth", ruth.getPassword()));
    }

    @Test
    void elDemoNoPuedeReemplazarALaDuena() {
        UserDetails ruth = usuarios("ruth", "otra-clave").loadUserByUsername("ruth");

        assertTrue(encoder.matches("clave-ruth", ruth.getPassword()));
    }
}
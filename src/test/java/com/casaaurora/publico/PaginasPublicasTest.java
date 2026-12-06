package com.casaaurora.publico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/** Las páginas públicas se abren sin iniciar sesión. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaginasPublicasTest {

    @Value("${local.server.port}")
    private int puerto;

    private HttpResponse<String> abrir(String ruta) throws Exception {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Accept", "text/html").GET().build();
        return HttpClient.newHttpClient().send(peticion, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void laDireccionCortaPedirMuestraElFormularioSinLogin() throws Exception {
        HttpResponse<String> respuesta = abrir("/pedir");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("Hacé tu pedido"));
    }

    @Test
    void elPanelSigueProtegidoSinSesion() throws Exception {
        HttpResponse<String> respuesta = abrir("/admin");

        assertTrue(respuesta.statusCode() == 302 || respuesta.statusCode() == 401,
                "El panel no debe mostrarse sin sesión, respondió " + respuesta.statusCode());
    }
}
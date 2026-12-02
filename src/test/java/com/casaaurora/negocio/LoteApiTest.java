package com.casaaurora.negocio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

/**
 * Pruebas de la API de lotes de punta a punta: sesión, token CSRF,
 * validaciones (400), reglas del negocio (400) y lote inexistente (404).
 * DirtiesContext descarta la base de datos al terminar para no afectar otras pruebas.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LoteApiTest {

    private static final Pattern TOKEN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    @Value("${local.server.port}")
    private int puerto;

    @Value("${app.admin.usuario}")
    private String usuario;

    @Value("${app.admin.password}")
    private String password;

    private HttpClient cliente;

    @BeforeEach
    void nuevoNavegador() {
        cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    private URI url(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }

    private String tokenCsrf() throws Exception {
        String json = cliente.send(HttpRequest.newBuilder(url("/api/csrf")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).body();
        Matcher m = TOKEN.matcher(json);
        assertTrue(m.find(), "La respuesta de /api/csrf no trae token");
        return m.group(1);
    }

    private void iniciarSesion() throws Exception {
        String formulario = "username=" + URLEncoder.encode(usuario, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8)
                + "&_csrf=" + URLEncoder.encode(tokenCsrf(), StandardCharsets.UTF_8);
        HttpResponse<String> r = cliente.send(HttpRequest.newBuilder(url("/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formulario)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, r.statusCode());
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String json, boolean conToken) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(url(ruta))
                .header("Content-Type", "application/json")
                .method(metodo, HttpRequest.BodyPublishers.ofString(json));
        if (conToken) {
            peticion.header("X-CSRF-TOKEN", tokenCsrf());
        }
        return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String hoy() {
        return LocalDate.now(ZoneId.of("America/Tegucigalpa")).toString();
    }

    @Test
    void registraUnLoteYRespondeCreado() throws Exception {
        iniciarSesion();

        HttpResponse<String> r = enviar("POST", "/api/lotes",
                "{\"fechaInicio\":\"" + hoy() + "\",\"litros\":19,\"observaciones\":\"Prueba API\"}", true);

        assertEquals(201, r.statusCode());
        assertTrue(r.body().contains("\"botellasEstimadas\":24"), r.body());
        assertTrue(r.body().contains("\"estado\":\"FERMENTANDO\""), r.body());
    }

    @Test
    void litrosEnCeroRespondeErrorClaro() throws Exception {
        iniciarSesion();

        HttpResponse<String> r = enviar("POST", "/api/lotes",
                "{\"fechaInicio\":\"" + hoy() + "\",\"litros\":0}", true);

        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("Los litros deben ser mayores que 0"), r.body());
    }

    @Test
    void noPermiteEmbotellarUnLoteQueFermenta() throws Exception {
        iniciarSesion();
        String creado = enviar("POST", "/api/lotes", "{\"fechaInicio\":\"" + hoy() + "\",\"litros\":19}", true).body();
        Matcher id = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(creado);
        assertTrue(id.find(), creado);

        HttpResponse<String> r = enviar("PUT", "/api/lotes/" + id.group(1) + "/embotellar", "{\"botellas\":24}", true);

        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("todavía está fermentando"), r.body());
    }

    @Test
    void loteInexistenteRespondeNoEncontrado() throws Exception {
        iniciarSesion();

        HttpResponse<String> r = enviar("PUT", "/api/lotes/9999/fermentacion", "{\"dias\":2}", true);

        assertEquals(404, r.statusCode());
        assertTrue(r.body().contains("No existe el lote #9999"), r.body());
    }

    @Test
    void sinTokenCsrfLaAccionEsBloqueada() throws Exception {
        iniciarSesion();

        HttpResponse<String> r = enviar("POST", "/api/lotes",
                "{\"fechaInicio\":\"" + hoy() + "\",\"litros\":19}", false);

        assertEquals(403, r.statusCode());
    }

    @Test
    void sinSesionNoSePuedeRegistrarLotes() throws Exception {
        HttpResponse<String> r = enviar("POST", "/api/lotes",
                "{\"fechaInicio\":\"" + hoy() + "\",\"litros\":19}", true);

        assertEquals(401, r.statusCode());
    }
}
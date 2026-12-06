package com.casaaurora.avisos;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.casaaurora.negocio.AvisoNuevasSolicitudes;
import com.casaaurora.negocio.SolicitudService.SolicitudVista;

/**
 * Envía un mensaje por Telegram cuando un cliente pide desde /pedir.
 * El token y el chat se leen de variables de entorno (TELEGRAM_BOT_TOKEN y TELEGRAM_CHAT_ID).
 * Si faltan, no envía nada y la app sigue funcionando igual.
 * El envío es asíncrono: el cliente no espera a Telegram, y si Telegram falla solo queda en el log.
 */
@Component
public class AvisoTelegram implements AvisoNuevasSolicitudes {

    private static final Logger log = LoggerFactory.getLogger(AvisoTelegram.class);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String token;
    private final String chatId;
    private final String urlPanel;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public AvisoTelegram(@Value("${app.telegram.token:}") String token,
                         @Value("${app.telegram.chat-id:}") String chatId,
                         @Value("${app.url-panel:https://casa-aurora-eta.vercel.app/admin}") String urlPanel) {
        this.token = token == null ? "" : token.trim();
        this.chatId = chatId == null ? "" : chatId.trim();
        this.urlPanel = urlPanel;
    }

    /** Solo envía si están configurados el token y el chat. */
    public boolean activo() {
        return !token.isBlank() && !chatId.isBlank();
    }

    @Override
    public void avisar(SolicitudVista solicitud) {
        if (!activo()) {
            log.info("Aviso por Telegram desactivado: faltan TELEGRAM_BOT_TOKEN o TELEGRAM_CHAT_ID");
            return;
        }
        String cuerpo = "chat_id=" + codificar(chatId) + "&text=" + codificar(mensaje(solicitud, urlPanel));
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("https://api.telegram.org/bot" + token + "/sendMessage"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        http.sendAsync(peticion, HttpResponse.BodyHandlers.ofString())
                .whenComplete((respuesta, error) -> {
                    if (error != null) {
                        log.warn("No se pudo enviar el aviso por Telegram de la solicitud #{}: {}", solicitud.id(), error.getClass().getSimpleName());
                    } else if (respuesta.statusCode() != 200) {
                        log.warn("Telegram respondió {} al aviso de la solicitud #{}", respuesta.statusCode(), solicitud.id());
                    }
                });
    }

    /** Texto del aviso que le llega a Ruth. */
    static String mensaje(SolicitudVista s, String urlPanel) {
        StringBuilder texto = new StringBuilder()
                .append("🍷 Nueva solicitud en Casa Aurora\n")
                .append("Cliente: ").append(s.nombre()).append(" · ").append(s.telefono()).append('\n')
                .append(s.cantidad()).append(s.cantidad() == 1 ? " botella × " : " botellas × ")
                .append(lempiras(s.precioUnitario())).append(" = ").append(lempiras(s.total())).append('\n')
                .append("Entrega: ").append(s.fechaEntrega().format(FECHA)).append('\n');
        if (s.comentario() != null && !s.comentario().isBlank()) {
            texto.append('"').append(s.comentario()).append("\"\n");
        }
        return texto.append("Revisala en el panel: ").append(urlPanel).toString();
    }

    private static String lempiras(BigDecimal monto) {
        return String.format(Locale.US, "L.%,.2f", monto);
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }
}
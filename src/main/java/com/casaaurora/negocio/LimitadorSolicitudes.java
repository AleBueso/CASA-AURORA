package com.casaaurora.negocio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Limita cuántas solicitudes públicas puede enviar un mismo visitante (por su IP):
 * máximo 5 por hora. Frena el spam y los robots sin pedirle login al cliente.
 */
@Component
public class LimitadorSolicitudes {

    static final int MAXIMO_POR_HORA = 5;
    private static final Duration VENTANA = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> envios = new ConcurrentHashMap<>();
    private final Clock reloj;

    public LimitadorSolicitudes() {
        this(Clock.systemUTC());
    }

    /** Permite usar un reloj fijo en las pruebas. */
    LimitadorSolicitudes(Clock reloj) {
        this.reloj = reloj;
    }

    /** Devuelve true y registra el envío si el visitante todavía no llegó al límite. */
    public boolean permitir(String visitante) {
        Instant ahora = reloj.instant();
        Instant haceUnaHora = ahora.minus(VENTANA);
        Deque<Instant> recientes = envios.computeIfAbsent(visitante, clave -> new ArrayDeque<>());
        synchronized (recientes) {
            while (!recientes.isEmpty() && recientes.peekFirst().isBefore(haceUnaHora)) {
                recientes.pollFirst();
            }
            if (recientes.size() >= MAXIMO_POR_HORA) {
                return false;
            }
            recientes.addLast(ahora);
            return true;
        }
    }
}
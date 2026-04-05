package com.example.meteapp;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.springframework.lang.NonNull;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Interceptor che applica un limite di velocità (rate limiting) per IP
 * sugli endpoint REST {@code /api/**}.
 *
 * <h3>Perché il rate limiting?</h3>
 * <ul>
 *   <li><strong>Nominatim Usage Policy</strong>: la policy pubblica di OSM/Nominatim
 *       vieta l'uso intensivo del geocoding; ogni nostra richiesta a /api/weather
 *       genera almeno una chiamata a Nominatim. Senza rate limiting un singolo
 *       utente o bot potrebbe causare la nostra sospensione dal servizio.</li>
 *   <li><strong>DoS parziale</strong>: un numero eccessivo di richieste può
 *       saturare la memoria e i thread del server.</li>
 * </ul>
 *
 * <h3>Algoritmo: sliding window</h3>
 * Per ogni indirizzo IP viene mantenuta una coda ({@link Deque}) di timestamp
 * delle richieste ricevute nell'ultimo minuto. Prima di ogni richiesta:
 * <ol>
 *   <li>Si rimuovono i timestamp più vecchi di 60 secondi (sliding window).</li>
 *   <li>Se il totale supera {@link #MAX_REQUESTS}, si risponde HTTP 429.</li>
 *   <li>Altrimenti si aggiunge il timestamp corrente e si lascia passare la richiesta.</li>
 * </ol>
 * L'operazione è atomica grazie a {@link ConcurrentHashMap#compute}, sicura
 * in ambienti multi-thread (Tomcat usa un thread pool).
 *
 * <h3>Nota sulla memoria</h3>
 * Le entry relative a IP che non fanno più richieste rimangono nella mappa
 * come code vuote. Per un'app con traffico limitato (uso non commerciale) il
 * consumo è trascurabile. In un ambiente ad alto traffico si userebbe un cache
 * con scadenza automatica (es. Caffeine o Redis).
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    /** Numero massimo di richieste consentite per IP nella finestra temporale. */
    private static final int MAX_REQUESTS = 30;

    /** Durata della finestra temporale in millisecondi (1 minuto). */
    private static final long WINDOW_MS = 60_000L;

    /**
     * Mappa IP → coda di timestamp delle richieste recenti (nell'ultimo minuto).
     * {@link ConcurrentHashMap} è thread-safe per le operazioni {@code compute},
     * che vengono eseguite atomicamente.
     */
    private final ConcurrentHashMap<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();

    /**
     * Intercetta ogni richiesta verso {@code /api/**} prima che raggiunga il controller.
     *
     * @return {@code true} se la richiesta è consentita, {@code false} se rifiutata (HTTP 429)
     */
    @Override
    public boolean preHandle(@NonNull HttpServletRequest request,
                             @NonNull HttpServletResponse response,
                             @NonNull Object handler) throws IOException {

        String ip  = request.getRemoteAddr();
        long   now = System.currentTimeMillis();

        // Array usato come riferimento mutabile catturabile dalla lambda.
        // Le lambda in Java non possono modificare variabili locali ordinarie;
        // un array a un elemento è il modo idiomatico per aggirare questa limitazione.
        boolean[] allowed = {true};

        // compute() su ConcurrentHashMap è atomico: garantisce che l'intera
        // lettura + modifica della coda avvenga senza interferenze da altri thread.
        requestLog.compute(ip, (k, deque) -> {
            if (deque == null) deque = new ArrayDeque<>();

            // Rimuovi timestamp scaduti (sliding window): mantieni solo l'ultimo minuto.
            while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MS) {
                deque.pollFirst();
            }

            if (deque.size() >= MAX_REQUESTS) {
                // Quota esaurita: non aggiungiamo il timestamp e notifichiamo il rifiuto.
                allowed[0] = false;
            } else {
                deque.addLast(now);
            }
            return deque;
        });

        if (!allowed[0]) {
            // Log a WARN senza dettagli eccessivi: serve per monitorare abusi,
            // ma non include path o parametri per evitare di loggare input utente.
            log.warn("Rate limit superato per IP: {}", ip);

            response.setStatus(429); // 429 Too Many Requests (RFC 6585)
            response.setContentType("application/json;charset=UTF-8");
            // Retry-After: il browser/client sa che può riprovare dopo 60 secondi.
            response.setHeader("Retry-After", "60");
            response.getWriter().write(
                    "{\"error\":\"Troppe richieste. Riprovare tra un minuto.\"}");
            return false; // blocca la catena: il controller non viene invocato
        }

        return true; // lascia proseguire la richiesta
    }
}

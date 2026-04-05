package com.example.meteapp;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro HTTP che aggiunge header di sicurezza a ogni risposta del server.
 *
 * <p>Gli header implementano le principali difese OWASP contro:
 * <ul>
 *   <li>XSS (Cross-Site Scripting) — tramite Content-Security-Policy</li>
 *   <li>Clickjacking — tramite X-Frame-Options</li>
 *   <li>MIME sniffing — tramite X-Content-Type-Options</li>
 * </ul>
 *
 * <p>Viene eseguito una sola volta per richiesta grazie a {@link OncePerRequestFilter}.
 * Spring Boot lo rileva automaticamente tramite {@code @Component} e lo registra
 * nella catena di filtri Servlet.
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    /**
     * Content Security Policy dell'applicazione.
     *
     * <ul>
     *   <li>{@code default-src 'self'} — per default solo risorse dello stesso server</li>
     *   <li>{@code img-src 'self'} — nessuna immagine esterna (le icone meteo sono ora emoji Unicode)</li>
     *   <li>{@code frame-src https://www.openstreetmap.org} — mappa OSM in iframe</li>
     *   <li>{@code style-src 'self' 'unsafe-inline'} — stili inline nell'HTML statico</li>
     *   <li>{@code script-src 'self' 'unsafe-inline'} — script inline nell'HTML statico</li>
     *   <li>{@code connect-src 'self'} — fetch() solo verso lo stesso server</li>
     * </ul>
     *
     * <p><strong>Nota:</strong> {@code 'unsafe-inline'} per style/script è necessario perché
     * il frontend usa stili e script inline nell'HTML statico. In un progetto più avanzato
     * si userebbe un nonce CSP per evitare 'unsafe-inline'.
     */
    private static final String CSP_VALUE =
            "default-src 'self'; " +
            "img-src 'self'; " +
            "frame-src https://www.openstreetmap.org; " +
            "style-src 'self' 'unsafe-inline'; " +
            "script-src 'self' 'unsafe-inline'; " +
            "connect-src 'self'";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // Impedisce al browser di indovinare il MIME type delle risorse (MIME sniffing).
        // Senza questo header un file .txt potrebbe essere eseguito come script.
        response.setHeader("X-Content-Type-Options", "nosniff");

        // Impedisce che questa app venga inclusa in iframe di altri siti (clickjacking).
        // SAMEORIGIN: consente iframe solo dallo stesso dominio (es. i test in locale).
        response.setHeader("X-Frame-Options", "SAMEORIGIN");

        // Definisce quali risorse il browser può caricare (vedi costante CSP_VALUE).
        response.setHeader("Content-Security-Policy", CSP_VALUE);

        // Controlla quali informazioni vengono incluse nell'header Referer delle richieste
        // uscenti. "strict-origin-when-cross-origin" invia solo l'origine (no path/query)
        // per richieste cross-origin, proteggendo da fughe di URL sensibili.
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        // Disabilita esplicitamente le API browser non usate dall'app.
        // Riduce la superficie d'attacco e rispetta il principio del minimo privilegio.
        response.setHeader("Permissions-Policy", "geolocation=(), camera=(), microphone=()");

        // HTTP Strict Transport Security (HSTS): ordina al browser di usare SOLO HTTPS
        // per i prossimi 365 giorni, anche se l'utente digitasse "http://...".
        // Protegge da attacchi downgrade (SSL stripping) e da certificati fraudolenti.
        // NOTA: ha effetto solo su connessioni HTTPS; su HTTP il browser ignora l'header.
        response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");

        // Impedisce a plug-in Adobe (Flash, Acrobat) di caricare dati da questo dominio
        // tramite policy file cross-domain. Flash è obsoleto, ma la difesa è a costo zero.
        response.setHeader("X-Permitted-Cross-Domain-Policies", "none");

        filterChain.doFilter(request, response);
    }
}

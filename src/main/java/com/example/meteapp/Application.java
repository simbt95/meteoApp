package com.example.meteapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto di ingresso dell'applicazione Spring Boot «App Meteo».
 *
 * <p>L'annotazione {@link SpringBootApplication} abilita in un colpo solo:
 * <ul>
 *   <li>la configurazione automatica di Spring Boot;</li>
 *   <li>la scansione dei componenti nel package corrente e nei sotto-package;</li>
 *   <li>l'importazione della configurazione Spring.</li>
 * </ul>
 *
 * <p><strong>Come avviare:</strong>
 * <pre>{@code
 *   mvn spring-boot:run
 * }</pre>
 * oppure, dopo il build con {@code mvn package}:
 * <pre>{@code
 *   java -jar target/meteapp-1.0-SNAPSHOT.jar
 * }</pre>
 * L'applicazione sarà disponibile su {@code http://localhost:8080}.
 *
 * <p><strong>API esterne utilizzate:</strong>
 * <ul>
 *   <li>Nominatim (OpenStreetMap) — geocoding gratuito, senza API key.</li>
 *   <li>Open-Meteo — dati meteo in tempo reale, gratuito, senza API key.</li>
 *   <li>OpenStreetMap embed — mappa posizione tramite iframe (conformità GDPR).</li>
 * </ul>
 */
@SpringBootApplication
public class Application {

    /**
     * Avvia il contesto Spring Boot.
     *
     * @param args argomenti della riga di comando (passati a Spring per
     *             consentire override di proprietà, es. {@code --server.port=9090})
     */
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
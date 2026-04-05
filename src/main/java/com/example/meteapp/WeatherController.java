package com.example.meteapp;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/*
 * ================================ CONCETTI CHIAVE PER PRINCIPIANTI ================================
 *
 * REST (Representational State Transfer): stile architetturale per API web.
 * Il client (browser) fa richieste HTTP al server; il server risponde con JSON.
 *
 * @RestController  — dice a Spring: "questa classe gestisce richieste HTTP e le risposte
 *                    sono automaticamente convertite in JSON" (combina @Controller + @ResponseBody).
 *
 * @RequestMapping  — prefisso URL condiviso da tutti i metodi della classe.
 *                    Tutti gli endpoint di questo controller iniziano con "/api/weather".
 *
 * @CrossOrigin     — permette al browser di fare richieste a questo server da una pagina
 *                    servita da un'altra origine (CORS: Cross-Origin Resource Sharing).
 *                    In produzione limitare alle origini note.
 *
 * ResponseEntity   — envelope (involucro) della risposta HTTP: contiene sia il corpo (body)
 *                    sia il codice di stato (200 OK, 400 Bad Request, 502 Bad Gateway...).
 * ===================================================================================================
 */
/**
 * Controller REST che espone tre endpoint:
 * <ul>
 *   <li>{@code GET /api/weather/{city}}        — meteo per nome città</li>
 *   <li>{@code GET /api/weather/search/{city}} — opzioni per città ambigua</li>
 *   <li>{@code GET /api/weather/by-coords}     — meteo da coordinate GPS</li>
 * </ul>
 *
 * <p>Flusso dati: browser → questo controller → WeatherService → Nominatim + Open-Meteo → risposta JSON.
 */
@RestController
@RequestMapping("/api/weather")
// CORS non necessario: il frontend è servito dallo stesso server Spring Boot.
// Se in futuro si disaccoppia il frontend, impostare origini esplicite invece di "*".
public class WeatherController {

    /** Servizio Spring che gestisce geocoding e recupero dati meteo. */
    private final WeatherService weatherService;

    /**
     * Logger per tracciare le richieste HTTP in arrivo e gli eventuali errori.
     * Ogni classe ha il proprio logger identificato dal suo nome completo.
     */
    private static final Logger log = LoggerFactory.getLogger(WeatherController.class);

    /**
     * Lunghezza massima consentita per il nome di una città.
     * Protegge da input anomali (es. attacchi con stringhe enormi).
     */
    private static final int MAX_CITY_LENGTH = 150;

    /** Lunghezza massima del displayName passato dall'utente come parametro query. */
    private static final int MAX_DISPLAY_NAME_LENGTH = 300;

    /**
     * Valori ammessi per l'unità di temperatura.
     * Whitelist esplicita: qualsiasi altro valore viene rifiutato con HTTP 400.
     */
    private static final java.util.Set<String> VALID_TEMP_UNITS =
            java.util.Set.of("celsius", "fahrenheit");

    /**
     * Valori ammessi per l'unità di velocità del vento.
     * Whitelist esplicita: qualsiasi altro valore viene rifiutato con HTTP 400.
     */
    private static final java.util.Set<String> VALID_WIND_UNITS =
            java.util.Set.of("kmh", "knots");

    /**
     * Costruttore con iniezione delle dipendenze Spring (constructor injection).
     *
     * <p><strong>Cos'è l'iniezione di dipendenze?</strong><br>
     * Anziché creare noi stessi l'istanza con {@code new WeatherService()}, diciamo a Spring
     * di farlo. Spring crea un'unica istanza di WeatherService (grazie a {@code @Service})
     * e la "inietta" qui quando crea il controller. Vantaggi:
     * <ul>
     *   <li>Testabilità: nei test possiamo passare una versione "finta" (mock) del servizio.</li>
     *   <li>Disaccoppiamento: il controller non dipende da come viene costruito il servizio.</li>
     * </ul>
     * Da Spring 4.3 in poi {@code @Autowired} è opzionale su un costruttore con un unico
     * parametro: Spring lo rileva e inietta automaticamente il bean.
     *
     * @param weatherService il servizio meteo iniettato dal contesto Spring
     */
    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    /**
     * Restituisce i dati meteo correnti per una citt&agrave; specificata per nome.
     *
     * <p>Se la citt&agrave; &egrave; ambigua (pi&ugrave; luoghi geograficamente distanti), la risposta
     * contiene {@code "ambiguous": true} e la lista delle opzioni da mostrare
     * all'utente. In caso di errore restituisce HTTP 502 Bad Gateway.
     *
     * @param city     nome della citt&agrave; (path variable, URL-encoded dal client)
     * @param tempUnit unit&agrave; di temperatura: {@code celsius} (default) o {@code fahrenheit}
     * @param windUnit unit&agrave; del vento: {@code kmh} (default) o {@code knots}
     * @return {@link ResponseEntity} con la mappa JSON dei dati meteo
     */
    @GetMapping("/{city}")
    public ResponseEntity<Map<String, Object>> getWeather(
            @PathVariable String city,
            @RequestParam(defaultValue = "celsius") String tempUnit,
            @RequestParam(defaultValue = "kmh") String windUnit) {
        try {
            // Protezione base: nomi città troppo lunghi sono quasi certamente input non validi
            // e possono rallentare o confondere l'API di geocoding.
            if (city.length() > MAX_CITY_LENGTH) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Nome città troppo lungo (max " + MAX_CITY_LENGTH + " caratteri)");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            // Whitelist per unità: rifiuta valori non riconosciuti per evitare
            // comportamenti imprevisti e tentativi di fuzzing sui parametri.
            if (!VALID_TEMP_UNITS.contains(tempUnit.toLowerCase())) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Unità temperatura non valida. Valori accettati: celsius, fahrenheit");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            if (!VALID_WIND_UNITS.contains(windUnit.toLowerCase())) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Unità vento non valida. Valori accettati: kmh, knots");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            log.info("GET /api/weather/{} (temp={}, wind={})", city, tempUnit, windUnit);
            WeatherService.ResolvedCity resolved = weatherService.resolveCity(city);
            WeatherData data = weatherService.getWeatherData(resolved.lat(), resolved.lon());
            List<Map<String, Object>> forecast = weatherService.getForecast(resolved.lat(), resolved.lon());
            return ResponseEntity.ok(buildWeatherResponse(data, resolved.resolvedName(), tempUnit, windUnit, forecast));
        } catch (AmbiguousCityException e) {
            // La città è ambigua: il frontend mostra le opzioni disponibili all'utente,
            // che poi seleziona quella corretta cliccando → l'app chiama /by-coords.
            log.info("Città ambigua '{}': {} opzioni", city, e.getOptions().size());
            Map<String, Object> response = new HashMap<>();
            response.put("ambiguous", true);
            response.put("city", city);
            response.put("options", e.getOptions());
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            // Città non trovata su Nominatim: è un errore atteso e il messaggio è sicuro
            // da mostrare all'utente (es. "Città non trovata: Atlantide").
            log.warn("Città non trovata per richiesta '{}': {}", city, e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            // Errore generico (rete, JSON malformato, ecc.).
            // log.error con il quarto argomento 'e' stampa anche il full stack trace nel log,
            // fondamentale per diagnosticare il problema in produzione.
            log.error("Errore imprevisto per città '{}': {}", city, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            // Non esporre e.getMessage() al client: potrebbe rivelare dettagli interni.
            // I dettagli tecnici sono già nel log server-side (riga sopra).
            error.put("error", "Errore nel recupero dei dati meteo. Riprovare più tardi.");
            // HTTP 502 Bad Gateway: il server non ha potuto ottenere risposta dall'API esterna
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
        }
    }

    /**
     * Recupera l'elenco grezzo delle opzioni citt&agrave; da Nominatim senza applicare
     * la logica di deduplicazione geografica.
     * Utile per funzionalit&agrave; di ricerca/autocomplete o per debug.
     *
     * @param city nome della citt&agrave;
     * @return lista delle opzioni con {@code displayName}, {@code lat}, {@code lon}
     */
    @GetMapping("/search/{city}")
    public ResponseEntity<Map<String, Object>> searchCity(@PathVariable String city) {
        try {
            // Stessa protezione lunghezza dell'endpoint principale: evita payload anomali.
            if (city.length() > MAX_CITY_LENGTH) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Nome città troppo lungo (max " + MAX_CITY_LENGTH + " caratteri)");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            List<Map<String, Object>> options = weatherService.getCityOptions(city);
            Map<String, Object> response = new HashMap<>();
            response.put("city", city);
            response.put("options", options);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Errore nella ricerca città '{}': {}", city, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Errore nella ricerca. Riprovare più tardi.");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
        }
    }

    /**
     * Recupera i dati meteo usando coordinate geografiche dirette.
     * Viene chiamato dopo che l'utente ha selezionato la citt&agrave; corretta dall'elenco
     * presentato in caso di ambiguit&agrave; (risposta con {@code "ambiguous": true}).
     *
     * @param lat         latitudine in gradi decimali
     * @param lon         longitudine in gradi decimali
     * @param displayName nome da visualizzare nella UI (es. "Roma, Lazio, Italia")
     * @param tempUnit    unit&agrave; temperatura: {@code celsius} o {@code fahrenheit}
     * @param windUnit    unit&agrave; vento: {@code kmh} o {@code knots}
     * @return dati meteo formattati per il frontend
     */
    @GetMapping("/by-coords")
    public ResponseEntity<Map<String, Object>> getWeatherByCoords(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "") String displayName,
            @RequestParam(defaultValue = "celsius") String tempUnit,
            @RequestParam(defaultValue = "kmh") String windUnit) {
        try {
            // Validazione range: la latitudine deve essere -90..+90, la longitudine -180..+180.
            // Valori fuori range potrebbero causare risposte API non valide o errori imprevedibili.
            if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Coordinate non valide: lat deve essere in [-90, 90], lon in [-180, 180]");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            // Whitelist unità anche in questo endpoint
            if (!VALID_TEMP_UNITS.contains(tempUnit.toLowerCase())) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Unità temperatura non valida. Valori accettati: celsius, fahrenheit");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            if (!VALID_WIND_UNITS.contains(windUnit.toLowerCase())) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Unità vento non valida. Valori accettati: kmh, knots");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            // Limite lunghezza displayName: evita payload anomali nel parametro query
            if (displayName.length() > MAX_DISPLAY_NAME_LENGTH) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Nome visualizzato troppo lungo (max " + MAX_DISPLAY_NAME_LENGTH + " caratteri)");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            log.info("GET /api/weather/by-coords lat={}, lon={}, name='{}'", lat, lon, displayName);
            WeatherData data = weatherService.getWeatherData(lat, lon);
            // Usa solo il primo campo del displayName (es. "Roma, Lazio, Italia" → "Roma")
            String cityName = displayName.contains(",") ? displayName.split(",")[0].trim() : displayName;
            List<Map<String, Object>> forecast = weatherService.getForecast(lat, lon);
            return ResponseEntity.ok(buildWeatherResponse(data, cityName, tempUnit, windUnit, forecast));
        } catch (Exception e) {
            log.error("Errore per coordinate lat={}, lon={}: {}", lat, lon, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Errore nel recupero dei dati meteo. Riprovare più tardi.");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
        }
    }

    /**
     * Costruisce la mappa di risposta meteo standardizzata applicando le
     * conversioni di unità richieste dal client.
     *
     * <p>Campi della risposta JSON:
     * <ul>
     *   <li>{@code city} — nome della città</li>
     *   <li>{@code temperature} — es. {@code "20.5 °C"} o {@code "68.9 °F"}</li>
     *   <li>{@code windSpeed} — es. {@code "15.3 km/h"} o {@code "8.3 nodi"}</li>
     *   <li>{@code windDirection} — sigla cardinale (es. {@code "NW"})</li>
     *   <li>{@code windDegrees} — gradi direzione vento (per la freccia SVG nel frontend)</li>
     *   <li>{@code windCompass} — sigla + gradi (es. {@code "NW (315°)"})</li>
     *   <li>{@code description} — descrizione testuale WMO (es. {@code "Cielo sereno"})</li>
     *   <li>{@code icon} — emoji Unicode che rappresenta le condizioni meteo</li>
     *   <li>{@code mapUrl} — URL Google Maps embed (presente solo se le coordinate sono note)</li>
     * </ul>
     *
     * @param data     dati meteo grezzi da Open-Meteo
     * @param cityName nome della città da mostrare nella UI
     * @param tempUnit unità di temperatura ({@code celsius} o {@code fahrenheit})
     * @param windUnit unità del vento ({@code kmh} o {@code knots})
     * @return mappa pronta per la serializzazione JSON
     */
    private Map<String, Object> buildWeatherResponse(WeatherData data, String cityName,
                                                     String tempUnit, String windUnit,
                                                     List<Map<String, Object>> forecast) {
        Map<String, Object> response = new HashMap<>();
        response.put("city", cityName);

        // --- Temperatura: conversione opzionale Celsius → Fahrenheit ---
        double temp = data.getTemperature();
        if ("fahrenheit".equalsIgnoreCase(tempUnit)) {
            temp = Utils.celsiusToFahrenheit(temp);
            response.put("temperature", String.format("%.1f \u00b0F", temp));
        } else {
            response.put("temperature", String.format("%.1f \u00b0C", temp));
        }

        // --- Vento: conversione opzionale km/h → nodi ---
        double windSpeed = data.getWindSpeed();
        if ("knots".equalsIgnoreCase(windUnit)) {
            windSpeed = Utils.kmhToKnots(windSpeed);
            response.put("windSpeed", String.format("%.1f nodi", windSpeed));
        } else {
            response.put("windSpeed", String.format("%.1f km/h", windSpeed));
        }

        // Direzione cardinale (es. "NW") e gradi numerici per la freccia SVG nel frontend
        response.put("windDirection", Utils.degreesToCardinal(data.getWindDirection()));
        response.put("windDegrees", data.getWindDirection());
        // Formato compatto utile per tooltip o testi descrittivi (es. "NW (315°)")
        response.put("windCompass", Utils.getWindCompass(data.getWindDirection()));

        // Descrizione testuale e URL icona basati sul codice WMO Open-Meteo
        response.put("description", Utils.getWeatherDescription(data.getWeatherCode()));
        response.put("icon", Utils.getWeatherIcon(data.getWeatherCode(), data.isDay()));
        // Orario locale della posizione (HH:MM) e flag giorno/notte per le icone
        response.put("localTime", data.getLocalTime());
        response.put("isDay", data.isDay());

        // Mappa OpenStreetMap embed (conformità GDPR): l'iframe OSM non invia
        // i dati dell'utente a terze parti non europee.
        // Google Maps è stato sostituito perché il browser del visitatore avrebbe inviato
        // l'indirizzo IP direttamente ai server Google senza consenso esplicito,
        // violando l'art. 6 GDPR (base giuridica del trattamento).
        // Incluso solo se le coordinate sono disponibili (≠ 0,0 per evitare il Golfo di Guinea).
        if (data.getLatitude() != 0.0 || data.getLongitude() != 0.0) {
            // bbox = bounding box: lon_min, lat_min, lon_max, lat_max (±0.08° ≈ 8 km)
            String mapUrl = String.format(Locale.US,
                "https://www.openstreetmap.org/export/embed.html" +
                "?bbox=%.6f,%.6f,%.6f,%.6f&layer=mapnik&marker=%.6f,%.6f",
                data.getLongitude() - 0.08, data.getLatitude() - 0.08,
                data.getLongitude() + 0.08, data.getLatitude() + 0.08,
                data.getLatitude(), data.getLongitude());
            response.put("mapUrl", mapUrl);
        }

        response.put("forecast", forecast);
        return response;
    }
}

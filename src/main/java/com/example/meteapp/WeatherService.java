package com.example.meteapp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * ================================ CONCETTI CHIAVE PER PRINCIPIANTI ================================
 *
 * @Service     — dice a Spring che questa classe è un "servizio" (logica di business).
 *               Spring la crea una volta sola (singleton) e la mette a disposizione
 *               degli altri componenti tramite iniezione di dipendenze.
 *
 * throws IOException / throws InterruptedException — nella firma di un metodo avvisano
 *               il chiamante che può succedere un errore. Leggere come: "questo metodo
 *               potrebbe fallire per un problema di rete (IOException) o perché il thread
 *               viene interrotto (InterruptedException); gestiscilo con try/catch".
 *
 * Map<String, Object>  — un dizionario chiave→valore. La chiave è una stringa (nome campo),
 *               il valore può essere qualsiasi tipo Java. È il modo più semplice per
 *               costruire strutture JSON in Java: Gson le serializza automaticamente.
 *               Esempio: {"city": "Roma", "temperature": 22.5} è una Map<String, Object>.
 *
 * List<Map<String,Object>> — lista di dizionari. In JSON sarebbe un array di oggetti.
 *
 * record  — sintassi Java 16+ per creare classi dati immutabili in modo conciso.
 *               Equivale a una classe con costruttore, getter e toString() già pronti.
 *               Esempio: record ResolvedCity(double lat, double lon, String name) {}
 *               crea automaticamente i metodi lat(), lon(), name().
 *
 * stream() / filter() / collect()  — API funzionale Java (da Java 8+) per elaborare collezioni.
 *               Invece di scrivere un ciclo for, si descrive COSA fare con i dati.
 *               Esempio: lista.stream().filter(x -> x>0).collect(toList()) ⇒ tutti gli elementi >0.
 * ===================================================================================================
 */

/**
 * Servizio Spring per il geocoding e il recupero dei dati meteorologici.
 *
 * <p>Il flusso tipico di una richiesta è:
 * <ol>
 *   <li>Il client invia il nome di una città.</li>
 *   <li>{@link #getCoordinates(String)} risolve il nome in coordinate geografiche
 *       interrogando <strong>Nominatim</strong> (OpenStreetMap). Se i risultati
 *       appartengono a luoghi geograficamente distinti, viene lanciata
 *       {@link AmbiguousCityException} con le opzioni da mostrare all'utente.</li>
 *   <li>{@link #getWeatherData(double, double)} usa le coordinate per interrogare
 *       <strong>Open-Meteo</strong> e ottenere temperatura, vento e codice WMO.</li>
 * </ol>
 *
 * <p><strong>API esterne utilizzate (entrambe gratuite e senza API key):</strong>
 * <ul>
 *   <li>Nominatim (OpenStreetMap) — geocoding da nome città a coordinate</li>
 *   <li>Open-Meteo — previsioni/dati meteo correnti per coordinate GPS</li>
 * </ul>
 */
@Service
public class WeatherService {

    /**
     * Endpoint Nominatim per il geocoding.
     *
     * <p>Il parametro {@code %s} è il nome città URL-encoded.
     * {@code limit=10} limita a 10 candidati. {@code accept-language=it,en} chiede a Nominatim
     * di restituire i nomi nelle localizzazioni italiana e inglese (ad es. "Londra", "Parigi",
     * "Pechino") anziché nel nome locale originale (che potrebbe essere in alfabeto non latino).
     *
     * <p><strong>Nota:</strong> il parametro {@code featuretype=settlement} è stato rimosso
     * perché escludeva città importanti (Helsinki, Roma, Madrid) che Nominatim classifica come
     * {@code class=boundary, type=administrative}. Il filtraggio avviene lato Java via
     * {@link #ACCEPTED_CLASSES}.
     */
    private static final String NOMINATIM_URL =
            "https://nominatim.openstreetmap.org/search?q=%s&format=json&limit=10&accept-language=it,en";

    /**
     * Endpoint Open-Meteo per il meteo corrente.
     * I parametri sono latitudine e longitudine in gradi decimali.
     * {@code timezone=auto} fa sì che la risposta includa {@code utc_offset_seconds},
     * il numero di secondi di fuso orario locale rispetto a UTC, necessario per
     * calcolare l'ora locale reale nella posizione al momento della richiesta.
     */
    private static final String OPEN_METEO_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f&current_weather=true&timezone=auto";

    /**
     * Endpoint Open-Meteo per le previsioni giornaliere dei prossimi 6 giorni
     * (giorno 0 = oggi, giorni 1-5 = prossimi 5 giorni).
     * Richiede temperatura massima/minima e codice WMO per ogni giorno.
     */
    private static final String OPEN_METEO_FORECAST_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f" +
            "&daily=temperature_2m_max,temperature_2m_min,weathercode&timezone=auto&forecast_days=6";

    /**
     * Logger per tenere traccia delle operazioni: utile per il debug e per
     * diagnosticare problemi in produzione senza dover modificare il codice.
     *
     * <p>In Java, il pattern standard è usare SLF4J come "facciata" (interfaccia)
     * e Logback come implementazione concreta (inclusa da Spring Boot).
     * I messaggi appaiono nella console quando l'app è in esecuzione.
     */
    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    /**
     * Client HTTP condiviso e thread-safe (java.net.http.HttpClient, Java 11+).
     *
     * <p>{@code static final} significa:
     * <ul>
     *   <li>{@code static} — appartiene alla classe, non a ogni singola istanza;</li>
     *   <li>{@code final}  — non può essere riassegnato dopo l'inizializzazione.</li>
     * </ul>
     * La creazione di un HttpClient è costosa (alloca thread e risorse di rete):
     * condividerne uno solo migliora le prestazioni.
     *
     * <p>Il timeout di connessione (10 s) evita che il thread rimanga bloccato
     * indefinitamente se Nominatim o Open-Meteo non rispondono.
     */
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)) // se l'API non risponde entro 10s → IOException
            .build();
    /**
     * Classi OSM (OpenStreetMap) accettate come risultati geografici validi.
     * Nominatim usa la colonna {@code class} per indicare la categoria primaria:
     * <ul>
     *   <li>{@code place}    — nodi place OSM: city, town, village, ecc.</li>
     *   <li>{@code boundary} — confini amministrativi: i grandi capoluoghi come Helsinki,
     *                          Roma, Madrid sono spesso indexati solo come boundary.</li>
     * </ul>
     * Tutto il resto ({@code amenity}, {@code shop}, {@code highway}, {@code tourism}, …)
     * viene scartato: non sono insediamenti abitati.
     */
    private static final java.util.Set<String> ACCEPTED_CLASSES = java.util.Set.of(
            "place", "boundary"
    );
    /**
     * Parser JSON Gson; thread-safe in lettura, quindi può essere condiviso.
     */
    private final Gson gson = new Gson();

    /**
     * Mappa traduzioni italiano → inglese per le città il cui nome italiano
     * non viene riconosciuto da Nominatim.
     * La chiave è in MAIUSCOLO per un confronto uniforme e case-insensitive.
     */
    private final Map<String, String> italianToEnglish = Map.ofEntries(
            Map.entry("ROMA",        "Rome"),
            Map.entry("MILANO",      "Milan"),
            Map.entry("NAPOLI",      "Naples"),
            Map.entry("TORINO",      "Turin"),
            Map.entry("FIRENZE",     "Florence"),
            Map.entry("VENEZIA",     "Venice"),
            Map.entry("BOLOGNA",     "Bologna"),
            Map.entry("LONDRA",      "London"),
            Map.entry("PARIGI",      "Paris"),
            Map.entry("BERLINO",     "Berlin"),
            Map.entry("MADRID",      "Madrid"),
            Map.entry("BARCELLONA",  "Barcelona"),
            Map.entry("MOSCA",       "Moscow"),
            Map.entry("PECHINO",     "Beijing"),
            Map.entry("TOKYO",       "Tokyo"),
            Map.entry("NEW YORK",    "New York"),
            Map.entry("LOS ANGELES", "Los Angeles"),
            Map.entry("SAN PAOLO",   "S\u00e3o Paulo")
    );

    // =========================================================================
    // API pubblica
    // =========================================================================

    /**
     * Risultato della risoluzione geocoding: coordinate geografiche e nome canonico (OSM).
     *
     * <p>{@code record} (Java 16+): equivale a una classe con tre campi {@code final},
     * costruttore e metodi accessor {@code lat()}, {@code lon()}, {@code resolvedName()}
     * generati automaticamente dal compilatore.
     *
     * <p>Il {@code resolvedName} è estratto dal primo campo del {@code display_name} di
     * Nominatim, quindi restituisce il nome canonico indipendentemente dall'input
     * (es. {@code "new york"} o {@code "NEW YORK"} → {@code "New York"}).
     *
     * @param lat          latitudine in gradi decimali
     * @param lon          longitudine in gradi decimali
     * @param resolvedName nome canonico OSM (es. {@code "New York"}, {@code "Milano"})
     */
    public record ResolvedCity(double lat, double lon, String resolvedName) {}

    /**
     * Risolve il nome di una città in coordinate geografiche e nome canonico.
     *
     * <p>Questo è il metodo principale di geocoding usato dal controller.
     * Restituisce il nome canonico OSM della città (es. {@code "New York"} per
     * input {@code "new york"}), estratto dal primo campo del {@code display_name}
     * di Nominatim.
     *
     * @param city nome della città inserito dall'utente
     * @return {@link ResolvedCity} con lat, lon e nome canonico
     * @throws IllegalArgumentException se {@code city} è null o blank
     * @throws AmbiguousCityException   se esistono più luoghi distinti con quel nome
     * @throws IOException              se la città non è trovata o la chiamata HTTP fallisce
     * @throws InterruptedException     se il thread viene interrotto
     */
    public ResolvedCity resolveCity(String city) throws IOException, InterruptedException {
        // Validazione dell'input: rifiutiamo subito valori nulli o solo spazi bianchi.
        // In Java, "null" è l'assenza totale di valore; ".trim()" rimuove spazi iniziali/finali.
        if (city == null || city.trim().isEmpty()) {
            throw new IllegalArgumentException("Nome città non valido");
        }

        // Normalizziamo in maiuscolo per un confronto uniforme con la mappa italianToEnglish
        // (le sue chiavi sono tutte in MAIUSCOLO).
        String searchCity = city.trim().toUpperCase();
        log.info("Risoluzione geocoding per: '{}'", searchCity);
        List<Map<String, Object>> options = tryGetCityOptions(searchCity);

        // Piano B: se la ricerca in italiano non trova nulla, proviamo la traduzione inglese.
        // Esempio: "VENEZIA" non trovata → prova con "Venice".
        if (options.isEmpty()) {
            String englishCity = italianToEnglish.get(searchCity);
            if (englishCity != null) {
                log.debug("Nessun risultato per '{}', provo traduzione inglese: '{}'", searchCity, englishCity);
                options = tryGetCityOptions(englishCity);
            }
        }

        if (options.isEmpty()) {
            log.warn("Città non trovata: '{}'", city);
            throw new IOException("Città non trovata: " + city);
        }

        // Preferiamo risultati con class="place" (città fisiche) rispetto a
        // class="boundary" (confini amministrativi/regioni), per evitare duplicati
        // tipo "Milano comune" e "Milano città metropolitana".
        // stream() trasforma la lista in un "flusso" di elementi su cui applicare operazioni.
        // filter() mantiene solo gli elementi per cui la condizione lambda ("->") è vera.
        // collect(Collectors.toList()) raccoglie i risultati in una nuova lista.
        // Lambda "opt -> ..." è una funzione anonima: opt è ogni elemento della lista.
        List<Map<String, Object>> placeResults = options.stream()
                .filter(opt -> "place".equals(opt.get("class")))
                .collect(Collectors.toList());
        if (!placeResults.isEmpty()) {
            options = placeResults;
        }

        // Raggruppa per prossimità geografica per eliminare duplicati fisici
        // (Nominatim può restituire più entry per lo stesso luogo con nomi leggermente diversi).
        List<Map<String, Object>> clusters = deduplicateByProximity(options);
        log.debug("Trovati {} cluster geografici distinti per '{}'", clusters.size(), city);

        if (clusters.size() == 1) {
            Map<String, Object> best = clusters.get(0);
            // Estrae il nome canonico dalla prima parte del displayName Nominatim.
            // Esempio: "New York, New York, United States" → "New York".
            // Difesa contro null: se displayName è assente, usiamo l'input originale.
            String fullDisplay = (String) best.get("displayName");
            if (fullDisplay == null || fullDisplay.isBlank()) {
                fullDisplay = city; // fallback sicuro
            }
            String resolvedName = fullDisplay.contains(",")
                    ? fullDisplay.split(",")[0].trim()
                    : fullDisplay.trim();
            // Se il nome contiene caratteri non latini (es. Tokyo in giapponese, arabo, ecc.),
            // usa il valore dalla mappa di traduzione oppure l'input utente in title case.
            if (containsNonLatinScript(resolvedName)) {
                String mapped = italianToEnglish.get(searchCity);
                resolvedName = (mapped != null) ? mapped : toTitleCase(city.trim());
            }
            log.info("Città risolta: '{}' → '{}' (lat={}, lon={})",
                    city, resolvedName, best.get("lat"), best.get("lon"));
            return new ResolvedCity((Double) best.get("lat"), (Double) best.get("lon"), resolvedName);
        }

        // Più cluster distinti = ambiguità geografica: chiediamo all'utente di scegliere.
        log.info("Città ambigua '{}': {} opzioni disponibili", city, clusters.size());
        throw new AmbiguousCityException("Città ambigua: " + city, clusters);
    }

    /**
     * Risolve il nome di una città in coordinate geografiche {@code [lat, lon]}.
     *
     * <p><strong>Strategia di risoluzione:</strong>
     * <ol>
     *   <li>Prova con il nome originale normalizzato in maiuscolo.</li>
     *   <li>Se non trovato, tenta la traduzione italiano → inglese.</li>
     *   <li>Filtra i risultati preferendo quelli con {@code class=place} (città
     *       reali) rispetto a {@code class=boundary} (confini amministrativi), per
     *       evitare duplicati es. città/stato con lo stesso nome geografico.</li>
     *   <li>Raggruppa i candidati per prossimità geografica (±1° ≈ 111 km) per
     *       eliminare duplicati fisici restituiti da Nominatim in forme diverse.</li>
     *   <li>Con un solo cluster → usa il risultato più rilevante (Nominatim ordina
     *       per importanza); con più cluster → lancia {@link AmbiguousCityException}.</li>
     * </ol>
     *
     * @param city nome della città inserito dall'utente
     * @return array {@code double[2]} con {@code [latitudine, longitudine]}
     * @throws IllegalArgumentException se {@code city} è null o blank
     * @throws AmbiguousCityException   se esistono più luoghi distinti con quel nome
     * @throws IOException              se la città non è trovata o la chiamata HTTP fallisce
     * @throws InterruptedException     se il thread viene interrotto durante la chiamata HTTP
     */
    public double[] getCoordinates(String city) throws IOException, InterruptedException {
        ResolvedCity resolved = resolveCity(city);
        return new double[]{ resolved.lat(), resolved.lon() };
    }
    /**
     * Recupera i dati meteo correnti da Open-Meteo per le coordinate fornite.
     *
     * <p>La risposta JSON di Open-Meteo include l'oggetto {@code current_weather}
     * con temperatura, velocità/direzione del vento e codice WMO.
     * L'umidità relativa non è disponibile in questo endpoint.
     *
     * @param latitude  latitudine in gradi decimali
     * @param longitude longitudine in gradi decimali
     * @return {@link WeatherData} con i dati meteorologici correnti
     * @throws IOException          se la risposta HTTP non è {@code 200 OK}
     * @throws InterruptedException se il thread viene interrotto
     */
    public WeatherData getWeatherData(double latitude, double longitude)
            throws IOException, InterruptedException {

        String url = String.format(Locale.US, OPEN_METEO_URL, latitude, longitude);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                // Timeout per singola richiesta: Open-Meteo solitamente risponde in < 1s;
                // 10s è un margine generoso che protegge da server lenti o congestionati.
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Errore nella richiesta meteo: HTTP " + response.statusCode());
        }

        // Gson trasforma il testo JSON in un oggetto Java navigabile (JsonObject).
        // Se la risposta non è JSON valido, fromJson lancia JsonSyntaxException (extends RuntimeException).
        JsonObject json = gson.fromJson(response.body(), JsonObject.class);
        JsonObject currentWeather = json.getAsJsonObject("current_weather");

        // Difesa contro risposte malformate: se Open-Meteo cambia struttura o è in manutenzione,
        // l'oggetto "current_weather" potrebbe essere assente. Meglio un errore chiaro che un NullPointerException.
        if (currentWeather == null) {
            log.error("Risposta Open-Meteo non valida per lat={}, lon={}: campo 'current_weather' assente",
                    latitude, longitude);
            throw new IOException("Risposta API meteo non valida: dati correnti non disponibili");
        }

        double temperature   = currentWeather.get("temperature").getAsDouble();
        double windSpeed     = currentWeather.get("windspeed").getAsDouble();
        double windDirection = currentWeather.get("winddirection").getAsDouble();
        int    weatherCode   = currentWeather.get("weathercode").getAsInt();

        // Open-Meteo restituisce is_day: 1 se è giorno, 0 se è notte nella posizione
        boolean isDay = currentWeather.has("is_day") && currentWeather.get("is_day").getAsInt() == 1;

        // Calcola l'ora locale reale usando utc_offset_seconds (disponibile grazie a
        // &timezone=auto nell'URL). Questo dà l'ora esatta al momento della richiesta
        // nella timezone della città, non il bucket orario del dato meteo (sempre HH:00).
        String localTime = "";
        if (json.has("utc_offset_seconds")) {
            int offsetSec = json.get("utc_offset_seconds").getAsInt();
            OffsetDateTime localNow = OffsetDateTime.now(ZoneOffset.ofTotalSeconds(offsetSec));
            localTime = String.format("%02d:%02d", localNow.getHour(), localNow.getMinute());
        } else if (currentWeather.has("time")) {
            // Fallback: usa il timestamp del dato meteo (arrotondato all'ora intera)
            String rawTime = currentWeather.get("time").getAsString();
            int tIndex = rawTime.indexOf('T');
            if (tIndex >= 0 && tIndex + 1 < rawTime.length()) {
                localTime = rawTime.substring(tIndex + 1);
            }
        }

        // L'endpoint current_weather non include l'umidità → passiamo 0.0
        WeatherData data = new WeatherData(temperature, 0.0, windSpeed, windDirection, weatherCode,
                                           latitude, longitude);
        data.setDay(isDay);
        data.setLocalTime(localTime);
        return data;
    }

    /**
     * Recupera i dati meteo risolvendo prima il nome città in coordinate
     * tramite {@link #getCoordinates(String)}.
     *
     * @param city nome della città
     * @return {@link WeatherData} con i dati meteorologici correnti
     * @throws AmbiguousCityException se la città è ambigua
     * @throws IOException            se la città non è trovata o la chiamata HTTP fallisce
     * @throws InterruptedException   se il thread viene interrotto
     */
    public WeatherData getWeatherData(String city) throws IOException, InterruptedException {
        double[] coords = getCoordinates(city);
        return getWeatherData(coords[0], coords[1]);
    }

    /**
     * Recupera le previsioni meteo giornaliere per i prossimi 5 giorni (escluso oggi).
     *
     * <p>Ogni elemento della lista contiene:
     * <ul>
     *   <li>{@code date}        — data nel formato {@code YYYY-MM-DD}</li>
     *   <li>{@code tempMax}     — temperatura massima in °C</li>
     *   <li>{@code tempMin}     — temperatura minima in °C</li>
     *   <li>{@code weatherCode} — codice WMO delle condizioni previste</li>
     *   <li>{@code icon}        — emoji Unicode delle condizioni previste</li>
     * </ul>
     *
     * @param latitude  latitudine in gradi decimali
     * @param longitude longitudine in gradi decimali
     * @return lista di 5 mappe con i dati giornalieri; lista vuota in caso di errore
     * @throws IOException          se la risposta HTTP non è 200 OK
     * @throws InterruptedException se il thread viene interrotto
     */
    public List<Map<String, Object>> getForecast(double latitude, double longitude)
            throws IOException, InterruptedException {
        String url = String.format(Locale.US, OPEN_METEO_FORECAST_URL, latitude, longitude);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            log.warn("Previsioni non disponibili: HTTP {}", response.statusCode());
            return new ArrayList<>();
        }
        JsonObject json  = gson.fromJson(response.body(), JsonObject.class);
        JsonObject daily = json.getAsJsonObject("daily");
        if (daily == null) return new ArrayList<>();

        JsonArray times = daily.getAsJsonArray("time");
        JsonArray codes = daily.getAsJsonArray("weathercode");
        JsonArray maxT  = daily.getAsJsonArray("temperature_2m_max");
        JsonArray minT  = daily.getAsJsonArray("temperature_2m_min");

        List<Map<String, Object>> result = new ArrayList<>();
        // i=0 è oggi; prendiamo i 5 giorni successivi (indici 1-5)
        for (int i = 1; i <= 5 && i < times.size(); i++) {
            int code = codes.get(i).getAsInt();
            Map<String, Object> day = new HashMap<>();
            day.put("date",        times.get(i).getAsString());
            day.put("weatherCode", code);
            day.put("tempMax",     maxT.get(i).getAsDouble());
            day.put("tempMin",     minT.get(i).getAsDouble());
            day.put("icon",        Utils.getWeatherIcon(code, true));
            day.put("description", Utils.getWeatherDescription(code));
            result.add(day);
        }
        log.info("Previsioni recuperate: {} giorni per lat={}, lon={}", result.size(), latitude, longitude);
        return result;
    }

    /**
     * Restituisce le opzioni Nominatim grezze per una città senza applicare
     * la deduplicazione per cluster. Usato per funzionalità di ricerca/autocomplete.
     *
     * @param city nome della città
     * @return lista di opzioni, ognuna con {@code displayName}, {@code lat}, {@code lon}
     * @throws IllegalArgumentException se {@code city} è null o blank
     * @throws IOException              se la chiamata HTTP fallisce
     * @throws InterruptedException     se il thread viene interrotto
     */
    public List<Map<String, Object>> getCityOptions(String city)
            throws IOException, InterruptedException {
        if (city == null || city.trim().isEmpty()) {
            throw new IllegalArgumentException("Nome città non valido");
        }

        String searchCity = city.trim().toUpperCase();
        List<Map<String, Object>> options = tryGetCityOptions(searchCity);

        // Fallback a traduzione EN
        if (options.isEmpty()) {
            String englishCity = italianToEnglish.get(searchCity);
            if (englishCity != null) {
                options = tryGetCityOptions(englishCity);
            }
        }
        return options;
    }

    // =========================================================================
    // Metodi privati di supporto
    // =========================================================================

    /**
     * Esegue la chiamata HTTP a Nominatim e costruisce la lista di opzioni.
     *
     * <p>L'header {@code User-Agent} è obbligatorio secondo la
     * <a href="https://operations.osmfoundation.org/policies/nominatim/">Nominatim Acceptable Use Policy</a>.
     *
     * @param city nome città già normalizzato (maiuscolo, trim)
     * @return lista di opzioni con {@code displayName}, {@code lat}, {@code lon}, {@code class}
     * @throws IOException          se la risposta HTTP non è {@code 200 OK}
     * @throws InterruptedException se il thread viene interrotto
     */
    private List<Map<String, Object>> tryGetCityOptions(String city)
            throws IOException, InterruptedException {
        String encoded = URLEncoder.encode(city, StandardCharsets.UTF_8);
        String url = String.format(NOMINATIM_URL, encoded);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                // User-Agent richiesto dalla Nominatim Acceptable Use Policy
                .header("User-Agent", "Java-MeteoApp/1.0")
                // Timeout per singola richiesta: evita che un Nominatim lento
                // blocchi indefinitamente il thread di Tomcat.
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Errore nella richiesta geocoding: HTTP " + response.statusCode());
        }

        JsonArray results = gson.fromJson(response.body(), JsonArray.class);
        List<Map<String, Object>> options = new ArrayList<>();

        for (int i = 0; i < results.size(); i++) {
            JsonObject result = results.get(i).getAsJsonObject();

            // Difesa contro record malformati da Nominatim: saltiamo entry senza campi essenziali.
            // "has" verifica l'esistenza del campo; "isJsonNull" verifica che non sia esplicitamente null.
            if (!result.has("display_name") || result.get("display_name").isJsonNull()
                    || !result.has("lat") || !result.has("lon")) {
                log.warn("Risultato Nominatim #{} ignorato: campi obbligatori mancanti", i);
                continue; // salta questo elemento e passa al prossimo
            }

            Map<String, Object> option = new HashMap<>();
            option.put("displayName", result.get("display_name").getAsString());
            // Nominatim restituisce lat/lon come stringhe JSON (es. "41.89"), non numeri.
            // getAsDouble() le converte automaticamente in double per noi.
            option.put("lat", result.get("lat").getAsDouble());
            option.put("lon", result.get("lon").getAsDouble());
            // La classe OSM (place, boundary, ecc.) serve per filtrare i confini
            // amministrativi nella logica di resolveCity
            if (result.has("class")) {
                option.put("class", result.get("class").getAsString());
            }
            // Il tipo OSM (city, town, village, ecc.) serve per escludere luoghi non abitati
            if (result.has("type")) {
                option.put("type", result.get("type").getAsString());
            }
            options.add(option);
        }
        // Filtra per classe OSM: mantiene place (city, town...) e boundary (capoluoghi come
        // Helsinki, Roma, Madrid spesso indicizzati solo come confini amministrativi).
        // Scarta amenity (ristoranti, negozi), highway (strade) e altri non-luoghi.
        options.removeIf(opt -> {
            String cls = (String) opt.get("class");
            return cls != null && !ACCEPTED_CLASSES.contains(cls);
        });
        return options;
    }

    /**
     * Raggruppa i risultati Nominatim per prossimità geografica eliminando duplicati.
     *
     * <p>Due risultati sono considerati «lo stesso luogo fisico» se differiscono
     * di meno di 1° sia in latitudine che in longitudine (≈111 km all'equatore,
     * ≈80 km a 45° N/S). Per ogni cluster viene tenuto solo il primo elemento,
     * quello con la rilevanza più alta secondo Nominatim.
     *
     * <p>La complessità è O(n²) ma {@code n ≤ 5} (limite imposto nella query Nominatim),
     * quindi l'impatto è trascurabile.
     *
     * @param options lista di opzioni da deduplicare
     * @return lista con un solo rappresentante per cluster geografico
     */
    private List<Map<String, Object>> deduplicateByProximity(List<Map<String, Object>> options) {
        List<Map<String, Object>> clusters = new ArrayList<>();
        for (Map<String, Object> opt : options) {
            double lat = (Double) opt.get("lat");
            double lon = (Double) opt.get("lon");
            boolean alreadyCovered = clusters.stream().anyMatch(existing ->
                    Math.abs((Double) existing.get("lat") - lat) < 1.0 &&
                    Math.abs((Double) existing.get("lon") - lon) < 1.0
            );
            if (!alreadyCovered) {
                clusters.add(opt);
            }
        }
        return clusters;
    }

    private boolean containsNonLatinScript(String text) {
        for (char c : text.toCharArray()) {
            if (c > 127) {
                Character.UnicodeBlock block = Character.UnicodeBlock.of(c);
                if (block == null) continue;
                if (block.equals(Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS)
                        || block.equals(Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A)
                        || block.equals(Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B)
                        || block.equals(Character.UnicodeBlock.HIRAGANA)
                        || block.equals(Character.UnicodeBlock.KATAKANA)
                        || block.equals(Character.UnicodeBlock.ARABIC)
                        || block.equals(Character.UnicodeBlock.HEBREW)
                        || block.equals(Character.UnicodeBlock.CYRILLIC)
                        || block.equals(Character.UnicodeBlock.GREEK)
                        || block.equals(Character.UnicodeBlock.HANGUL_SYLLABLES)
                        || block.equals(Character.UnicodeBlock.THAI)
                        || block.equals(Character.UnicodeBlock.DEVANAGARI)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String toTitleCase(String input) {
        String[] words = input.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0)));
            sb.append(word.substring(1).toLowerCase());
        }
        return sb.toString();
    }
}


package com.example.meteapp;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/*
 * ================================ CONCETTI CHIAVE PER PRINCIPIANTI ================================
 *
 * Exception  — meccanismo Java per segnalare situazioni anomale.
 *               "Lanciare" (throw) un'eccezione interrompe il flusso normale
 *               e trasferisce il controllo al blocco catch più vicino.
 *
 * extends IOException  — questa classe è una sottoclasse di IOException (ereditarietà).
 *               Significa che un metodo che dichiara "throws IOException" può lanciare
 *               anche questa eccezione senza modifiche alla firma, semplificando il codice.
 *
 * List<Map<String,Object>>  — lista di dizionari: ogni elemento rappresenta un'opzione
 *               città con i campi "displayName", "lat", "lon".
 *               In JSON corrisponde a: [{"displayName":"Roma...","lat":41.9,"lon":12.5},...]
 * ===================================================================================================
 */

/**
 * Eccezione lanciata da {@link WeatherService#getCoordinates(String)} quando il nome
 * di una città corrisponde a più luoghi geograficamente distanti tra loro.
 *
 * <p>Contiene la lista delle opzioni trovate (es. «Roma, Lazio, Italia» e «Roma, Texas,
 * USA») che il frontend presenta all'utente per la selezione manuale.
 *
 * <p>Estende {@link IOException} per essere intercettata negli stessi blocchi
 * {@code catch} che gestiscono i fallimenti delle chiamate HTTP, semplificando
 * la firma dei metodi che già dichiarano {@code throws IOException}.
 */
public class AmbiguousCityException extends IOException {

    /**
     * Opzioni città geograficamente distinte trovate da Nominatim.
     * Ogni mappa contiene almeno:
     * <ul>
     *   <li>{@code "displayName"} (String) — nome completo visualizzabile (es. «Roma, Lazio, Italia»)</li>
     *   <li>{@code "lat"} (Double) — latitudine</li>
     *   <li>{@code "lon"} (Double) — longitudine</li>
     * </ul>
     */
    private final List<Map<String, Object>> options;

    /**
     * Crea un'eccezione per città ambigua.
     *
     * @param message messaggio descrittivo (es. {@code "Città ambigua: Roma"})
     * @param options lista non nulla delle opzioni trovate
     */
    public AmbiguousCityException(String message, List<Map<String, Object>> options) {
        super(message);
        this.options = options;
    }

    /**
     * Restituisce le opzioni città tra cui l'utente deve scegliere.
     *
     * @return lista delle opzioni (displayName, lat, lon)
     */
    public List<Map<String, Object>> getOptions() {
        return options;
    }
}

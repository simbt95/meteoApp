package com.example.meteapp;

/*
 * ================================ CONCETTI CHIAVE PER PRINCIPIANTI ================================
 *
 * final class  — impedisce che questa classe venga estesa (cioè nessuna altra classe
 *               può fare "class X extends Utils"). È una buona pratica per le classi
 *               di utility che non devono essere modificate per ereditarietà.
 *
 * static       — un metodo o campo "static" appartiene alla CLASSE, non a un'istanza.
 *               Si chiama direttamente: Utils.celsiusToFahrenheit(100) senza creare
 *               un oggetto con "new Utils()".
 *
 * switch(code) — struttura di selezione multipla. Equivale a tanti if–else if concatenati,
 *               ma più leggibile quando i casi sono numerosi (come i codici WMO qui).
 * ===================================================================================================
 */

/**
 * Classe di utilità contenente metodi statici per conversioni di unità e
 * interpretazione dei codici WMO (World Meteorological Organization).
 *
 * <p>Questa classe non deve essere istanziata: tutti i metodi sono {@code static}.
 */
public final class Utils {

    /** Costruttore privato: impedisce l'istanziazione di questa classe di utility. */
    private Utils() { }

    // =========================================================================
    // Conversioni di unità
    // =========================================================================

    /**
     * Converte una temperatura da gradi Celsius a gradi Fahrenheit.
     * Formula: {@code (°C × 9/5) + 32}.
     *
     * @param celsius valore in gradi Celsius
     * @return valore equivalente in gradi Fahrenheit
     */
    public static double celsiusToFahrenheit(double celsius) {
        return (celsius * 9.0 / 5.0) + 32;
    }

    /**
     * Converte una velocità da chilometri orari (km/h) a nodi (knots).
     * Fattore esatto: {@code 1 nodo = 1.852 km/h → fattore = 0.539957…}
     *
     * @param kmh velocità in km/h
     * @return velocità equivalente in nodi
     */
    public static double kmhToKnots(double kmh) {
        return kmh * 0.539957;
    }

    // =========================================================================
    // Direzione del vento
    // =========================================================================

    /**
     * Converte i gradi della direzione del vento (0–360) nella corrispondente
     * sigla cardinale su 16 rose dei venti.
     *
     * <p>Esempi: {@code 0° → "N"}, {@code 90° → "E"}, {@code 270° → "W"},
     * {@code 315° → "NW"}, {@code 22.5° → "NNE"}.
     *
     * @param degrees direzione del vento in gradi meteorologici (0 = provenienza Nord)
     * @return sigla cardinale (es. {@code "N"}, {@code "NNE"}, {@code "SW"}, …)
     */
    public static String degreesToCardinal(double degrees) {
        String[] directions = {
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
        };
        int index = (int) Math.round(degrees / 22.5) % 16;
        return directions[index];
    }

    /**
     * Restituisce la direzione cardinale con il valore in gradi, utile per
     * tooltip e testi descrittivi nella UI.
     *
     * <p>Esempio: {@code getWindCompass(270.0) → "W (270°)"}.
     *
     * @param degrees direzione del vento in gradi (0–360)
     * @return stringa nel formato {@code "SIGLA (gradi°)"} (es. {@code "NW (315°)"})
     */
    public static String getWindCompass(double degrees) {
        return degreesToCardinal(degrees) + " (" + (int) Math.round(degrees) + "\u00b0)";
    }

    // =========================================================================
    // Codici WMO — descrizioni e icone
    // =========================================================================

    /**
     * Mappa un codice WMO alla descrizione meteorologica in italiano.
     *
     * <p>I codici seguono la tabella WMO 4677 utilizzata dall'API Open-Meteo.
     * Riferimento: <a href="https://open-meteo.com/en/docs">Open-Meteo Docs</a>.
     *
     * @param code codice WMO intero (es. {@code 0} = cielo sereno, {@code 95} = temporale)
     * @return descrizione in italiano; {@code "Condizioni sconosciute"} per codici non mappati
     */
    public static String getWeatherDescription(int code) {
        switch (code) {
            case 0:  return "Cielo sereno";
            case 1:  return "Prevalentemente sereno";
            case 2:  return "Parzialmente nuvoloso";
            case 3:  return "Nuvoloso";
            case 45: return "Nebbia";
            case 48: return "Nebbia con brina";
            case 51: return "Pioggerella leggera";
            case 53: return "Pioggerella";
            case 55: return "Pioggerella intensa";
            case 56: return "Pioggerella ghiacciata leggera";
            case 57: return "Pioggerella ghiacciata intensa";
            case 61: return "Pioggia leggera";
            case 63: return "Pioggia";
            case 65: return "Pioggia intensa";
            case 66: return "Pioggia ghiacciata leggera";
            case 67: return "Pioggia ghiacciata intensa";
            case 71: return "Neve leggera";
            case 73: return "Neve";
            case 75: return "Neve intensa";
            case 77: return "Granelli di neve";
            case 80: return "Rovesci leggeri";
            case 81: return "Rovesci";
            case 82: return "Rovesci intensi";
            case 85: return "Nevicate leggere";
            case 86: return "Nevicate intense";
            case 95: return "Temporale";
            case 96: return "Temporale con grandine leggera";
            case 99: return "Temporale con grandine intensa";
            default: return "Condizioni sconosciute";
        }
    }

    /**
     * Mappa un codice WMO all'emoji meteo corrispondente, scegliendo
     * automaticamente la variante diurna (sole) o notturna (luna) in base a {@code isDay}.
     *
     * <p>Le emoji sono standard Unicode e non richiedono alcuna risorsa esterna:
     * a differenza delle icone PNG di terze parti, non generano richieste HTTP,
     * non sono soggette a licenze di hotlinking e funzionano offline.
     *
     * @param code  codice WMO
     * @param isDay {@code true} = è giorno; {@code false} = è notte
     * @return emoji Unicode che rappresenta le condizioni meteo
     */
    public static String getWeatherIcon(int code, boolean isDay) {
        // Sereno / prevalentemente sereno
        if (code == 0 || code == 1)   return isDay ? "☀️" : "🌙";
        // Parzialmente nuvoloso
        if (code == 2)                return isDay ? "⛅" : "☁️";
        // Completamente nuvoloso
        if (code == 3)                return "☁️";
        // Nebbia e nebbia con brina
        if (code >= 45 && code <= 48) return "🌫️";
        // Pioggerella (leggera, moderata, intensa)
        if (code >= 51 && code <= 55) return "🌦️";
        // Pioggerella ghiacciata
        if (code == 56 || code == 57) return "🌨️";
        // Pioggia (leggera, moderata, intensa)
        if (code >= 61 && code <= 65) return "🌧️";
        // Pioggia ghiacciata
        if (code == 66 || code == 67) return "🌨️";
        // Neve, granelli di neve
        if (code >= 71 && code <= 77) return "❄️";
        // Rovesci di pioggia
        if (code >= 80 && code <= 82) return "🌦️";
        // Nevicate
        if (code >= 85 && code <= 86) return "🌨️";
        // Temporale con o senza grandine
        if (code >= 95)               return "⛈️";
        // Fallback generico
        return isDay ? "☀️" : "🌙";
    }

    /**
     * Overload retrocompatibile che assume sempre condizioni diurne.
     * Mantenuto per compatibilità con eventuali chiamate dirette nei test.
     *
     * @param code codice WMO
     * @return emoji diurna
     * @deprecated Usare {@link #getWeatherIcon(int, boolean)} indicando esplicitamente il momento.
     */
    @Deprecated
    public static String getWeatherIcon(int code) {
        return getWeatherIcon(code, true);
    }
}
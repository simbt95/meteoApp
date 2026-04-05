package com.example.meteapp;

/*
 * ================================ CONCETTI CHIAVE PER PRINCIPIANTI ================================
 *
 * POJO (Plain Old Java Object)  — una semplice classe Java con campi privati e metodi
 *               getter/setter pubblici. Non ha dipendenze da framework specifici.
 *               Rappresenta semplicemente "dati" senza logica di business.
 *
 * private      — il campo è accessibile SOLO dall'interno della classe.
 *               Gli altri devono usare getTemperature() / setTemperature() per leggerlo/scriverlo.
 *               Questo si chiama "incapsulamento" ed è un principio fondamentale di OOP.
 *
 * getter/setter — metodi pubblici che permettono di leggere (getXxx) o modificare (setXxx)
 *               un campo privato in modo controllato.
 * ===================================================================================================
 */

/**
 * Modello che rappresenta i dati meteorologici correnti di una località.
 *
 * <p>I valori di temperatura sono in gradi <strong>Celsius</strong> e quelli del
 * vento in <strong>km/h</strong>, così come restituiti dall'API Open-Meteo.
 * Le conversioni nelle unità richieste dall'utente (Fahrenheit, nodi) sono delegate a
 * {@link Utils}.
 *
 * <p><strong>Nota sul campo {@code humidity}:</strong> l'endpoint
 * {@code current_weather} di Open-Meteo non include l'umidità relativa; il campo è
 * presente per compatibilità futura ma vale sempre {@code 0.0}.
 */
public class WeatherData {

    /** Temperatura attuale in gradi Celsius. */
    private double temperature;

    /**
     * Umidità relativa in % (attualmente sempre 0.0 perché non fornita
     * dall'endpoint {@code current_weather} di Open-Meteo).
     */
    private double humidity;

    /** Velocità del vento in km/h. */
    private double windSpeed;

    /**
     * Direzione del vento in gradi meteorologici.
     * Convenzione: 0° = provenienza Nord, 90° = Est, 180° = Sud, 270° = Ovest.
     */
    private double windDirection;

    /**
     * Codice WMO (World Meteorological Organization) che descrive le condizioni
     * atmosferiche attuali. Vedere {@link Utils#getWeatherDescription(int)} per la
     * mappatura codice → descrizione.
     */
    private int weatherCode;

    /** Latitudine della località in gradi decimali (positivo = Nord). */
    private double latitude;

    /** Longitudine della località in gradi decimali (positivo = Est). */
    private double longitude;

    /**
     * Indica se è giorno ({@code true}) o notte ({@code false}) nella località.
     * Ottenuto dal campo {@code is_day} della risposta Open-Meteo.
     * Usato per scegliere le icone diurne (sole) o notturne (luna).
     */
    private boolean isDay = true;

    /**
     * Orario locale nella località nel formato {@code HH:MM}.
     * Estratto dal campo {@code time} della risposta Open-Meteo, che già
     * restituisce l'ora locale (non UTC). Esempio: {@code "14:30"}.
     */
    private String localTime = "";

    // -------------------------------------------------------------------------
    // Costruttori
    // -------------------------------------------------------------------------

    /**
     * Crea un oggetto {@code WeatherData} senza coordinate geografiche.
     * {@code latitude} e {@code longitude} vengono impostati a {@code 0.0}.
     *
     * @param temperature   temperatura in °C
     * @param humidity      umidità relativa in % (passare {@code 0.0} se non disponibile)
     * @param windSpeed     velocità del vento in km/h
     * @param windDirection direzione del vento in gradi (0–360)
     * @param weatherCode   codice WMO delle condizioni atmosferiche
     */
    public WeatherData(double temperature, double humidity, double windSpeed,
                       double windDirection, int weatherCode) {
        this.temperature   = temperature;
        this.humidity      = humidity;
        this.windSpeed     = windSpeed;
        this.windDirection = windDirection;
        this.weatherCode   = weatherCode;
    }

    /**
     * Crea un oggetto {@code WeatherData} con coordinate geografiche.
     *
     * @param temperature   temperatura in °C
     * @param humidity      umidità relativa in % (passare {@code 0.0} se non disponibile)
     * @param windSpeed     velocità del vento in km/h
     * @param windDirection direzione del vento in gradi (0–360)
     * @param weatherCode   codice WMO delle condizioni atmosferiche
     * @param latitude      latitudine in gradi decimali
     * @param longitude     longitudine in gradi decimali
     */
    public WeatherData(double temperature, double humidity, double windSpeed,
                       double windDirection, int weatherCode,
                       double latitude, double longitude) {
        this(temperature, humidity, windSpeed, windDirection, weatherCode);
        this.latitude  = latitude;
        this.longitude = longitude;
    }

    // -------------------------------------------------------------------------
    // Getter e Setter
    // -------------------------------------------------------------------------

    /** @return temperatura attuale in gradi Celsius */
    public double getTemperature() { return temperature; }

    /** @param temperature nuova temperatura in °C */
    public void setTemperature(double temperature) { this.temperature = temperature; }

    /** @return umidità relativa in % (0.0 se non disponibile) */
    public double getHumidity() { return humidity; }

    /** @param humidity nuova umidità relativa in % */
    public void setHumidity(double humidity) { this.humidity = humidity; }

    /** @return velocità del vento in km/h */
    public double getWindSpeed() { return windSpeed; }

    /** @param windSpeed nuova velocità del vento in km/h */
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }

    /** @return direzione del vento in gradi meteorologici (0–360) */
    public double getWindDirection() { return windDirection; }

    /** @param windDirection nuova direzione del vento in gradi */
    public void setWindDirection(double windDirection) { this.windDirection = windDirection; }

    /** @return codice WMO delle condizioni atmosferiche correnti */
    public int getWeatherCode() { return weatherCode; }

    /** @param weatherCode nuovo codice WMO */
    public void setWeatherCode(int weatherCode) { this.weatherCode = weatherCode; }

    /** @return latitudine della località in gradi decimali */
    public double getLatitude() { return latitude; }

    /** @param latitude nuova latitudine in gradi decimali */
    public void setLatitude(double latitude) { this.latitude = latitude; }

    /** @return longitudine della località in gradi decimali */
    public double getLongitude() { return longitude; }

    /** @param longitude nuova longitudine in gradi decimali */
    public void setLongitude(double longitude) { this.longitude = longitude; }

    /**
     * @return {@code true} se è giorno nella località, {@code false} se è notte.
     *         Usato per selezionare l'icona meteo corretta (sole vs luna).
     */
    public boolean isDay() { return isDay; }

    /** @param isDay {@code true} = giorno, {@code false} = notte */
    public void setDay(boolean isDay) { this.isDay = isDay; }

    /**
     * @return orario locale della località nel formato {@code HH:MM}
     *         (es. {@code "14:30"}), oppure stringa vuota se non disponibile.
     */
    public String getLocalTime() { return localTime; }

    /** @param localTime orario locale nel formato {@code HH:MM} */
    public void setLocalTime(String localTime) { this.localTime = localTime; }

    // -------------------------------------------------------------------------
    // Metodi Object
    // -------------------------------------------------------------------------

    /**
     * Rappresentazione testuale sintetica, utile per debug e logging.
     *
     * @return stringa nel formato
     *         {@code WeatherData{temp=20.5°C, wind=15.3km/h@270°, code=3, lat=41.9000, lon=12.5000}}
     */
    @Override
    public String toString() {
        return String.format(
            "WeatherData{temp=%.1f\u00b0C, wind=%.1fkm/h@%.0f\u00b0, code=%d, lat=%.4f, lon=%.4f, isDay=%b, time=%s}",
            temperature, windSpeed, windDirection, weatherCode, latitude, longitude, isDay, localTime);
    }
}
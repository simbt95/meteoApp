package com.example.meteapp;

import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WeatherServiceTest {

    private WeatherService weatherService;

    @BeforeEach
    void setUp() {
        weatherService = new WeatherService();
    }

    // =========================================================
    // getCoordinates — input validation (nessuna chiamata API)
    // =========================================================

    @Test
    void whenCityIsNull_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getCoordinates(null));
    }

    @Test
    void whenCityIsBlank_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getCoordinates("   "));
    }

    @Test
    void whenCityIsEmptyString_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getCoordinates(""));
    }

    // =========================================================
    // getCoordinates — chiamate API
    // =========================================================

    @Test
    void whenCityIsValid_thenCoordinatesReturned() throws IOException, InterruptedException {
        // Helsinki è una città univoca (non ambigua in Nominatim)
        double[] coords = weatherService.getCoordinates("Helsinki");
        assertNotNull(coords);
        assertEquals(2, coords.length);
        assertTrue(coords[0] > 0); // lat nord (>0)
        assertTrue(coords[1] > 0); // lon est (Helsinki ~24.9°E)
    }

    @Test
    void whenCityHasLeadingTrailingSpaces_thenCoordinatesReturned() throws IOException, InterruptedException {
        // Il trim() deve fare funzionare comunque la ricerca
        double[] coords = weatherService.getCoordinates("  Helsinki  ");
        assertNotNull(coords);
        assertEquals(2, coords.length);
    }

    @Test
    void whenCityIsUnknown_thenIOException() {
        assertThrows(IOException.class, () -> weatherService.getCoordinates("CityNotExists12345XYZ"));
    }

    @Test
    void whenAmbiguousCity_thenAmbiguousCityExceptionThrown() {
        // "Roma" restituisce cluster distinti (Italia + Texas) -> deve chiedere all'utente
        assertThrows(AmbiguousCityException.class, () -> weatherService.getCoordinates("Roma"));
    }

    @Test
    void whenAmbiguousCity_thenOptionsListNotEmpty() {
        AmbiguousCityException ex = assertThrows(
            AmbiguousCityException.class,
            () -> weatherService.getCoordinates("Roma")
        );
        List<Map<String, Object>> options = ex.getOptions();
        assertNotNull(options);
        assertFalse(options.isEmpty(), "Le opzioni della città ambigua non devono essere vuote");
    }

    @Test
    void whenAmbiguousCity_thenEachOptionHasRequiredFields() {
        AmbiguousCityException ex = assertThrows(
            AmbiguousCityException.class,
            () -> weatherService.getCoordinates("Roma")
        );
        for (Map<String, Object> option : ex.getOptions()) {
            assertTrue(option.containsKey("displayName"), "Opzione senza displayName");
            assertTrue(option.containsKey("lat"),         "Opzione senza lat");
            assertTrue(option.containsKey("lon"),         "Opzione senza lon");
            assertNotNull(option.get("displayName"));
        }
    }

    // =========================================================
    // getWeatherData(double, double) — coordinate dirette
    // =========================================================

    @Test
    void whenValidCoordinates_thenWeatherDataReturned() throws IOException, InterruptedException {
        // Coordinate di Helsinki (60.17°N, 24.94°E)
        WeatherData data = weatherService.getWeatherData(60.17, 24.94);
        assertNotNull(data);
        // La temperatura può essere qualsiasi valore reale, ma windSpeed >= 0
        assertTrue(data.getWindSpeed() >= 0);
        assertEquals(60.17, data.getLatitude(), 0.001);
        assertEquals(24.94, data.getLongitude(), 0.001);
    }

    // =========================================================
    // getWeatherData(String) — tramite nome città
    // =========================================================

    @Test
    void whenValidCity_thenWeatherDataReturned() throws IOException, InterruptedException {
        WeatherData data = weatherService.getWeatherData("Helsinki");
        assertNotNull(data);
        assertTrue(data.getWindSpeed() >= 0);
    }

    @Test
    void whenInvalidCity_thenWeatherDataThrowsIOException() {
        assertThrows(IOException.class, () -> weatherService.getWeatherData("CityNotExists12345XYZ"));
    }

    // =========================================================
    // getCityOptions
    // =========================================================

    @Test
    void whenCityOptionsNull_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getCityOptions(null));
    }

    @Test
    void whenCityOptionsBlank_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getCityOptions(""));
    }

    @Test
    void whenCityOptionsValidCity_thenListNotEmpty() throws IOException, InterruptedException {
        List<Map<String, Object>> options = weatherService.getCityOptions("Helsinki");
        assertNotNull(options);
        assertFalse(options.isEmpty());
    }

    @Test
    void whenCityOptionsUnknownCity_thenEmptyList() throws IOException, InterruptedException {
        List<Map<String, Object>> options = weatherService.getCityOptions("CityNotExists12345XYZ");
        assertNotNull(options);
        assertTrue(options.isEmpty());
    }
}
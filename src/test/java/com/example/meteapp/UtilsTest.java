package com.example.meteapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UtilsTest {

    // --- celsiusToFahrenheit ---

    @Test
    void celsiusToFahrenheit_freezingPoint() {
        assertEquals(32.0, Utils.celsiusToFahrenheit(0.0), 0.001);
    }

    @Test
    void celsiusToFahrenheit_boilingPoint() {
        assertEquals(212.0, Utils.celsiusToFahrenheit(100.0), 0.001);
    }

    @Test
    void celsiusToFahrenheit_negativeFortyIsIdentical() {
        // -40°C == -40°F: unico punto uguale nelle due scale
        assertEquals(-40.0, Utils.celsiusToFahrenheit(-40.0), 0.001);
    }

    @Test
    void celsiusToFahrenheit_bodyTemperature() {
        assertEquals(98.6, Utils.celsiusToFahrenheit(37.0), 0.01);
    }

    // --- kmhToKnots ---

    @Test
    void kmhToKnots_zero() {
        assertEquals(0.0, Utils.kmhToKnots(0.0), 0.0001);
    }

    @Test
    void kmhToKnots_oneKnot() {
        // 1 nodo = 1.852 km/h → 1.852 * 0.539957 ≈ 1.0
        assertEquals(1.0, Utils.kmhToKnots(1.852), 0.001);
    }

    @Test
    void kmhToKnots_standardValue() {
        assertEquals(53.9957, Utils.kmhToKnots(100.0), 0.001);
    }

    // --- degreesToCardinal ---

    @Test
    void degreesToCardinal_north_zero() {
        assertEquals("N", Utils.degreesToCardinal(0.0));
    }

    @Test
    void degreesToCardinal_north_360() {
        // 360° deve tornare a N come 0°
        assertEquals("N", Utils.degreesToCardinal(360.0));
    }

    @Test
    void degreesToCardinal_east() {
        assertEquals("E", Utils.degreesToCardinal(90.0));
    }

    @Test
    void degreesToCardinal_south() {
        assertEquals("S", Utils.degreesToCardinal(180.0));
    }

    @Test
    void degreesToCardinal_west() {
        assertEquals("W", Utils.degreesToCardinal(270.0));
    }

    @Test
    void degreesToCardinal_northNorthEast_boundary() {
        // 22.5° è esattamente il confine NNE
        assertEquals("NNE", Utils.degreesToCardinal(22.5));
    }

    @Test
    void degreesToCardinal_northWest() {
        assertEquals("NW", Utils.degreesToCardinal(315.0));
    }

    // --- getWeatherDescription ---

    @Test
    void getWeatherDescription_clearSky() {
        assertEquals("Cielo sereno", Utils.getWeatherDescription(0));
    }

    @Test
    void getWeatherDescription_overcast() {
        assertEquals("Nuvoloso", Utils.getWeatherDescription(3));
    }

    @Test
    void getWeatherDescription_fog() {
        assertEquals("Nebbia", Utils.getWeatherDescription(45));
    }

    @Test
    void getWeatherDescription_rain() {
        assertEquals("Pioggia", Utils.getWeatherDescription(63));
    }

    @Test
    void getWeatherDescription_snow() {
        assertEquals("Neve", Utils.getWeatherDescription(73));
    }

    @Test
    void getWeatherDescription_thunderstorm() {
        assertEquals("Temporale", Utils.getWeatherDescription(95));
    }

    @Test
    void getWeatherDescription_thunderstormWithHeavyHail() {
        assertEquals("Temporale con grandine intensa", Utils.getWeatherDescription(99));
    }

    @Test
    void getWeatherDescription_unknownCode_returnsDefault() {
        assertEquals("Condizioni sconosciute", Utils.getWeatherDescription(999));
    }

    @Test
    void getWeatherDescription_negativeCode_returnsDefault() {
        assertEquals("Condizioni sconosciute", Utils.getWeatherDescription(-1));
    }

    // --- getWeatherIcon ---

    @Test
    void getWeatherIcon_clearSky() {
        assertTrue(Utils.getWeatherIcon(0, true).contains("01d"));
    }

    @Test
    void getWeatherIcon_mostlyClear() {
        assertTrue(Utils.getWeatherIcon(1, true).contains("01d"));
    }

    @Test
    void getWeatherIcon_cloudy() {
        assertTrue(Utils.getWeatherIcon(2, true).contains("02d"));
    }

    @Test
    void getWeatherIcon_fog() {
        assertTrue(Utils.getWeatherIcon(45, true).contains("50d"));
    }

    @Test
    void getWeatherIcon_rain() {
        assertTrue(Utils.getWeatherIcon(63, true).contains("10d"));
    }

    @Test
    void getWeatherIcon_snow() {
        assertTrue(Utils.getWeatherIcon(75, true).contains("13d"));
    }

    @Test
    void getWeatherIcon_thunderstorm() {
        assertTrue(Utils.getWeatherIcon(95, true).contains("11d"));
    }

    @Test
    void getWeatherIcon_unknownCode_returnsDefault() {
        assertNotNull(Utils.getWeatherIcon(999, true));
        assertFalse(Utils.getWeatherIcon(999, true).isEmpty());
    }

    // --- getWindCompass ---

    @Test
    void getWindCompass_containsDirectionLabel() {
        String result = Utils.getWindCompass(0.0);
        assertTrue(result.contains("N"));
    }

    @Test
    void getWindCompass_containsCardinalAndDegrees() {
        // getWindCompass restituisce una stringa compatta tipo "E (90°)".
        // Verifichiamo che contenga la sigla cardinale e i gradi numerici.
        String result = Utils.getWindCompass(90.0);
        assertTrue(result.contains("E"),  "Deve contenere la sigla cardinale 'E'");
        assertTrue(result.contains("90"), "Deve contenere i gradi '90'");
    }

    @Test
    void getWindCompass_southDirection() {
        // getWindCompass(180) deve restituire qualcosa come "S (180°)"
        String result = Utils.getWindCompass(180.0);
        assertTrue(result.contains("S"),   "Deve contenere la sigla 'S'");
        assertTrue(result.contains("180"), "Deve contenere i gradi '180'");
    }

    @Test
    void getWindCompass_containsDegrees() {
        // getWindCompass(270) deve contenere "270" (i gradi interi, senza decimali)
        // Il formato è "W (270°)": il grado viene arrotondato a intero.
        String result = Utils.getWindCompass(270.0);
        assertTrue(result.contains("270"), "Deve contenere i gradi '270'");
    }
}

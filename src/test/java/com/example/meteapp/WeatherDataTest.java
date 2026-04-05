package com.example.meteapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WeatherDataTest {

    // --- Costruttore a 5 parametri ---

    @Test
    void constructor5params_setsAllFields() {
        WeatherData data = new WeatherData(20.5, 65.0, 15.3, 270.0, 3);
        assertEquals(20.5, data.getTemperature(), 0.001);
        assertEquals(65.0, data.getHumidity(), 0.001);
        assertEquals(15.3, data.getWindSpeed(), 0.001);
        assertEquals(270.0, data.getWindDirection(), 0.001);
        assertEquals(3, data.getWeatherCode());
    }

    @Test
    void constructor5params_latLonDefaultToZero() {
        WeatherData data = new WeatherData(20.5, 65.0, 15.3, 270.0, 3);
        assertEquals(0.0, data.getLatitude(), 0.0001);
        assertEquals(0.0, data.getLongitude(), 0.0001);
    }

    @Test
    void constructor5params_negativeTemperature() {
        WeatherData data = new WeatherData(-15.0, 80.0, 5.0, 0.0, 71);
        assertEquals(-15.0, data.getTemperature(), 0.001);
    }

    // --- Costruttore a 7 parametri ---

    @Test
    void constructor7params_setsAllFieldsIncludingCoords() {
        WeatherData data = new WeatherData(10.0, 50.0, 20.0, 90.0, 61, 41.9, 12.5);
        assertEquals(10.0, data.getTemperature(), 0.001);
        assertEquals(41.9, data.getLatitude(), 0.001);
        assertEquals(12.5, data.getLongitude(), 0.001);
    }

    @Test
    void constructor7params_negativeCoordinates() {
        // Coordinate nell'emisfero sud/ovest
        WeatherData data = new WeatherData(25.0, 70.0, 10.0, 180.0, 0, -33.9, -70.7);
        assertEquals(-33.9, data.getLatitude(), 0.001);
        assertEquals(-70.7, data.getLongitude(), 0.001);
    }

    // --- Setter ---

    @Test
    void setTemperature_updatesValue() {
        WeatherData data = new WeatherData(20.0, 50.0, 10.0, 0.0, 0);
        data.setTemperature(-5.0);
        assertEquals(-5.0, data.getTemperature(), 0.001);
    }

    @Test
    void setWindSpeed_updatesValue() {
        WeatherData data = new WeatherData(20.0, 50.0, 10.0, 0.0, 0);
        data.setWindSpeed(99.9);
        assertEquals(99.9, data.getWindSpeed(), 0.001);
    }

    @Test
    void setWindDirection_updatesValue() {
        WeatherData data = new WeatherData(20.0, 50.0, 10.0, 0.0, 0);
        data.setWindDirection(315.0);
        assertEquals(315.0, data.getWindDirection(), 0.001);
    }

    @Test
    void setWeatherCode_updatesValue() {
        WeatherData data = new WeatherData(20.0, 50.0, 10.0, 0.0, 0);
        data.setWeatherCode(95);
        assertEquals(95, data.getWeatherCode());
    }

    @Test
    void setLatLon_updateValues() {
        WeatherData data = new WeatherData(20.0, 50.0, 10.0, 0.0, 0);
        data.setLatitude(48.85);
        data.setLongitude(2.35);
        assertEquals(48.85, data.getLatitude(), 0.001);
        assertEquals(2.35, data.getLongitude(), 0.001);
    }
}

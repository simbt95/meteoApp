package com.example.meteapp;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

/**
 * Classe per eseguire tutti i test dell'app meteo.
 * Utilizza JUnit Platform Launcher per runnare i test programmaticamente.
 */
public class TestRunner {

    public static void main(String[] args) {
        // Crea una richiesta di discovery per tutti i test nella classe WeatherServiceTest
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(DiscoverySelectors.selectClass(WeatherServiceTest.class))
                .build();

        // Crea il launcher
        Launcher launcher = org.junit.platform.launcher.core.LauncherFactory.create();

        // Listener per raccogliere i risultati
        SummaryGeneratingListener listener = new SummaryGeneratingListener();

        // Esegui i test
        launcher.execute(request, listener);

        // Ottieni il summary
        TestExecutionSummary summary = listener.getSummary();

        // Stampa i risultati
        System.out.println("=== Risultati Test App Meteo ===");
        System.out.println("Test eseguiti: " + summary.getTestsFoundCount());
        System.out.println("Test riusciti: " + summary.getTestsSucceededCount());
        System.out.println("Test falliti: " + summary.getTestsFailedCount());
        System.out.println("Test saltati: " + summary.getTestsSkippedCount());

        if (summary.getTestsFailedCount() > 0) {
            System.out.println("\nTest falliti:");
            summary.getFailures().forEach(failure -> {
                System.out.println("- " + failure.getTestIdentifier().getDisplayName() + ": " + failure.getException().getMessage());
            });
        }

        System.out.println("\nTempo totale: " + summary.getTimeFinished() + " ms");
    }
}
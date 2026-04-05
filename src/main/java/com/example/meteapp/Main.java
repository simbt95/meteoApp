package com.example.meteapp;

/**
 * Classe di avvio alternativa, mantenuta per compatibilità con vecchie configurazioni.
 *
 * @deprecated Usare direttamente {@link Application} come classe principale.
 *             Questa classe esiste solo come alias e delega immediatamente a
 *             {@link Application#main(String[])}.
 */
@Deprecated(since = "1.0", forRemoval = false)
public class Main {

    /**
     * Avvia l'applicazione delegando ad {@link Application#main(String[])}.
     *
     * @param args argomenti della riga di comando
     * @deprecated Usare {@link Application#main(String[])} direttamente.
     */
    @Deprecated(since = "1.0")
    public static void main(String[] args) {
        Application.main(args);
    }
}
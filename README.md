# App Meteo Java

Un'applicazione web in Java che mostra le **condizioni meteorologiche correnti** di qualsiasi città nel mondo. Digiti il nome di una città, l'app contatta due servizi gratuiti su Internet (Nominatim e Open-Meteo), ottiene coordinate geografiche e dati meteo, e li mostra in una pagina web con stile.

---

## Indice

1. [Come funziona in breve](#come-funziona-in-breve)
2. [Prerequisiti](#prerequisiti)
3. [Come avviare l'applicazione](#come-avviare-lapplicazione)
4. [Come usare l'app su localhost:8080](#come-usare-lapp-su-localhost8080)
5. [Come fermare l'applicazione](#come-fermare-lapplicazione)
6. [API REST — documentazione completa](#api-rest--documentazione-completa)
7. [Errori e come vengono gestiti](#errori-e-come-vengono-gestiti)
8. [Struttura del progetto](#struttura-del-progetto)
9. [Descrizione di ogni file Java](#descrizione-di-ogni-file-java)
10. [API esterne utilizzate](#api-esterne-utilizzate)
11. [Come eseguire i test automatici](#come-eseguire-i-test-automatici)
12. [Domande frequenti](#domande-frequenti)

---

## Come funziona in breve

```
Browser (tu)  →  Spring Boot (porta 8080)  →  Nominatim (geocoding)
                                          →  Open-Meteo (dati meteo)
                                          ←  risposta JSON con temperatura, vento, ecc.
```

1. Inserisci il nome di una città nel modulo web.
2. Il browser invia una richiesta HTTP GET al server Java.
3. Il server chiede a **Nominatim** (OpenStreetMap) le coordinate geografiche (latitudine/longitudine).
4. Con quelle coordinate, chiede a **Open-Meteo** la temperatura, il vento e le condizioni attuali.
5. Il server risponde con un JSON; la pagina HTML visualizza i dati aggiornati senza ricaricarsi.

---

## Prerequisiti

Prima di avviare, assicurarsi di avere installato sul proprio computer:

| Strumento | Versione minima | Come verificare |
|-----------|----------------|-----------------|
| Java (JDK) | 21 | `java -version` |
| Apache Maven | 3.6 | `mvn -version` |
| Connessione Internet | — | Necessaria per contattare le API esterne |

> **Nota per Windows:** se il comando `mvn` non viene riconosciuto nel terminale, Maven non è configurato nel PATH di sistema. In tal caso, usare il percorso completo dell'eseguibile Maven (es. `C:\Program Files\Apache Maven\bin\mvn.cmd`) oppure seguire la [guida di installazione ufficiale](https://maven.apache.org/install.html) per aggiungerlo al PATH.

---

## Come avviare l'applicazione

### Metodo 1 — Avvio diretto con Maven (consigliato)

```powershell
# 1. Aprire un terminale (PowerShell, prompt dei comandi o terminale VS Code)
# 2. Navigare nella cartella del progetto
cd progetto-meteo-java

# 3. Avviare l'applicazione
mvn spring-boot:run
```

Quando si vedono queste righe nel terminale, l'app è pronta:

```
Tomcat started on port 8080 (http) with context path ''
Started Application in X.XXX seconds
```

### Metodo 2 — Build JAR ed esecuzione standalone

```powershell
# 1. Compilare e creare il file JAR eseguibile
mvn clean package -DskipTests

# 2. Avviare il JAR (funziona senza Maven installato)
java -jar target/meteapp-1.0-SNAPSHOT.jar
```

### Metodo 3 — Porta diversa (opzionale)

Per usare una porta diversa dalla 8080:

```powershell
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=9090"
```

---

## Come usare l'app su localhost:8080

### Interfaccia web (modo più semplice)

1. Aprire il browser (Chrome, Firefox, Edge, Safari…).
2. Andare all'indirizzo: **http://localhost:8080**
3. Verrà mostrata la pagina con il modulo di ricerca.
4. Digitare il nome di una città (es. `Milano`, `Londra`, `Tokyo`) e premere **Cerca**.
5. I dati meteo appaiono nella stessa pagina: temperatura, vento, descrizione, icona, ora locale e mappa.

#### Opzioni disponibili nell'interfaccia

| Opzione | Valori possibili | Default |
|---------|-----------------|---------|
| Unità temperatura | Celsius / Fahrenheit | Celsius |
| Unità vento | km/h / Nodi | km/h |

#### Cosa succede se la città è ambigua?

Se il nome inserito corrisponde a più luoghi geograficamente distanti (es. "Roma" → Roma Italia vs Roma Texas USA), l'app mostra un elenco di opzioni. Cliccare sulla città desiderata per ottenere il meteo corretto.

#### Esempi di città supportate (con traduzione automatica dall'italiano)

| Nome in italiano | Ricerca inviata a Nominatim |
|------------------|-----------------------------|
| Roma | Rome |
| Milano | Milan |
| Napoli | Naples |
| Venezia | Venice |
| Londra | London |
| Parigi | Paris |
| Berlino | Berlin |
| San Paolo | São Paulo |

---

## Come fermare l'applicazione

### Se avviata con `mvn spring-boot:run` nel terminale

Premere **Ctrl + C** nel terminale dove il server è in esecuzione.

### Se avviata in background (processo separato)

**Windows — PowerShell:**

```powershell
# Trova il processo Java sulla porta 8080
Get-Process | Where-Object { $_.ProcessName -eq "java" }

# Oppure forza la chiusura di tutti i processi Java
Stop-Process -Name java -Force
```

**Windows — Prompt dei comandi:**

```cmd
# Trova PID del processo sulla porta 8080
netstat -ano | findstr :8080

# Termina il processo (sostituire 12345 con il PID reale)
taskkill /PID 12345 /F
```

---

## API REST — documentazione completa

Il server espone tre endpoint HTTP sotto il prefisso `/api/weather`. Tutti restituiscono **JSON** (Content-Type: application/json).

---

### `GET /api/weather/{city}`

Restituisce i dati meteo correnti per una città specificata per nome.

**URL di esempio:**
```
http://localhost:8080/api/weather/Milano
http://localhost:8080/api/weather/Milano?tempUnit=fahrenheit&windUnit=knots
```

**Parametri:**

| Parametro | Tipo | Obbligatorio | Valori | Default | Descrizione |
|-----------|------|-------------|--------|---------|-------------|
| `{city}` | path | ✅ | testo | — | Nome della città (max 150 caratteri) |
| `tempUnit` | query | ❌ | `celsius`, `fahrenheit` | `celsius` | Unità temperatura |
| `windUnit` | query | ❌ | `kmh`, `knots` | `kmh` | Unità velocità vento |

**Risposta di successo (HTTP 200):**

```json
{
  "city": "Milano",
  "temperature": "18.3 °C",
  "windSpeed": "12.5 km/h",
  "windDirection": "NW",
  "windDegrees": 315.0,
  "windCompass": "NW (315°)",
  "description": "Parzialmente nuvoloso",
  "icon": "🌤️",
  "localTime": "14:30",
  "isDay": true,
  "mapUrl": "https://www.openstreetmap.org/export/embed.html?bbox=...&layer=mapnik&marker=45.464664,9.18854"
}
```

**Risposta se la città è ambigua (HTTP 200 con flag `ambiguous`):**

```json
{
  "ambiguous": true,
  "city": "Roma",
  "options": [
    {
      "displayName": "Roma, Lazio, Italia",
      "lat": 41.8933203,
      "lon": 12.4829321
    },
    {
      "displayName": "Roma, Williamson County, Texas, United States",
      "lat": 30.5218889,
      "lon": -97.5155556
    }
  ]
}
```

> Il frontend usa questa risposta per mostrare un menu di selezione. Una volta scelto, chiama `/api/weather/by-coords`.

---

### `GET /api/weather/by-coords`

Restituisce i dati meteo usando coordinate geografiche dirette (latitudine e longitudine), senza passare per il geocoding. Usato internamente dal frontend dopo la selezione città ambigua.

**URL di esempio:**
```
http://localhost:8080/api/weather/by-coords?lat=41.89&lon=12.48&displayName=Roma,%20Lazio,%20Italia
```

**Parametri:**

| Parametro | Tipo | Obbligatorio | Valori | Default | Descrizione |
|-----------|------|-------------|--------|---------|-------------|
| `lat` | query | ✅ | -90.0 … +90.0 | — | Latitudine in gradi decimali |
| `lon` | query | ✅ | -180.0 … +180.0 | — | Longitudine in gradi decimali |
| `displayName` | query | ❌ | testo | `""` | Nome da mostrare nella UI |
| `tempUnit` | query | ❌ | `celsius`, `fahrenheit` | `celsius` | Unità temperatura |
| `windUnit` | query | ❌ | `kmh`, `knots` | `kmh` | Unità vento |

**Risposta di successo (HTTP 200):** stessa struttura di `/api/weather/{city}`.

---

### `GET /api/weather/search/{city}`

Restituisce l'elenco grezzo delle corrispondenze Nominatim per una città, senza deduplica geografica. Utile per debug o funzionalità di autocomplete.

**URL di esempio:**
```
http://localhost:8080/api/weather/search/Firenze
```

**Risposta (HTTP 200):**

```json
{
  "city": "Firenze",
  "options": [
    {
      "displayName": "Firenze, Toscana, Italia",
      "lat": 43.7697266,
      "lon": 11.2555145,
      "class": "boundary",
      "type": "administrative"
    }
  ]
}
```

---

## Errori e come vengono gestiti

### Tabella riassuntiva codici HTTP

| Codice HTTP | Quando si verifica | Esempio corpo risposta |
|-------------|-------------------|----------------------|
| `200 OK` | Successo (anche per città ambigua) | `{ "city": "...", "temperature": "..." }` |
| `400 Bad Request` | Input non valido (nome troppo lungo, coordinate fuori range) | `{ "error": "Nome città troppo lungo (max 150 caratteri)" }` |
| `502 Bad Gateway` | Errore nella chiamata a Nominatim o Open-Meteo (rete, timeout, risposta malformata) | `{ "error": "Errore nel recupero dati: Città non trovata: XYZ" }` |

### Errori specifici e cause

#### "Nome città troppo lungo (max 150 caratteri)"
- **Causa:** Il nome inserito supera 150 caratteri.
- **Soluzione:** Usare un nome più breve.

#### "Coordinate non valide"
- **Causa:** Latitudine fuori da [-90, 90] o longitudine fuori da [-180, 180].
- **Soluzione:** Verificare i valori numerici delle coordinate.

#### "Città non trovata: XYZ"
- **Causa:** Nominatim non ha trovato nessun luogo con quel nome, oppure tutti i risultati sono stati filtrati (non sono insediamenti abitati).
- **Soluzione:** Verificare l'ortografia o provare con un nome alternativo.

#### "Errore nella richiesta meteo: HTTP 4xx/5xx"
- **Causa:** Open-Meteo ha risposto con un errore HTTP (es. parametri non validi, manutenzione).
- **Soluzione:** Riprovare tra qualche minuto.

#### "Risposta API meteo non valida: dati correnti non disponibili"
- **Causa:** Open-Meteo ha risposto con JSON privo del campo `current_weather`.
- **Soluzione:** Problema temporaneo lato API. Riprovare.

#### Timeout connessione (silenzioso, si manifesta come 502)
- **Causa:** Nominatim o Open-Meteo non rispondono entro 10 secondi (timeout configurato).
- **Soluzione:** Verificare la connessione Internet e riprovare.

### Come vengono loggati gli errori

L'applicazione usa **SLF4J + Logback** (inclusi in Spring Boot) per registrare tutte le operazioni nel terminale:

```
INFO  -- Risoluzione geocoding per: 'MILANO'
INFO  -- Città risolta: 'MILANO' → 'Milan' (lat=45.46..., lon=9.18...)
INFO  -- GET /api/weather/Milano (temp=celsius, wind=kmh)
WARN  -- Città non trovata: 'XYZ123'
ERROR -- Errore imprevisto per città 'XYZ': ... (seguito dallo stack trace)
```

I livelli di log: `INFO` = operazioni normali, `WARN` = città non trovata, `ERROR` = eccezione imprevista.

---

## Struttura del progetto

```
progetto-meteo-java/
├── pom.xml                          ← configurazione Maven (dipendenze, versione Java)
├── README.md                        ← questo file
├── src/
│   ├── main/
│   │   ├── java/com/example/meteapp/
│   │   │   ├── Application.java     ← punto di ingresso Spring Boot
│   │   │   ├── Main.java            ← alias deprecato (delega a Application)
│   │   │   ├── WeatherController.java ← gestisce le richieste HTTP (API REST)
│   │   │   ├── WeatherService.java  ← logica di business: geocoding + meteo
│   │   │   ├── WeatherData.java     ← modello dati (temperatura, vento, ecc.)
│   │   │   ├── Utils.java           ← funzioni di utilità: conversioni, codici WMO
│   │   │   └── AmbiguousCityException.java ← eccezione per città ambigua
│   │   └── resources/
│   │       ├── config.properties    ← configurazione (URL API Open-Meteo)
│   │       └── static/
│   │           └── index.html       ← interfaccia web (HTML + CSS + JavaScript)
│   └── test/
│       └── java/com/example/meteapp/
│           ├── UtilsTest.java       ← test per Utils (35 test)
│           ├── WeatherDataTest.java ← test per WeatherData (10 test)
│           ├── WeatherServiceTest.java ← test per WeatherService (16 test)
│           └── TestRunner.java      ← runner manuale (alternativo a Maven)
└── target/                          ← cartella generata dal build (ignorare)
```

---

## Descrizione di ogni file Java

### `Application.java` — Punto di partenza

Contiene il metodo `main()` da cui tutto ha inizio. L'annotazione `@SpringBootApplication` fa partire automaticamente il server web integrato (Tomcat) sulla porta 8080.

```
Avvia tutto il server → carica le configurazioni → espone gli endpoint HTTP
```

### `WeatherController.java` — Gestisce le richieste web

Questo è il "cancello" dell'applicazione. Ogni volta che il browser fa una richiesta a `/api/weather/...`, questo file decide come rispondere. Contiene i tre endpoint descritti nella sezione API.

**Responsabilità:**
- Validare l'input (nome troppo lungo, coordinate fuori range)
- Delegare il lavoro pesante a `WeatherService`
- Costruire la risposta JSON finale con le unità di misura richieste
- Gestire le eccezioni e restituire i codici HTTP appropriati

### `WeatherService.java` — Il cervello dell'applicazione

Contiene tutta la logica di business. Si divide in due macro-funzioni:

1. **Geocoding (da nome a coordinate):** interroga Nominatim, filtra i risultati per classe OSM (`place` e `boundary`), deuplica geograficamente i candidati (±1° ≈ 111 km), e gestisce l'ambiguità.

2. **Dati meteo:** interroga Open-Meteo con le coordinate, analizza il JSON di risposta e costruisce un oggetto `WeatherData`.

**Flusso di `resolveCity(String city)`:**
```
input "Roma"
  → normalizza a maiuscolo: "ROMA"
  → cerca in italianToEnglish → "Rome"
  → chiama Nominatim: "https://nominatim.openstreetmap.org/search?q=ROMA..."
  → filtra per class=place o class=boundary
  → raggruppa per prossimità (±1°)
  → se 1 cluster → ResolvedCity(lat, lon, "Roma")
  → se più cluster → AmbiguousCityException con la lista
```

### `WeatherData.java` — Contenitore dei dati meteo

Una semplice classe Java (POJO) che contiene i campi meteo restituiti da Open-Meteo:

| Campo | Tipo | Descrizione |
|-------|------|-------------|
| `temperature` | double | Temperatura in °C |
| `humidity` | double | Umidità % (sempre 0.0 — non fornita dall'endpoint usato) |
| `windSpeed` | double | Velocità vento in km/h |
| `windDirection` | double | Direzione vento in gradi (0°=Nord, 90°=Est, 180°=Sud, 270°=Ovest) |
| `weatherCode` | int | Codice WMO (vedi tabella sotto) |
| `latitude` | double | Latitudine della posizione |
| `longitude` | double | Longitudine della posizione |
| `isDay` | boolean | `true` = è giorno, `false` = è notte |
| `localTime` | String | Ora locale "HH:MM" |

### `Utils.java` — Funzioni di utilità

Classe con solo metodi statici (cioè si chiamano con `Utils.metodo()` senza creare un oggetto).

| Metodo | Cosa fa | Esempio |
|--------|---------|---------|
| `celsiusToFahrenheit(double)` | Converte °C in °F | `celsiusToFahrenheit(20)` → `68.0` |
| `kmhToKnots(double)` | Converte km/h in nodi | `kmhToKnots(18.52)` → `10.0` |
| `degreesToCardinal(double)` | Gradi → sigla cardinale (16 rose) | `degreesToCardinal(315)` → `"NW"` |
| `getWindCompass(double)` | Sigla + gradi in formato testo | `getWindCompass(315)` → `"NW (315°)"` |
| `getWeatherDescription(int)` | Codice WMO → descrizione italiana | `getWeatherDescription(0)` → `"Cielo sereno"` |
| `getWeatherIcon(int, boolean)` | Codice WMO + giorno/notte → emoji meteo | `getWeatherIcon(0, true)` → `"☀️"` |

**Tabella codici WMO principali:**

| Codice | Condizione |
|--------|-----------|
| 0 | Cielo sereno |
| 1 | Prevalentemente sereno |
| 2 | Parzialmente nuvoloso |
| 3 | Nuvoloso |
| 45, 48 | Nebbia |
| 51–55 | Pioggerella (leggera / moderata / intensa) |
| 61–65 | Pioggia (leggera / moderata / intensa) |
| 71–77 | Neve |
| 80–82 | Rovesci |
| 95 | Temporale |
| 96, 99 | Temporale con grandine |

### `AmbiguousCityException.java` — Eccezione per città ambigua

Un tipo di errore personalizzato (estende `IOException`) che viene "lanciato" quando il nome città corrisponde a più luoghi distanti. Contiene la lista delle opzioni che il frontend mostra all'utente.

---

## API esterne utilizzate

Entrambe le API sono **gratuite e non richiedono registrazione o API key**.

### Nominatim (OpenStreetMap) — Geocoding

- **Scopo:** Convertire un nome di città in coordinate geografiche (latitudine/longitudine).
- **URL:** `https://nominatim.openstreetmap.org/search?q={città}&format=json&limit=10`
- **Licenza:** ODbL (dati OpenStreetMap)
- **Limite di utilizzo:** Massimo 1 richiesta al secondo per IP. Per uso intensivo, considerare un'istanza privata.
- **Documentazione:** https://nominatim.org/release-docs/develop/api/Search/

**Esempio di risposta per "Roma":**
```json
[
  {
    "display_name": "Roma, Lazio, Italia",
    "lat": "41.8933203",
    "lon": "12.4829321",
    "class": "boundary",
    "type": "administrative"
  }
]
```

### Open-Meteo — Dati meteorologici

- **Scopo:** Ottenere temperatura, vento e condizioni attuali per una posizione GPS.
- **URL:** `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current_weather=true`
- **Licenza:** CC BY 4.0
- **Limite di utilizzo:** 10.000 richieste al giorno gratuite.
- **Documentazione:** https://open-meteo.com/en/docs

**Esempio di risposta:**
```json
{
  "current_weather": {
    "temperature": 18.3,
    "windspeed": 12.5,
    "winddirection": 315,
    "weathercode": 2,
    "is_day": 1,
    "time": "2024-04-04T14:00"
  }
}
```

> **Nota:** L'endpoint `current_weather` non include l'umidità relativa. Il campo `humidity` in `WeatherData` è sempre 0.0.

---

## Come eseguire i test automatici

Il progetto contiene **61 test automatici** divisi in tre classi:

```powershell
# Eseguire tutti i test
mvn clean test

# Eseguire solo una classe di test specifica
mvn test -Dtest=UtilsTest
mvn test -Dtest=WeatherDataTest
mvn test -Dtest=WeatherServiceTest
```

**Risultato atteso:**
```
Tests run: 35, Failures: 0, Errors: 0 -- UtilsTest
Tests run: 10, Failures: 0, Errors: 0 -- WeatherDataTest
Tests run: 16, Failures: 0, Errors: 0 -- WeatherServiceTest
Tests run: 61, Failures: 0, Errors: 0
BUILD SUCCESS
```

> **Attenzione:** `WeatherServiceTest` esegue chiamate HTTP reali a Nominatim e Open-Meteo. Richiede una connessione Internet attiva. Se le API esterne sono irraggiungibili, alcuni test potrebbero fallire.

### Descrizione dei test

| Classe | N. test | Cosa testa |
|--------|---------|-----------|
| `UtilsTest` | 35 | Conversioni Celsius/Fahrenheit, km/h/nodi, direzioni cardinali, codici WMO, URL icone |
| `WeatherDataTest` | 10 | Getter/setter di WeatherData, costruttori, valori di default |
| `WeatherServiceTest` | 16 | Geocoding reale (Nominatim), gestione ambiguità, città non trovate, dati meteo reali |

---

## Domande frequenti

**D: L'app non si avvia. Cosa fare?**
Verificare che Java 21+ e Maven siano installati (`java -version`, `mvn -version`). Verificare di essere nella cartella corretta del progetto prima di eseguire il comando.

**D: La porta 8080 è già in uso.**
Un'altra applicazione occupa la porta. Usare `--server.port=9090` per cambiare porta, oppure trovare e fermare il processo che usa la 8080.

**D: La città che cerco non viene trovata.**
Provare con il nome in inglese (es. "Florence" invece di "Firenze" se non è nella lista traduzioni). Verificare l'ortografia. Alcune città molto piccole potrebbero non essere nel database Nominatim.

**D: I dati meteo sembrano sbagliati.**
Open-Meteo usa modelli meteorologici globali. Per città molto piccole, i dati sono interpolati dalla stazione più vicina. L'umidità è sempre 0 perché l'endpoint `current_weather` non la fornisce.

**D: Come faccio a esporre l'app su Internet (non solo su localhost)?**
Configurare un servizio di hosting (es. Heroku, Railway, Azure) oppure esposizione con ngrok per test temporanei. Per produzione, limitare `@CrossOrigin` alle origini autorizzate.

**D: Posso aggiungere nuove traduzioni città italiano → inglese?**
Sì. In `WeatherService.java`, aggiungere una voce alla mappa `italianToEnglish`:
```java
Map.entry("TORINO", "Turin"),
Map.entry("GENOVA", "Genoa"),
// aggiungere qui...
```

---

## Licenza

Questo progetto è distribuito con licenza **CC BY-NC-SA 4.0** (Creative Commons Attribuzione — Non commerciale — Condividi allo stesso modo 4.0 Internazionale).

È possibile usare, modificare e condividere il progetto liberamente, purché si attribuisca la paternità, non lo si utilizzi per scopi commerciali e le opere derivate vengano distribuite con la stessa licenza.

Per i dettagli completi consultare il file [LICENSE](LICENSE).
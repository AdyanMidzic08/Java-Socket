# NWT HTTP-Server

Projekt im Fach NWT (Netzwerktechnik), 3. Klasse

Name: Adyan
Abgabedatum: 23.12.2026

## Worum geht es?

Ich habe einen HTTP-Server in Java geschrieben, der ein Verzeichnis als statische Webseite ausliefert. Er kann mehrere Anfragen gleichzeitig bearbeiten und schickt bei Fehlern den passenden Statuscode zurück.

Dafür verwende ich nur die Java-Standardbibliothek. Verbindungen nimmt der Server mit einem `ServerSocket` an, die Anfrage liest er Byte für Byte ein. Die Klassen für Anfrage und Antwort hatte ich schon für meinen HTTP-Client geschrieben und habe sie hier erweitert.

## Bauen und starten

Man braucht JDK 17 oder neuer und Apache Maven 3. Alle Befehle führt man im Hauptordner des Projekts aus.

```bash
mvn clean package
java -jar http/server/target/httpd.jar [port] [verzeichnis]
```

| Parameter | Bedeutung | Standardwert |
|-----------|-----------|--------------|
| `port` | Port, auf dem der Server wartet (1 bis 65535) | `8080` |
| `verzeichnis` | Wurzelverzeichnis der Webseite | `http/server/www` |

Beispiel mit eigenen Werten:

```bash
java -jar http/server/target/httpd.jar 9000 ./meine-seite
```

Ohne Parameter ist die Webseite danach unter `http://localhost:8080/` erreichbar. Bei einem ungültigen Port gibt der Server eine Fehlermeldung aus und beendet sich. Dasselbe passiert, wenn das Verzeichnis nicht existiert oder nicht lesbar ist.

## Projektstruktur

```text
.
├── pom.xml              Haupt-POM
├── http
│   ├── common           HttpMessage, HttpRequest, HttpResponse
│   ├── client           HttpClient (Download-Programm)
│   └── server           HttpServer
│       └── www          Test-Webseite (HTML, CSS, Bilder)
└── multicast
    └── client           ChatClient (andere Übung, noch in Arbeit)
```

| Klasse | Aufgabe |
|--------|---------|
| `HttpMessage` | Basisklasse. Sendet und empfängt Startzeile, Header und Body. |
| `HttpRequest` | Anfrage. `getMethod()` und `getPath()` lesen Methode und Pfad aus der Request-Line. |
| `HttpResponse` | Antwort mit Statuszeile, Headern und Body. |
| `HttpServer` | Nimmt Verbindungen an, sucht die Datei und erstellt die Antwort. |
| `HttpClient` | Lädt eine Datei über HTTP herunter. |

## Ablauf einer Anfrage

1. `ServerSocket.accept()` nimmt die Verbindung an und übergibt sie an den Thread-Pool.
2. Ein Thread liest Request-Line, Header und einen eventuellen Body ein. Ist die Anfrage ungültig, kommt `400`.
3. Ist die Methode nicht `GET`, kommt `405`.
4. Der Pfad wird an das Wurzelverzeichnis angehängt und normalisiert. Liegt das Ergebnis außerhalb, kommt `403`.
5. Zeigt der Pfad auf ein Verzeichnis, wird darin nach `index.html` gesucht.
6. Existiert die Datei nicht, kommt `404`. Sonst wird sie als `byte[]` gelesen und mit `200` gesendet.
7. Der Server schreibt Request-Line und Statuscode ins Log und schließt die Verbindung.

## Statuscodes

Bei einem Fehler schickt der Server eine kleine HTML-Seite mit dem Statuscode.

| Statuscode | Wann? |
|------------|-------|
| `200 OK` | Die Datei wurde gefunden und ausgeliefert. |
| `400 Bad Request` | Die Anfrage ist ungültig oder unvollständig, oder eine Zeile ist länger als 8192 Bytes. |
| `403 Forbidden` | Der Pfad führt aus dem Wurzelverzeichnis hinaus. |
| `404 Not Found` | Die Datei existiert nicht. |
| `405 Method Not Allowed` | Die Methode ist nicht `GET`. Die Antwort enthält den Header `Allow: GET`. |
| `500 Internal Server Error` | Beim Bearbeiten ist ein unerwarteter Fehler aufgetreten, z. B. weil die Datei nicht gelesen werden kann. |

## Content-Types

Der `Content-Type` richtet sich nach der Dateiendung. `Content-Length` ist immer die Länge des Bodys in Bytes.

| Endung | Content-Type |
|--------|--------------|
| `.html`, `.htm` | `text/html; charset=utf-8` |
| `.css` | `text/css; charset=utf-8` |
| `.js` | `application/javascript; charset=utf-8` |
| `.png` | `image/png` |
| `.jpg`, `.jpeg` | `image/jpeg` |
| alle anderen | `application/octet-stream` |

Zusätzlich kennt der Server `.json`, `.gif`, `.svg`, `.ico` und `.txt`.

## Schutz vor Path Traversal

Mit einem Pfad wie `/../../etc/passwd` könnte ein Client sonst Dateien lesen, die nicht zur Webseite gehören. Der Server löst deshalb mit `Path.normalize()` alle `..` auf und prüft, ob der Pfad noch mit dem Wurzelverzeichnis beginnt:

```java
Path file = documentRoot.resolve(request.getPath().substring(1)).normalize();
if (!file.startsWith(documentRoot)) {
    return error("403 Forbidden");
}
```

## Mehrere Anfragen gleichzeitig

Ein `ExecutorService` mit 50 Threads bearbeitet die Verbindungen. Sind alle Threads belegt, müssen weitere Verbindungen warten.

Browser öffnen manchmal Verbindungen auf Vorrat und senden dann nichts. So eine Verbindung würde einen Thread dauerhaft belegen, deshalb wartet der Server höchstens 10 Sekunden auf Daten. Sockets und Streams schließt er mit `try-with-resources`, auch bei einem Fehler.

## Tests

Die Test-Webseite in `http/server/www` besteht aus `index.html`, `style.css`, `logo.png`, `bild.jpg` und der Unterseite `projekte/index.html`. Geprüfte Fälle:

| Anfrage | Ergebnis |
|---------|----------|
| `GET /` | `200`, Seite mit Styling und Bildern |
| `GET /projekte/` | `200`, liefert `projekte/index.html` |
| `GET /gibtsnicht.html` | `404` |
| `GET /../pom.xml` | `403` |
| `POST /`, `PUT /`, `DELETE /` | `405` |
| ungültige Request-Line | `400` |
| Datei ohne Leserechte | `500` |
| 300 Anfragen, bis zu 100 gleichzeitig | alle vollständig beantwortet |

Den 403-Fall kann man nicht direkt im Browser testen: Browser kürzen `/../pom.xml` schon vor dem Senden zu `/pom.xml`, und dafür kommt `404`. Mit `curl` und der Option `--path-as-is` bleibt der Pfad unverändert:

```bash
curl -i --path-as-is http://localhost:8080/../pom.xml
```

## HTTP-Client

Mein HTTP-Client aus der vorigen Übung ist auch im Projekt. Er lädt eine Datei herunter und speichert sie:

```bash
java -jar http/client/target/wget.jar http://localhost:8080/bild.jpg download.jpg
```

## Einschränkungen

- Die Bonusaufgaben (HEAD, Directory Listing, Keep-Alive) habe ich nicht umgesetzt. Der Server schließt die Verbindung nach jeder Antwort.
- Kodierte Zeichen in der URL wie `%20` wandelt der Server nicht um. Dateinamen sollten daher keine Leerzeichen oder Umlaute enthalten.
- Der Server kann nur HTTP, kein HTTPS.

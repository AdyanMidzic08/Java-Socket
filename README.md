# NWT HTTP-Client

Projekt im Fach NWT (Netzwerktechnik), 3. Klasse

Name: Adyan
Abgabedatum: 19.11.2026

## Worum geht es?

In diesem Projekt habe ich einen einfachen HTTP/1.1-Client in Java geschrieben, der ähnlich wie das Programm `wget` funktioniert: Man gibt eine URL an, und der Client lädt die Datei herunter und speichert sie auf der Festplatte.

Dabei habe ich bewusst keine fertige HTTP-Bibliothek verwendet (zum Beispiel `java.net.http.HttpClient`). Der Client baut selbst eine TCP-Verbindung mit einem `java.net.Socket` auf, schreibt die HTTP-Anfrage Zeile für Zeile und liest die Antwort des Servers Byte für Byte wieder ein. So sieht man genau, wie das HTTP-Protokoll aufgebaut ist.

## Wie funktioniert HTTP?

Eine HTTP-Nachricht besteht aus drei Teilen:

1. **Startzeile**: bei einer Anfrage z. B. `GET /bild.jpg HTTP/1.1`, bei einer Antwort z. B. `HTTP/1.1 200 OK`
2. **Header**: Zusatzinformationen in der Form `Name: Wert`, z. B. `Host: example.com` oder `Content-Length: 5120`
3. **Body**: der eigentliche Inhalt, z. B. eine HTML-Seite oder ein Bild

Jede Zeile endet mit `CR LF` (die Bytes `0x0D 0x0A`). Eine leere Zeile trennt die Header vom Body.

Eine Anfrage, wie sie mein Client verschickt, sieht so aus:

```text
GET / HTTP/1.1
Host: 45.90.99.63:8080
User-Agent: Java HTTP Client
Accept: */*

```

## Ablauf im Programm

1. Die URL wird mit `URI.create()` in Host, Port und Pfad zerlegt. Ohne Port wird Port 80 verwendet.
2. Mit `new Socket(host, port)` wird eine TCP-Verbindung zum Server geöffnet.
3. Ein `HttpRequest` mit der `GET`-Zeile und den Headern wird erstellt und über den `OutputStream` des Sockets gesendet.
4. Die Antwort wird mit `HttpResponse.receiveResponse()` eingelesen:
   - Startzeile und Header werden Zeile für Zeile gelesen, bis eine leere Zeile kommt.
   - Aus dem Header `Content-Length` wird die Länge des Bodys gelesen.
   - Genau so viele Bytes werden danach als Body eingelesen.
5. Der Body wird als `byte[]` in die Zieldatei geschrieben.

Der Body wird absichtlich als Bytes und nicht als Text gespeichert. Würde man ihn in einen `String` umwandeln, wären Binärdateien wie JPEG-Bilder danach kaputt.

## Projektstruktur

Das Projekt ist ein Maven-Projekt mit drei Modulen:

```text
.
├── pom.xml                 Haupt-POM
└── http
    ├── common              gemeinsame Klassen (http-common)
    │   └── HttpMessage, HttpRequest, HttpResponse
    ├── client              das Kommandozeilenprogramm (http-client)
    │   └── HttpClient
    └── server              Webserver (http-server)
        ├── HttpServer
        └── www                 Webseite, die der Server ausliefert (HTML, CSS, JS)
```

| Klasse | Aufgabe |
|--------|---------|
| `HttpMessage` | Abstrakte Basisklasse. Sendet und empfängt Startzeile, Header und Body. Hier steckt die eigentliche Protokoll-Logik. |
| `HttpRequest` | HTTP-Anfrage, erbt von `HttpMessage`. `getMethod()` und `getPath()` lesen Methode und Pfad aus der Request-Line. |
| `HttpResponse` | HTTP-Antwort, erbt von `HttpMessage` |
| `HttpClient` | Hauptprogramm. Schickt eine `GET`-Anfrage an die URL und speichert den Body in einer Datei. |
| `HttpServer` | Webserver auf Port 8080. Liefert Dateien aus `http/server/www` aus. |

`HttpRequest` und `HttpResponse` liegen im Modul `common`, damit sie auch von anderen Projekten wiederverwendet werden können.

## Voraussetzungen

- JDK 17 oder neuer
- Apache Maven 3

## Bauen

Im Hauptordner des Projekts:

```bash
mvn clean package
```

Danach liegt das ausführbare JAR unter `http/client/target/wget.jar`.

## Benutzung

```bash
java -jar http/client/target/wget.jar <url> <zieldatei>
```

Beispiel, das ein JPEG-Bild herunterlädt:

```bash
java -jar http/client/target/wget.jar http://45.90.99.63:8080/ download.jpg
```

Der Body der Antwort wird in `<zieldatei>` gespeichert und zusätzlich in der Konsole ausgegeben.

## Server

```bash
java -jar http/server/target/httpd.jar [verzeichnis]
```

Ohne Angabe wird `http/server/www` ausgeliefert (vom Hauptordner aus starten). Danach im Browser `http://localhost:8080/` öffnen. Auf der Startseite gibt es einen Request-Tester, der die folgenden Fälle direkt vorführt.

| Anfrage | Antwort |
|---------|---------|
| `GET /style.css` | `200 OK`, Datei mit passendem `Content-Type` |
| `GET /docs/` (Verzeichnis) | `200 OK`, liefert automatisch `docs/index.html` aus (Directory Index) |
| `GET /gibtsnicht.html` | `404 Not Found` |
| `POST`, `PUT`, `DELETE`, … | `405 Method Not Allowed` mit Header `Allow: GET` |
| `GET /../README.md` | `403 Forbidden`, Dateien außerhalb des Verzeichnisses sind gesperrt |
| ungültige Request-Line | `400 Bad Request` |

Jede Verbindung läuft in einem eigenen Thread, damit eine offene Browser-Verbindung ohne Anfrage den Server nicht blockiert.

## Einschränkungen

- Nur HTTP, kein HTTPS (dafür bräuchte man eine TLS-Verschlüsselung).
- Weiterleitungen (Statuscode 301/302) werden nicht verfolgt.
- Die Antwort muss einen `Content-Length`-Header haben. `Transfer-Encoding: chunked` wird nicht unterstützt.
- Die URL braucht einen Pfad, mindestens `/`, sonst ist die Anfragezeile ungültig.

## Mögliche Erweiterungen

- HTTPS mit `SSLSocket` unterstützen
- Weiterleitungen automatisch verfolgen

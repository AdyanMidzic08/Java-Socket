package htl.nwt.http.server;

import htl.nwt.http.common.HttpRequest;
import htl.nwt.http.common.HttpResponse;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HttpServer {
    private static final Logger LOGGER = Logger.getLogger(HttpServer.class.getCanonicalName());
    private static final String SERVER_HEADER = "Server: My NWT Server";
    private static final int THREADS = 50;
    private static final int TIMEOUT_MS = 10_000;

    private static Path documentRoot;

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? parsePort(args[0]) : 8080;
        documentRoot = Path.of(args.length > 1 ? args[1] : "http/server/www").toAbsolutePath().normalize();
        if (port < 1 || port > 65535) {
            LOGGER.severe("Ungültiger Port: " + args[0] + " (erlaubt: 1 bis 65535). Aufruf: httpd.jar [port] [verzeichnis]");
            System.exit(1);
        }
        if (!Files.isDirectory(documentRoot) || !Files.isReadable(documentRoot)) {
            LOGGER.severe("Verzeichnis existiert nicht oder ist nicht lesbar: " + documentRoot);
            System.exit(1);
        }

        ExecutorService threadPool = Executors.newFixedThreadPool(THREADS);
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            LOGGER.info("Server läuft auf http://localhost:" + port + "/ (Verzeichnis: " + documentRoot + ")");
            while (true) {
                Socket socket = serverSocket.accept();
                threadPool.execute(() -> handle(socket));
            }
        } finally {
            threadPool.shutdown();
        }
    }

    private static int parsePort(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void handle(Socket socket) {
        try (socket;
             InputStream in = new BufferedInputStream(socket.getInputStream());
             OutputStream out = socket.getOutputStream()) {
            // Ohne Timeout könnten offene Verbindungen ohne Anfrage alle Threads im Pool belegen
            socket.setSoTimeout(TIMEOUT_MS);

            // Browser öffnen manchmal Verbindungen auf Vorrat und schließen sie ohne Anfrage
            in.mark(1);
            if (in.read() == -1) {
                return;
            }
            in.reset();

            HttpRequest request = new HttpRequest();
            HttpResponse response = process(request, in);
            LOGGER.info(Objects.requireNonNullElse(request.getRequestLine(), "(unlesbare Anfrage)") + " -> " + response.getResponseLine());
            response.sent(out);
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "Verbindung zum Client beendet", e);
        }
    }

    private static HttpResponse process(HttpRequest request, InputStream in) {
        try {
            request.receive(in);
        } catch (IOException | RuntimeException e) {
            return error("400 Bad Request");
        }

        try {
            return createResponse(request);
        } catch (IllegalArgumentException e) {
            return error("400 Bad Request");
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Fehler beim Bearbeiten der Anfrage", e);
            return error("500 Internal Server Error");
        }
    }

    private static HttpResponse createResponse(HttpRequest request) throws IOException {
        if (!request.getMethod().equals("GET")) {
            return error("405 Method Not Allowed", "Allow: GET");
        }

        if (!request.getPath().startsWith("/")) {
            return error("400 Bad Request");
        }

        Path file = documentRoot.resolve(request.getPath().substring(1)).normalize();
        // Schutz gegen "/../geheim.txt": Datei muss im Dokument-Verzeichnis liegen
        if (!file.startsWith(documentRoot)) {
            return error("403 Forbidden");
        }

        // Directory Index: bei einem Verzeichnis die index.html darin ausliefern
        if (Files.isDirectory(file)) {
            file = file.resolve("index.html");
        }

        if (!Files.isRegularFile(file)) {
            return error("404 Not Found");
        }

        return new HttpResponse("HTTP/1.1 200 OK", Files.readAllBytes(file),
                SERVER_HEADER, "Content-Type: " + contentType(file), "Connection: close");
    }

    private static HttpResponse error(String status, String... extraHeaders) {
        String[] headers = new String[extraHeaders.length + 3];
        headers[0] = SERVER_HEADER;
        headers[1] = "Content-Type: text/html; charset=utf-8";
        headers[2] = "Connection: close";
        System.arraycopy(extraHeaders, 0, headers, 3, extraHeaders.length);
        String html = "<!DOCTYPE html><html><head><title>" + status + "</title></head><body><h1>" + status + "</h1></body></html>";
        return new HttpResponse("HTTP/1.1 " + status, html.getBytes(StandardCharsets.UTF_8), headers);
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        String extension = name.substring(name.lastIndexOf('.') + 1);
        return switch (extension) {
            case "html", "htm" -> "text/html; charset=utf-8";
            case "css" -> "text/css; charset=utf-8";
            case "js" -> "application/javascript; charset=utf-8";
            case "json" -> "application/json";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "svg" -> "image/svg+xml";
            case "ico" -> "image/x-icon";
            case "txt" -> "text/plain; charset=utf-8";
            default -> "application/octet-stream";
        };
    }
}

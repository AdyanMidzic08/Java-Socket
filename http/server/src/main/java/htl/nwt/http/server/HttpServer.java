package htl.nwt.http.server;

import htl.nwt.http.common.HttpRequest;
import htl.nwt.http.common.HttpResponse;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class HttpServer {
    private static final String SERVER_HEADER = "Server: My NWT Server";

    private static Path documentRoot;

    public static void main(String[] args) throws IOException {
        documentRoot = Path.of(args.length > 0 ? args[0] : "http/server/www").toAbsolutePath().normalize();
        if (!Files.isDirectory(documentRoot)) {
            System.err.println("Verzeichnis nicht gefunden: " + documentRoot);
            System.exit(1);
        }

        int port = 8080;
        System.out.println("Server läuft auf http://localhost:" + port + "/ (Verzeichnis: " + documentRoot + ")");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket socket = serverSocket.accept();
                // Eigener Thread pro Verbindung, sonst blockiert eine offene Browser-Verbindung ohne Anfrage den ganzen Server
                new Thread(() -> handle(socket)).start();
            }
        }
    }

    private static void handle(Socket socket) {
        try (socket) {
            HttpRequest request = HttpRequest.receiveRequest(socket.getInputStream());
            System.out.println(request.getRequestLine());
            HttpResponse response;
            try {
                response = createResponse(request);
            } catch (IllegalArgumentException e) {
                response = error("400 Bad Request");
            }
            response.sent(socket.getOutputStream());
        } catch (IOException e) {
            // Verbindung wurde vom Client geschlossen, nichts zu tun
        }
    }

    private static HttpResponse createResponse(HttpRequest request) throws IOException {
        if (!request.getMethod().equals("GET")) {
            return error("405 Method Not Allowed", "Allow: GET");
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
        headers[1] = "Content-Type: text/plain; charset=utf-8";
        headers[2] = "Connection: close";
        System.arraycopy(extraHeaders, 0, headers, 3, extraHeaders.length);
        return new HttpResponse("HTTP/1.1 " + status, status.getBytes(StandardCharsets.UTF_8), headers);
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        String extension = name.substring(name.lastIndexOf('.') + 1);
        return switch (extension) {
            case "html", "htm" -> "text/html; charset=utf-8";
            case "css" -> "text/css; charset=utf-8";
            case "js" -> "text/javascript; charset=utf-8";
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

package htl.nwt.http.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class HttpRequest extends HttpMessage {

    public HttpRequest(String requestLine, String... headers) {
        this(requestLine,null,headers);
    }

    public HttpRequest(String requestLine, byte[] body,String... headers) {
        super(requestLine,body,headers);
    }

    public HttpRequest() {
    }

    public static HttpRequest receiveRequest(InputStream is) throws IOException {
        HttpRequest httpRequest = new HttpRequest();
        httpRequest.receive(is);
        return httpRequest;
    }

    public String getRequestLine() {
        return getLine();
    }

    // Request-Line: "<Methode> <Pfad> <Version>", z. B. "GET /index.html HTTP/1.1"
    private String getRequestLinePart(int index) {
        String[] parts = getLine().split(" ");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Ungültige Request-Line: " + getLine());
        }
        return parts[index];
    }

    public String getMethod() {
        return getRequestLinePart(0);
    }

    // Pfad ohne Query-String, z. B. "/index.html?x=1" -> "/index.html"
    public String getPath() {
        String target = getRequestLinePart(1);
        int query = target.indexOf('?');
        return query >= 0 ? target.substring(0, query) : target;
    }
}

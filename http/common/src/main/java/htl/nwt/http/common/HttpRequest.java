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
}

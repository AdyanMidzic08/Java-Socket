package htl.nwt.http.common;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class  HttpResponse extends HttpMessage {

    public HttpResponse(String responseLine, String... headers) {
        this(responseLine,null, headers);
    }

    public HttpResponse(String responseLine, byte[] body, String... headers) {
        super(responseLine,body,headers);
    }

    private HttpResponse() {
        super();
    }

    public static HttpResponse receiveResponse(InputStream is) throws IOException {
        HttpResponse httpResponse = new HttpResponse();
        httpResponse.receive(is);
        return httpResponse;
    }

    public String getResponseLine() {
        return getLine();
    }

}

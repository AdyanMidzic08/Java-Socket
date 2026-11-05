package htl.nwt.http.common;

import javax.sound.sampled.Line;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public abstract class HttpMessage {
    protected static final byte[] DELIMETER = {0x0d, 0x0a};

    protected String requestLine;
    protected String[] headers;
    protected byte[] body;

    protected HttpMessage(String responseLine, byte[] body, String[] headers) {
        this.requestLine = responseLine;
        this.headers = headers;
        this.body = body;
    }

    protected HttpMessage() {}

    protected String getLine() {
        return requestLine;
    }
    public String[] getHeaders() {
        return headers;
    }

    public String getBody() {
        return new String(body,StandardCharsets.UTF_8);
    }

    public void sent(OutputStream os) throws IOException {
        os.write(requestLine.getBytes(StandardCharsets.UTF_8));
        os.write(DELIMETER);

        for (String header : headers) {
            os.write(header.getBytes(StandardCharsets.UTF_8));
            os.write(DELIMETER);
        }

        if (body != null) {
            os.write(("Content-Length " + body.length).getBytes(StandardCharsets.UTF_8));
            os.write(DELIMETER);
        }

        os.write(DELIMETER);
        os.flush();
        if (body != null) {
            os.write(body);
        }
        os.flush();
    }

    private int getContentLength(String[] headers) {
        for (String header: headers) {
            if(header.toLowerCase().startsWith("content-length")) {
                return Integer.parseInt(header.substring(15).strip());
            }
        }
        return 0;
    }

    public void receive(InputStream in) throws IOException {
        requestLine = receiveLine(in);
        List<String> headerList = new ArrayList<>();
        String header;
        while (!(header = receiveLine(in)).isEmpty()) {
            headerList.add(header);
        }
        headers = headerList.toArray(new String[0]);

        int contentLength = getContentLength(headers);
        if(contentLength > 0) {
            body = readBody(in, contentLength);
        }
    }

    private byte[] readBody(InputStream in, int contentLength) throws IOException {
        byte[] data = new byte[contentLength];
        int totalRead = 0;
        while (totalRead < contentLength) {
            int bytesRead = in.read(data, totalRead, contentLength - totalRead);
            if (bytesRead == -1) {
                throw new IOException("Stream closed before reading full content length");
            }
            totalRead += bytesRead;
        }
        return data;
    }

    private String receiveLine(InputStream is) throws IOException {
        boolean crFound = false;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        byte[] buf = new byte[4096];
        int pos = 0;

        int b = is.read();
        while (b >= 0) {
            buf[pos] = (byte) b;

            if(b == 0xd) {
                crFound = true;
            } else if((crFound) && b == 0xa) {
                return requestLine = new String(buffer.toByteArray(),0, pos -1 , StandardCharsets.UTF_8);
            }
            buffer.write((byte) b);

            pos++;
            b = is.read();
        }
        throw new IOException("Invalid state when reading HTTP response");
        // is.read() ...
        // responseLine = ...
        // headers = ...
        // body = ...
    }
}

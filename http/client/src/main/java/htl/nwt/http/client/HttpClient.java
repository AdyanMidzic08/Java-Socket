package htl.nwt.http.client;

import htl.nwt.http.common.HttpRequest;
import htl.nwt.http.common.HttpResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

public class HttpClient {
    private static final Logger log =
            Logger.getLogger(HttpClient.class.getCanonicalName());
    public static void main(String[] args) throws IOException {
        if(args.length != 2) {
            log.severe("Invalid parameter... Usage...");
            System.exit(1);
        }

        String url = args[0];
        String fileName = args[1];

        log.info("Starting...");

        downloadResource(url,fileName);

        log.info("Exiting...");
    }

    private static void downloadResource(String url, String targetPath) {
        Socket socket = null;

        try {
            socket = new Socket("orf.at", 80);
            OutputStream os = socket.getOutputStream();

            HttpRequest request = new HttpRequest("GET / HTTP/1.1",
                    "Host: orf.at",
                    "User-Agent: Java HTTP Client",
                    "Accept: */*");
            request.sent(os);


            InputStream is = socket.getInputStream();
            HttpResponse response =  HttpResponse.receiveResponse(is);
            System.out.println(new String(response.getBody(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.severe(e.getMessage());
        }
    }
}


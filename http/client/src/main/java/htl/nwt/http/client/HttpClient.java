package htl.nwt.http.client;

import htl.nwt.http.common.HttpRequest;
import htl.nwt.http.common.HttpResponse;

import java.io.*;
import java.net.Socket;
import java.net.URI;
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

    private static void downloadResource(String url, String targetFile) throws IOException {

        File target =  new File(targetFile);
        OutputStream fileOut = new FileOutputStream(target);

        URI uri = URI.create(url);

        String authority = uri.getAuthority();
        int port = uri.getPort() != -1 ? uri.getPort() :
                ("https".equals(uri.getScheme()) ? 443 : 80);
        String path = uri.getPath();

        //TODO implement HTTPS handling...


        Socket socket = null;

        try {
            socket = new Socket(uri.getHost(), port);
            OutputStream os = socket.getOutputStream();

            HttpRequest request = new HttpRequest("GET " + path + " HTTP/1.1",
                    "Host: " + authority,
                    "User-Agent: Java HTTP Client",
                    "Accept: */*");
            request.sent(os);


            InputStream is = socket.getInputStream();
            HttpResponse response =  HttpResponse.receiveResponse(is);
            System.out.println(new String(response.getBody(), StandardCharsets.UTF_8));
            fileOut.write(response.getBody());

        } catch (IOException e) {
            log.severe(e.getMessage());
        }
    }
}
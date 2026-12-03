package htl.nwt.http.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class GenericServer {
    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(5000);
        while (true) {
            Socket socket = serverSocket.accept();
            // TODO handle socket connection
            // TODO handle(socket)
        }

    }
}

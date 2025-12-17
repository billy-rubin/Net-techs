package tcp_file_transfer;

import java.io.*;
import java.net.InetAddress;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Client {
    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java FileClient <file-path> <server-host> <port>");
            System.exit(1);
        }
        Path filePath = Paths.get(args[0]);
        String serverAddress = args[1];
        int serverPort = Integer.parseInt(args[2]);
        long fileSize = 0;
        String fileName = "";
        byte[] nameBytes = new byte[0];

        try {
            if (Files.exists(filePath)) {
                fileSize = Files.size(filePath);
                fileName = filePath.getFileName().toString();
                nameBytes = fileName.getBytes(StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        System.out.println(fileName);
        System.out.println(fileSize);


        try (Socket socket = new Socket(serverAddress, serverPort);
             DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
             DataInputStream dis = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             InputStream fis = Files.newInputStream(filePath)) {

            dos.writeInt(nameBytes.length);
            dos.write(nameBytes);
            dos.writeLong(fileSize);
            dos.flush();

            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                dos.write(buffer, 0, read);
            }
            dos.flush();

            int resp = dis.read();
            if (resp == 1) {
                System.out.println("Transfer succeeded.");
            } else {
                System.out.println("Transfer failed (server reported error).");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

    }
}

package router;

import java.io.*;
import java.net.Socket;

public class Client implements Runnable {

    static Socket socket;
    private String macAddress;
    private String ipAddress;

    public Client(String macAddress, String ipAddress) {
        this.macAddress = macAddress;
        this.ipAddress = ipAddress;
        try {
            socket = new Socket("localhost", 1234);
            System.out.println("Client connected to socket");

            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.println(macAddress + "|" + ipAddress);

            String initResponse = in.readLine();

            if (initResponse.startsWith("ERROR")) {
                System.out.println(initResponse);
                socket.close();
                return;
            }
            Thread.sleep(2000);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try (DataOutputStream oos = new DataOutputStream(socket.getOutputStream());
             DataInputStream ois = new DataInputStream(socket.getInputStream());
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {

            System.out.println("Client input/output streams initialized");

            Thread listener = new Thread(() -> {
                try {
                    String response;
                    while ((response = ois.readUTF()) != null) {
                        System.out.println("[INCOMING] " + response);
                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from router.");
                }
            });
            listener.start();

            while (true) {
                System.out.print("Enter command (example: ping 192.168.0.X): ");
                String command = console.readLine().trim();
                if (command.toLowerCase().startsWith("ping ")) {
                    String[] parts = command.split("\\s+");
                    if (parts.length == 2) {
                        String destinationIp = parts[1];
                        oos.writeUTF(destinationIp);
                    } else {
                        System.out.println("Invalid command format. Use: ping <IP>");
                    }
                } else {
                    System.out.println("Unknown command.");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
package DNS;

import java.io.*;
import java.net.*;

public class DnsClient {
    private static final int DNS_PORT = 5354;
    private static final int HTTP_PORT = 8080;
    private static String domainName;
    private static String dnsServerAddress = "255.255.255.255";

    public static void main(String[] args) {
        System.out.println("DNS Client start");
        if (args.length < 2) {
            System.out.println("Usage: java DnsClient <domain> <address>");
            return;
        }
        domainName = args[0];
        String ipAddress = args[1];

        discoverDnsServer();
        registerWithDns(domainName, ipAddress);

        try {
            startHttpServer(ipAddress);
        } catch (UnknownHostException e){
            e.printStackTrace();
        }

        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

    }

    private static void discoverDnsServer() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            String message = "DISCOVER_DNS";
            byte[] buffer = message.getBytes();
            DatagramPacket packet = new DatagramPacket(
                    buffer,
                    buffer.length,
                    InetAddress.getByName(dnsServerAddress),
                    DNS_PORT
            );
            socket.send(packet);

            byte[] responseBuffer = new byte[256];
            DatagramPacket responsePacket = new DatagramPacket(responseBuffer, responseBuffer.length);
            socket.receive(responsePacket);
            dnsServerAddress = new String(responsePacket.getData(), 0, responsePacket.getLength());
            System.out.println("DNS Server found at: " + dnsServerAddress);
        } catch (Exception e) {
            System.out.println("Could not discover DNS server, using default.");
        }
    }

    private static void registerWithDns(String domain, String ip) {
        try (DatagramSocket socket = new DatagramSocket()) {
            String message = "REGISTER " + domain + " " + ip;
            byte[] buffer = message.getBytes();
            DatagramPacket packet = new DatagramPacket(
                    buffer,
                    buffer.length,
                    InetAddress.getByName(dnsServerAddress),
                    DNS_PORT
            );
            socket.send(packet);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void startHttpServer(String ipAddress) throws UnknownHostException {
        InetAddress bindAddress = InetAddress.getByName("127.0.0.1");
        try (ServerSocket serverSocket = new ServerSocket(HTTP_PORT, 0, bindAddress)) {
            System.out.println("HTTP Server running on port " + HTTP_PORT);
            InetAddress serverAddress = serverSocket.getInetAddress();
            new Thread(() -> {
                try {
                    //Thread.sleep(5000);
                    while (!Thread.currentThread().isInterrupted()) {
                        Socket client = serverSocket.accept();
                        PrintWriter out = new PrintWriter(client.getOutputStream(), true);
                        out.println("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\n\r\n");
                        out.println("<html><body><h1>Welcome to " + domainName + "</h1></body></html>");
                        out.close();
                        client.close();
                        Thread.currentThread().interrupt();
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }).start();
            InetAddress serverIp = queryDns(domainName);
            if (serverIp != null) {
                sendHtmlPage(domainName, serverIp);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void sendHtmlPage(String targetDomain, InetAddress serverAddress) {
        try (Socket socket = new Socket("127.0.0.1", HTTP_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            System.out.println("Connected to server at " + serverAddress);
            // Отправляем корректный HTTP GET-запрос
            out.println("GET / HTTP/1.1");
            out.println("Host: " + targetDomain);
            out.println("Connection: close");  // Закрыть соединение после ответа
            out.println();  // Пустая строка - конец заголовков
            out.flush();

            System.out.println("HTTP request sent, waiting for response...");

            // Читаем ответ сервера
            String responseLine;
            while ((responseLine = in.readLine()) != null) {
                System.out.println(responseLine);
            }

        } catch (IOException e) {
            System.err.println("Error communicating with server: " + e.getMessage());
        }
    }

    private static InetAddress queryDns(String domain) {
        try (DatagramSocket socket = new DatagramSocket()) {
            String message = "QUERY " + domain;
            byte[] buffer = message.getBytes();
            DatagramPacket packet = new DatagramPacket(
                    buffer,
                    buffer.length,
                    InetAddress.getByName(dnsServerAddress),
                    DNS_PORT
            );
            socket.send(packet);

            byte[] responseBuffer = new byte[256];
            DatagramPacket responsePacket = new DatagramPacket(responseBuffer, responseBuffer.length);
            socket.receive(responsePacket);
            String response = new String(responsePacket.getData(), 0, responsePacket.getLength());
            System.out.println(responsePacket.getPort());
            InetAddress ipAddress = InetAddress.getByName(response);
            return ipAddress;
        } catch (Exception e) {
            System.out.println("DNS Query failed");
            return null;
        }
    }
}

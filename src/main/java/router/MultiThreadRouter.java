package router;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MultiThreadRouter {
    private static volatile Map<String, Socket> ipToClient = new ConcurrentHashMap<>();
    private static volatile Map<String, String> macToIp = new ConcurrentHashMap<>();
    static ExecutorService executeIt = Executors.newFixedThreadPool(2);

    public static void main(String[] args) {

        try (ServerSocket server = new ServerSocket(1234);
             BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.println("Router created, command console reader for listen to server commands");

            while (!server.isClosed()) {
                if (in.ready()) {
                    System.out.println("Main Server found any messages in channel, let's look at them.");

                    String serverCommand = in.readLine();
                    if (serverCommand.equalsIgnoreCase("quit")) {

                        System.out.println("Main Server initiate exiting...");
                        server.close();
                        break;
                    }
                }

                Socket client = server.accept();

                executeIt.execute(new MonoThreadClientHandler(client));
                System.out.print("Connection accepted.");
            }

            executeIt.shutdown();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static class MonoThreadClientHandler implements Runnable {
        public static Socket clientDialog;
        public MonoThreadClientHandler(Socket client) {
            MonoThreadClientHandler.clientDialog = client;
        }

        @Override
        public void run() {
            try {
                DataOutputStream out = new DataOutputStream(clientDialog.getOutputStream());
                DataInputStream in = new DataInputStream(clientDialog.getInputStream());

                System.out.println("DataInputStream created");

                System.out.println("DataOutputStream  created");

                String clientData = in.readLine();
                String[] parts = clientData.split("\\|");
                if (parts.length != 2) {
                    out.writeUTF("ERROR: Invalid client data format.");
                    clientDialog.close();
                    return;
                }
                String macAddress = parts[0].trim();
                String ipAddress = parts[1].trim();
                System.out.println(macAddress + " " + ipAddress);

                if (macToIp.containsKey(macAddress)) {
                    out.writeUTF("ERROR: MAC conflict detected: " + macAddress);
                    clientDialog.close();
                    return;
                }
                if (ipToClient.containsKey(ipAddress)) {
                    out.writeUTF("ERROR: IP conflict detected: " + ipAddress);
                    clientDialog.close();
                    return;
                }

                macToIp.put(macAddress, ipAddress);
                ipToClient.put(ipAddress, clientDialog);

                System.out.println("Client connected: IP=" + ipAddress + ", MAC=" + macAddress);
                out.writeUTF("REGISTERED");

                //wait();
                String input;
                while ((input = in.readUTF()) != null){
                    if (input.contains("EXIT")) {
                        System.out.println("Client disconnected: IP=" + ipAddress + ", MAC=" + macAddress);
                        ipToClient.remove(ipAddress);
                        macToIp.remove(macAddress);
                        clientDialog.close();
                        break;
                    }
                    handlePingRequest(ipAddress, input, out);
                }

                System.out.println("Closing connections & channels - DONE.");
            } catch (IOException e) {
                e.printStackTrace();
                if (clientDialog != null && !clientDialog.isClosed()) {
                    try { clientDialog.close(); } catch (IOException ignored) {}
                }
                ipToClient.values().remove(clientDialog);
                macToIp.values().removeIf(ip -> ipToClient.get(ip) == clientDialog);
                System.out.println("Client forcibly disconnected and removed from table.");

            }
        }
    }
    private static void handlePingRequest(String sourceIp, String destinationIp, DataOutputStream senderOut) throws IOException {
        Socket receiverSocket = ipToClient.get(destinationIp);

        if (receiverSocket != null) {
            DataOutputStream receiverOut = new DataOutputStream(receiverSocket.getOutputStream());
            if (!ipToClient.containsKey(destinationIp)) {
                System.out.println("No client with such ip address connected");
                receiverOut.writeUTF("Connection failed, try connect to another ip");
                return;
            }
            receiverOut.writeUTF("PING from " + sourceIp);
            System.out.println("Ping routed from " + sourceIp + " to " + destinationIp);
        } else {
            senderOut.writeUTF("ERROR: Destination IP " + destinationIp + " not found.");
        }
    }
}
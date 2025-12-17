package copies_in_net;

import java.io.IOException;
import java.net.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MulticastReceiver extends Thread {

    private final int port;
    private final String ipAddress;
    private MulticastSocket socket;
    private InetAddress groupAddr;
    private final byte[] buf = new byte[256];
    private final int sendInterval = 1000;

    private final ConcurrentHashMap<String, Long> clientDatum = new ConcurrentHashMap<>();

    public MulticastReceiver(String groupAddr, int port, String ipAddress) {
        this.port = port;
        this.ipAddress = ipAddress;
        try {
            this.groupAddr = InetAddress.getByName(groupAddr);
            socket = new MulticastSocket(port);

            if (this.groupAddr instanceof Inet6Address) {
                socket.joinGroup(new InetSocketAddress(this.groupAddr, port),
                        NetworkInterface.getByInetAddress(InetAddress.getLocalHost()));
            } else {
                socket.joinGroup(this.groupAddr);
            }

            System.out.println("MulticastReceiver [" + ipAddress + "] initialized: group " + groupAddr + " port " + port);

        } catch (IOException e) {
            System.out.println("Error occurred while creating socket: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        Thread listener = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    socket.receive(packet);
                    String received = new String(packet.getData(), 0, packet.getLength());

                    if (received.startsWith("heart is beating from")) {
                        String senderIp = received.replace("heart is beating from ", "").trim();
                        if (!senderIp.equals(ipAddress)) { // игнорируем свои же сообщения
                            clientDatum.put(senderIp, System.currentTimeMillis());
                            printClients();
                        }
                    }
                }
            } catch (IOException e) {
                if (!socket.isClosed()) {
                    e.printStackTrace();
                }
            }
        });
        listener.start();

        try {
            while (true) {
                String msg = "heart is beating from " + ipAddress;
                multicast(msg);
                Thread.sleep(sendInterval);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                socket.leaveGroup(groupAddr);
            } catch (IOException ignored) {
            }
            socket.close();
        }
    }

    private void multicast(String multicastMessage) {
        try {
            byte[] data = multicastMessage.getBytes();
            DatagramPacket packet = new DatagramPacket(data, data.length, groupAddr, port);
            socket.send(packet);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void printClients() {
        System.out.println("=== Copy [" + ipAddress + "] sees clients (" + clientDatum.size() + ") ===");
        for (Map.Entry<String, Long> entry : clientDatum.entrySet()) {
            System.out.println("IP: " + entry.getKey() + " (last seen " + (System.currentTimeMillis() - entry.getValue()) + " ms ago)");
        }
        System.out.println("========================================");
    }
}

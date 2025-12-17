package tcp_file_transfer;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.*;

public class Server {
    private static final int MAX_FILENAME_BYTES = 4096;
    private static final long MAX_FILE_SIZE = 1L << 40;
    private static final Path uploadsDir = Paths.get("uploads").toAbsolutePath().normalize();

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java FileServer <port>");
            System.exit(1);
        }

        int port;
        try {
            port = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            System.err.println("Port must be a number");
            return;
        }

        try {
            Files.createDirectories(uploadsDir);
        } catch (IOException e) {
            System.err.println("Error occurred while creating uploads dir: " + e.getMessage());
            return;
        }

        int clientCounter = 0;

        try (ExecutorService pool = Executors.newCachedThreadPool();
             ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port + ", uploads dir: " + uploadsDir);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                long id = clientCounter++;
                pool.execute(new ClientHandler(clientSocket, id));
            }
        } catch (IOException e) {
            System.err.println("Server error " + e.getMessage());
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final long clientId;
        private final ClientData data;

        ClientHandler(Socket socket,  long clientId) {
            this.socket = socket;
            this.clientId = clientId;
            this.data = new ClientData(3); // отчёт каждые 3 секунды
        }

        @Override
        public void run() {
            String clientAddr = socket.getRemoteSocketAddress().toString();
            System.out.println("Client " + clientId + " connected: " + clientAddr);

            try (Socket s = this.socket;
                 DataInputStream inputStream = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                 DataOutputStream outputStream = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()))) {

                int nameLen = inputStream.readInt();
                if (nameLen <= 0 || nameLen > MAX_FILENAME_BYTES)
                    throw new IOException("Invalid filename length: " + nameLen);

                byte[] nameBytes = new byte[nameLen];
                inputStream.readFully(nameBytes);
                String rawName = new String(nameBytes, StandardCharsets.UTF_8);

                long fileSize = inputStream.readLong();
                if (fileSize < 0 || fileSize > MAX_FILE_SIZE)
                    throw new IOException("Invalid file size: " + fileSize);

                data.setFilename(rawName);
                data.setFileSize(fileSize);

                Path safeName = Paths.get(rawName).getFileName();
                if (safeName == null || safeName.toString().trim().isEmpty())
                    safeName = Paths.get("file_" + clientId);
                Path target = Server.uploadsDir.resolve(safeName).normalize();

                ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
                scheduler.scheduleAtFixedRate(() -> {
                    System.out.printf("Client %d [%s] — instant: %s/s, avg: %s/s, received: %d/%d bytes%n",
                            clientId,
                            clientAddr,
                            convertSpeed(data.getInstantSpeed()),
                            convertSpeed(data.getAverageSpeed()),
                            data.getBytesReceived(),
                            data.getFileSize());
                    data.snapshotPeriod();
                }, data.getPeriod(), data.getPeriod(), TimeUnit.SECONDS);

                boolean success = false;
                try (OutputStream fileOutputStream = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                    byte[] buffer = new byte[64 * 1024];
                    long remaining = fileSize;
                    while (remaining > 0) {
                        int toRead = (int) Math.min(buffer.length, remaining);
                        int r = inputStream.read(buffer, 0, toRead);
                        if (r == -1)
                            throw new EOFException("Data stream reached EOF too early");
                        fileOutputStream.write(buffer, 0, r);
                        data.updateBytesReceived(r);
                        remaining -= r;
                    }
                    fileOutputStream.flush();
                    success = (data.getBytesReceived() >= fileSize);
                } finally {
                    scheduler.shutdownNow();
                    System.out.printf("Client %d FINAL — avg: %s/s, total: %d bytes%n",
                            clientId,
                            convertSpeed(data.getAverageSpeed()),
                            data.getBytesReceived());
                }

                outputStream.writeByte(success ? 1 : 0);
                outputStream.flush();
                System.out.println(success
                        ? "Client " + clientId + ": file saved (" + target + ")"
                        : "Client " + clientId + ": broadcast error");

            } catch (IOException e) {
                System.err.println("Client " + clientId + " error: " + e.getMessage());
            }
        }

        private static String convertSpeed(double bytesPerSec) {
            final double KB = 1024.0;
            final double MB = KB * 1024.0;
            final double GB = MB * 1024.0;
            if (bytesPerSec >= GB)
                return String.format("%.2f GB", bytesPerSec / GB);
            if (bytesPerSec >= MB)
                return String.format("%.2f MB", bytesPerSec / MB);
            if (bytesPerSec >= KB)
                return String.format("%.2f KB", bytesPerSec / KB);
            return String.format("%.0f B", bytesPerSec);
        }
    }
}

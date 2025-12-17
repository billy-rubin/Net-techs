package tcp_file_transfer;

import java.util.concurrent.atomic.AtomicLong;

public class ClientData {
    private volatile long fileSize;
    private volatile String filename;
    private final long timeConnected;
    private final long period;
    private final AtomicLong bytesReceived;
    private final AtomicLong bytesReceivedLastPeriod;

    public ClientData(long periodSeconds) {
        this.timeConnected = System.nanoTime();
        this.period = periodSeconds;
        this.bytesReceived = new AtomicLong(0);
        this.bytesReceivedLastPeriod = new AtomicLong(0);
    }

    public long getTimeConnected() {
        return timeConnected;
    }

    public long getPeriod() {
        return period;
    }

    public long getBytesReceived() {
        return bytesReceived.get();
    }

    public long getBytesReceivedLastPeriod() {
        return bytesReceivedLastPeriod.get();
    }

    public void updateBytesReceived(long delta) {
        bytesReceived.addAndGet(delta);
    }

    public void snapshotPeriod() {
        bytesReceivedLastPeriod.set(bytesReceived.get());
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public double getAverageSpeed() {
        double elapsed = Math.max(1e-9, (System.nanoTime() - timeConnected) / 1e9);
        return bytesReceived.get() / elapsed;
    }

    public double getInstantSpeed() {
        double interval = Math.max(1e-9, period);
        long diff = bytesReceived.get() - bytesReceivedLastPeriod.get();
        return diff / interval;
    }
}

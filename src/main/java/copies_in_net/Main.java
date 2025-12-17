package copies_in_net;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        String group = "230.0.0.1";
        int port = 50000;

        ExecutorService pool = Executors.newFixedThreadPool(3);

        for (int i = 0; i < 3; i++) {
            pool.submit(new MulticastReceiver(group, port, "192.168.0.10" + i));
        }
    }
}

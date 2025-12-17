package router;

import java.io.IOException;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws IOException, InterruptedException {
        int N;
        Scanner scanner = new Scanner(System.in);
        System.out.println("Enter number of clients");
        N = scanner.nextInt();

        ExecutorService exec = Executors.newFixedThreadPool(N);
        int j = 0;

        while (j < N) {
            j++;
            String macAd = "00:" + j + "A:2B:3C:4D:5E";
            String ipAd = "192.168.0." + j;
            exec.execute(new Client(macAd, ipAd));
            Thread.sleep(10);
            System.out.println("Client " + j + "has been initialized");
        }

        exec.shutdown();
    }
}
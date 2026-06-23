package io.adana.infinite.framework.common.utils;

import java.util.concurrent.Exchanger;
import java.util.concurrent.Semaphore;

/**
 * @author ywb
 * @description:
 * @date 2026-03-20 14:37
 * @version 1.0
 */
public class CurrencuryTest {
    public static void main(String[] args) throws InterruptedException {
        final Exchanger<String> exchanger = new Exchanger<>();
        Semaphore semaphore = new Semaphore(5);
        for (int i = 1; i <= 10; i++) {
            String name = "Thread-" + i;
            new Thread(
                            () -> {
                                try {
                                    semaphore.acquire();
                                    String current = name + " acquired the semaphore";
                                    String next = exchanger.exchange(current);
                                    System.out.println(
                                            Thread.currentThread().getName()
                                                    + " exchanged: "
                                                    + next);
                                    Thread.sleep(200);
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                } finally {
                                    semaphore.release();
                                    System.out.println(name + " released the semaphore");
                                }
                            },
                            name)
                    .start();
        }
        Thread.sleep(5000);
        System.out.println("thread main end...");
    }
}

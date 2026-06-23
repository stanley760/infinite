package io.adana.infinite.framework.common.utils;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.Test;

/**
 * @author stanley
 * @description:
 * @date 2026-04-09 8:37
 * @version 1.0
 */
public class MultiThreadTest {

    private static int count = 0;

    private static final Object object = new Object();

    private static int cnt = 1;

    private static final ReentrantLock lock = new ReentrantLock();

    private static final Condition c1 = lock.newCondition();
    private static final Condition c2 = lock.newCondition();
    private static final Condition c3 = lock.newCondition();

    @Test
    public void testDoubleThreadPrint() throws InterruptedException {
        Thread t1 = new Thread(new PrintNumber(), "oddThread");
        Thread t2 = new Thread(new PrintNumber(), "evenThread");

        t1.start();
        t2.start();

        // 等待 t1 和 t2 执行完毕，测试方法才会结束
        t1.join();
        t2.join();
    }

    static class PrintNumber implements Runnable {

        @Override
        public void run() {
            synchronized (object) {
                while (count <= 100) {
                    System.out.println(Thread.currentThread().getName() + "println：" + count++);
                    object.notify();
                    if (count <= 100) {
                        try {
                            object.wait();
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
    }

    @Test
    public void testThreeTimePrintln() throws InterruptedException {
        Thread t1 = new Thread(new PrintThreeTimesNumber(1, c1, c2, "Thread-3n+1"), "Thread-3n+1");
        Thread t2 = new Thread(new PrintThreeTimesNumber(2, c2, c3, "Thread-3n+2"), "Thread-3n+2");
        Thread t3 = new Thread(new PrintThreeTimesNumber(0, c3, c1, "Thread-3n"), "Thread-3n");
        t1.start();
        t2.start();
        t3.start();

        t1.join();
        t2.join();
        t3.join();
    }

    /**
     * thread 1: println the number of 3 times thread 2: println the number of 3 times and add one;
     * thread 3: println the number of 3 times and add two;
     */
    static class PrintThreeTimesNumber implements Runnable {

        private final int remainder; // 该线程负责打印的余数 (0, 1, 2)
        private final Condition currentCondition; // 自己等待的条件
        private final Condition nextCondition;
        private final String threadName;

        public PrintThreeTimesNumber(
                int remainder,
                Condition currentCondition,
                Condition nextCondition,
                String threadName) {
            this.remainder = remainder;
            this.currentCondition = currentCondition;
            this.nextCondition = nextCondition;
            this.threadName = threadName;
        }

        @Override
        public void run() {
            lock.lock();
            try {
                while (cnt <= 100) {
                    if (cnt % 3 != remainder) {
                        if (cnt > 100) break;

                        try {
                            currentCondition.await(); // 没轮到我，等待
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    } else {
                        System.out.println(threadName + " println: " + cnt++);
                        if (cnt <= 100) {
                            nextCondition.signal();
                        }
                    }
                }
                c1.signal();
                c2.signal();
                c3.signal();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                lock.unlock();
            }
        }
    }

    @Test
    public void testThreeThreadPrintOrder() throws InterruptedException {
        MultiThreadTest test = new MultiThreadTest();
        Thread a = new Thread(() -> test.print(1), "thread-A");
        Thread b = new Thread(() -> test.print(2), "thread-B");
        Thread c = new Thread(() -> test.print(3), "thread-C");

        a.start();
        b.start();
        c.start();

        a.join();
        b.join();
        c.join();
    }

    private void print(int numb) {
        for (int i = 0; i < 10; i++) {
            synchronized (object) {
                while (count % 3 != numb - 1) {
                    try {
                        object.wait();
                    } catch (InterruptedException ex) {
                        ex.printStackTrace();
                    }
                }
                if (count < 30) {
                    System.out.println(Thread.currentThread().getName() + "打印" + numb);
                    count++;
                    object.notifyAll();
                }
            }
        }
    }
}

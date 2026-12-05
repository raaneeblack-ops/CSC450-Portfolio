/*
 * CSC450 - Programming III
 * Portfolio Project, Part 2: Java concurrency counters
 *
 * Thread 1 counts up from 0 to 20. When it reaches 20, it signals
 * Thread 2, which then counts down from 20 to 0.
 */

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public final class ConcurrencyCounter {

    private static final int MIN_COUNT = 0;
    private static final int MAX_COUNT = 20;

    // lock guards counter, upDone and console output
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition upFinished = lock.newCondition();
    private int counter = MIN_COUNT;
    private boolean upDone = false;

    // Thread 1: count up, then signal Thread 2
    private void countUp(String name) {
        for (int i = MIN_COUNT; i <= MAX_COUNT; i++) {
            lock.lock();
            try {
                counter = i;
                System.out.println(name + ": " + counter);
            } finally {
                lock.unlock(); // released even if an exception is thrown
            }
        }

        lock.lock();
        try {
            upDone = true;
            upFinished.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // Thread 2: wait for the signal, then count down
    private void countDown(String name) {
        lock.lock();
        try {
            while (!upDone) {       // loop protects against spurious wake-ups
                upFinished.await(); // releases the lock while waiting
            }
            for (int i = MAX_COUNT; i >= MIN_COUNT; i--) {
                counter = i;
                System.out.println(name + ": " + counter);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // preserve the interrupt status
            System.err.println(name + " was interrupted before counting down.");
        } finally {
            lock.unlock();
        }
    }

    private int currentCount() {
        lock.lock();
        try {
            return counter;
        } finally {
            lock.unlock();
        }
    }

    public static void main(String[] args) {
        ConcurrencyCounter app = new ConcurrencyCounter();

        Thread t1 = new Thread(() -> app.countUp("Thread 1 (up)"));
        Thread t2 = new Thread(() -> app.countDown("Thread 2 (down)"));

        long start = System.nanoTime(); // begin timing

        t2.start(); // started first on purpose: it must still wait for Thread 1
        t1.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Main thread was interrupted.");
            return;
        }

        double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("Done. Final counter = " + app.currentCount());
        System.out.printf("Elapsed time: %.3f ms%n", elapsedMs);
    }
}

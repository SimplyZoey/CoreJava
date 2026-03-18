package com.example.juc;

import java.util.concurrent.*;
import java.util.Random;

/**
 * JUC 并发工具类演示类
 * <p>
 * 演示内容：
 * 1. CountDownLatch (闭锁): 一个线程等待其他线程完成操作。
 * 2. CyclicBarrier (栅栏): 一组线程互相等待，直到到达一个公共屏障点。
 * 3. Semaphore (信号量): 控制同时访问特定资源的线程数量。
 * </p>
 */
public class JucToolsDemo {

    private static final Random random = new Random();

    public static void main(String[] args) {
        // 依次运行演示
        runCountDownLatchDemo();
        sleep(1000); // 间隔
        runCyclicBarrierDemo();
        sleep(1000); // 间隔
        runSemaphoreDemo();
    }

    /**
     * 演示 CountDownLatch 使用场景：主线程等待多个子线程完成任务
     * 场景：系统启动时，需要加载多个配置项，全部加载完毕后系统才算启动完成。
     */
    private static void runCountDownLatchDemo() {
        System.out.println("\n========== CountDownLatch Demo Start ==========");
        int threadCount = 3;
        // 创建一个计数器，初始值为 3
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 1; i <= threadCount; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    System.out.println(Thread.currentThread().getName() + " is loading config " + taskId + "...");
                    // 模拟耗时操作
                    sleep(random.nextInt(1000) + 500);
                    System.out.println(Thread.currentThread().getName() + " finished loading config " + taskId);
                } finally {
                    // 计数减一，放在 finally 中确保异常时也能减少计数，避免主线程死锁
                    latch.countDown();
                }
            });
        }

        try {
            System.out.println("Main thread is waiting for configs to load...");
            // 阻塞主线程，直到计数器变为 0
            latch.await();
            System.out.println("All configs loaded. System started successfully!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Main thread interrupted");
        } finally {
            executor.shutdown();
        }
        System.out.println("========== CountDownLatch Demo End ==========\n");
    }

    /**
     * 演示 CyclicBarrier 使用场景：一组线程互相等待到达屏障点
     * 场景：多线程计算数据，所有线程计算完毕后，汇总结果。
     */
    private static void runCyclicBarrierDemo() {
        System.out.println("\n========== CyclicBarrier Demo Start ==========");
        int parties = 3;
        // 创建屏障，当 3 个线程都到达时，执行屏障动作（汇总），然后所有线程继续执行
        CyclicBarrier barrier = new CyclicBarrier(parties, () -> {
            System.out.println(">>> All threads reached the barrier. Merging results... <<<");
        });

        ExecutorService executor = Executors.newFixedThreadPool(parties);

        for (int i = 1; i <= parties; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    System.out.println(Thread.currentThread().getName() + " is calculating part " + taskId + "...");
                    sleep(random.nextInt(1000) + 500);
                    System.out.println(Thread.currentThread().getName() + " finished part " + taskId + ", waiting at barrier.");
                    
                    // 到达屏障点，等待其他线程
                    barrier.await();
                    
                    System.out.println(Thread.currentThread().getName() + " continues execution after barrier.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Thread interrupted");
                } catch (BrokenBarrierException e) {
                    System.err.println("Barrier broken");
                }
            });
        }

        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("========== CyclicBarrier Demo End ==========\n");
    }

    /**
     * 演示 Semaphore 使用场景：限制访问资源的线程数量
     * 场景：停车场只有 3 个车位，但有 6 辆车试图进入。
     */
    private static void runSemaphoreDemo() {
        System.out.println("\n========== Semaphore Demo Start ==========");
        int permits = 3; // 资源数量（车位）
        int totalThreads = 6; // 总线程数（车辆）

        Semaphore semaphore = new Semaphore(permits);
        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);

        for (int i = 1; i <= totalThreads; i++) {
            final int carId = i;
            executor.submit(() -> {
                try {
                    // 获取许可（进入停车场）
                    semaphore.acquire();
                    System.out.println("Car " + carId + " enters the parking lot. Available spots: " + semaphore.availablePermits());
                    
                    // 模拟停车时间
                    sleep(random.nextInt(2000) + 1000);
                    
                    System.out.println("Car " + carId + " leaves the parking lot.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Car " + carId + " interrupted");
                } finally {
                    // 释放许可（离开停车场）
                    semaphore.release();
                }
            });
        }

        executor.shutdown();
        try {
            executor.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("========== Semaphore Demo End ==========\n");
    }

    /**
     * 辅助方法：线程休眠
     */
    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
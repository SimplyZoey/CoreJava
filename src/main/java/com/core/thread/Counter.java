package com.example.demo.concurrent;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 多线程计数器演示类
 * <p>
 * 演示内容：
 * 1. 非线程安全计数器在高并发场景下的数据丢失问题。
 * 2. 使用 synchronized 关键字解决线程安全问题。
 * 3. 使用 AtomicInteger 原子类解决线程安全问题。
 * </p>
 *
 * @author System
 * @version 1.0
 */
public class CounterDemo {

    public static void main(String[] args) throws InterruptedException {
        // 定义并发线程数
        final int threadCount = 100;
        // 定义每个线程执行的递增次数
        final int incrementsPerThread = 10000;

        System.out.println("=== 开始多线程计数器演示 ===");
        System.out.println("线程数: " + threadCount);
        System.out.println("每个线程递增次数: " + incrementsPerThread);
        System.out.println("期望结果: " + (threadCount * incrementsPerThread));
        System.out.println("--------------------------------------------------");

        // 1. 演示非线程安全计数器
        testUnsafeCounter(threadCount, incrementsPerThread);

        // 2. 演示基于 synchronized 的线程安全计数器
        testSynchronizedCounter(threadCount, incrementsPerThread);

        // 3. 演示基于 AtomicInteger 的线程安全计数器
        testAtomicCounter(threadCount, incrementsPerThread);
    }

    /**
     * 测试非线程安全计数器
     */
    private static void testUnsafeCounter(int threadCount, int incrementsPerThread) throws InterruptedException {
        UnsafeCounter unsafeCounter = new UnsafeCounter();
        runTest(unsafeCounter, threadCount, incrementsPerThread, "非线程安全计数器;
    }

    /**
     * 测试基于 synchronized 的线程安全计数器
     */
    private static void testSynchronizedCounter(int threadCount, int incrementsPerThread) throws InterruptedException {
        SynchronizedCounter syncCounter = new SynchronizedCounter();
        runTest(syncCounter, threadCount, incrementsPerThread, "Synchronized 线程安全计数器;
    }

    /**
     * 测试基于 AtomicInteger 的线程安全计数器
     */
    private static void testAtomicCounter(int threadCount, int incrementsPerThread) throws InterruptedException {
        AtomicCounter atomicCounter = new AtomicCounter();
        runTest(atomicCounter, threadCount, incrementsPerThread, "AtomicInteger 线程安全计数器;
    }

    /**
     * 通用测试运行方法
     *
     * @param counter            计数器实例
     * @param threadCount        线程数
     * @param incrementsPerThread 每个线程的递增次数
     * @param testName           测试名称
     */
    private static void runTest(RunnableCounter counter, int threadCount, int incrementsPerThread, String testName) throws InterruptedException {
        // 使用 CountDownLatch 确保所有线程执行完毕后再统计结果
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        counter.increment();
                    }
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        // 阻塞主线程，直到计数器减至0
        latch.await();
        System.out.println(testName + " - 实际结果: " + counter.getCount());
    }

    // -------------------------------------------------------
    // 内部类定义
    // -------------------------------------------------------

    /**
     * 计数器通用接口
     */
    interface RunnableCounter {
        void increment();
        int getCount();
    }

    /**
     * 非线程安全计数器
     * 问题：count++ 不是原子操作（读取-修改-写入），多线程下会出现数据覆盖。
     */
    static class UnsafeCounter implements RunnableCounter {
        private int count = 0;

        @Override
        public void increment() {
            count++;
        }

        @Override
        public int getCount() {
            return count;
        }
    }

    /**
     * 基于 synchronized 关键字的线程安全计数器
     * 原理：通过互斥锁保证同一时刻只有一个线程能执行 increment 方法。
     */
    static class SynchronizedCounter implements RunnableCounter {
        private int count = 0;

        @Override
        public synchronized void increment() {
            count++;
        }

        @Override
        public synchronized int getCount() {
            return count;
        }
    }

    /**
     * 基于 AtomicInteger 的线程安全计数器
     * 原理：利用 CAS (Compare-And-Swap) 算法实现无锁并发，性能通常优于阻塞式的 synchronized。
     */
    static class AtomicCounter implements RunnableCounter {
        private AtomicInteger count = new AtomicInteger(0);

        @Override
        public void increment() {
            count.incrementAndGet();
        }

        @Override
        public int getCount() {
            return count.get();
        }
    }
}
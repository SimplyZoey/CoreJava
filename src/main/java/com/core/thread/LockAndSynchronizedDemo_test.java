package com.core.thread;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 针对 LockAndSynchronizedDemo 的测试类
 * 注意：由于源代码内容为空，本测试假设被测类包含以下标准实现：
 * 1. 一个共享计数器变量
 * 2. 一个使用 synchronized 关键字递增的方法
 * 3. 一个使用 ReentrantLock 递增的方法
 * 4. 获取当前计数器值的方法
 */
@DisplayName("LockAndSynchronizedDemo 并发测试")
public class LockAndSynchronizedDemoTest {

    private LockAndSynchronizedDemo demo;

    @BeforeEach
    public void setUp() {
        // 初始化被测对象
        demo = new LockAndSynchronizedDemo();
    }

    /**
     * 测试正常情况：单线程下 Synchronized 方法递增是否正确
     */
    @Test
    @DisplayName("正常情况：单线程 Synchronized 递增")
    public void testSynchronizedIncrementSingleThread() {
        int expectedCount = 10;
        for (int i = 0; i < expectedCount; i++) {
            demo.incrementWithSynchronized();
        }
        assertEquals(expectedCount, demo.getCount(), "计数器应正确递增");
    }

    /**
     * 测试正常情况：单线程下 Lock 方法递增是否正确
     */
    @Test
    @DisplayName("正常情况：单线程 Lock 递增")
    public void testLockIncrementSingleThread() {
        int expectedCount = 10;
        for (int i = 0; i < expectedCount; i++) {
            demo.incrementWithLock();
        }
        assertEquals(expectedCount, demo.getCount(), "计数器应正确递增");
    }

    /**
     * 边界情况测试：初始值应为0
     */
    @Test
    @DisplayName("边界情况：初始计数器值应为0")
    public void testInitialCountIsZero() {
        assertEquals(0, demo.getCount(), "初始计数器应为0");
    }

    /**
     * 并发测试：多线程环境下 Synchronized 的线程安全性
     * 使用线程池和 CountDownLatch 模拟并发
     */
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("并发测试：Synchronized 方法线程安全性")
    public void testSynchronizedConcurrency() throws InterruptedException {
        int threadCount = 100;
        int incrementsPerThread = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // 提交任务
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        demo.incrementWithSynchronized();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // 等待所有线程完成
        latch.await();
        executorService.shutdown();

        int expectedTotal = threadCount * incrementsPerThread;
        assertEquals(expectedTotal, demo.getCount(), "并发环境下计数器结果应正确");
    }

    /**
     * 并发测试：多线程环境下 Lock 的线程安全性
     */
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("并发测试：Lock 方法线程安全性")
    public void testLockConcurrency() throws InterruptedException {
        int threadCount = 100;
        int incrementsPerThread = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        demo.incrementWithLock();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        int expectedTotal = threadCount * incrementsPerThread;
        assertEquals(expectedTotal, demo.getCount(), "Lock 并发环境下计数器结果应正确");
    }

    /**
     * 异常/混合测试：混合使用两种锁机制
     * 如果实现正确，最终结果仍应是原子的累加
     */
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    @DisplayName("混合并发测试：同时使用 Synchronized 和 Lock")
    public void testMixedLockingConcurrency() throws InterruptedException {
        int threadCount = 50;
        int incrementsPerThread = 500;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount * 2);

        // 一半线程用 synchronized
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        demo.incrementWithSynchronized();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // 另一半线程用 lock
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        demo.incrementWithLock();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        int expectedTotal = threadCount * incrementsPerThread * 2;
        assertEquals(expectedTotal, demo.getCount(), "混合锁并发环境下计数器结果应正确");
    }
}
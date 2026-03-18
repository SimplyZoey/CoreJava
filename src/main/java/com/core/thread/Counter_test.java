package com.example.demo.concurrent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CounterDemo 单元测试类
 * 
 * 测试范围：
 * 1. 内部类的基本功能（单线程环境）
 * 2. 多线程环境下的线程安全性
 * 3. 边界条件测试
 * 4. 私有方法覆盖测试
 */
@DisplayName("CounterDemo 多线程计数器测试")
class CounterDemoTest {

    // -------------------------------------------------------
    // 1. 正常情况测试
    // -------------------------------------------------------

    @Test
    @DisplayName("测试 UnsafeCounter 单线程递增功能")
    void testUnsafeCounter_SingleThread() {
        CounterDemo.UnsafeCounter counter = new CounterDemo.UnsafeCounter();
        for (int i = 0; i < 10; i++) {
            counter.increment();
        }
        assertEquals(10, counter.getCount(), "单线程下计数应准确");
    }

    @Test
    @DisplayName("测试 SynchronizedCounter 单线程递增功能")
    void testSynchronizedCounter_SingleThread() {
        CounterDemo.SynchronizedCounter counter = new CounterDemo.SynchronizedCounter();
        for (int i = 0; i < 10; i++) {
            counter.increment();
        }
        assertEquals(10, counter.getCount(), "单线程下计数应准确");
    }

    @Test
    @DisplayName("测试 AtomicCounter 单线程递增功能")
    void testAtomicCounter_SingleThread() {
        CounterDemo.AtomicCounter counter = new CounterDemo.AtomicCounter();
        for (int i = 0; i < 10; i++) {
            counter.increment();
        }
        assertEquals(10, counter.getCount(), "单线程下计数应准确");
    }

    @Test
    @DisplayName("测试 SynchronizedCounter 多线程安全性")
    void testSynchronizedCounter_MultiThread() throws InterruptedException {
        final int threadCount = 100;
        final int incrementsPerThread = 1000;
        final int expectedTotal = threadCount * incrementsPerThread;
        
        CounterDemo.SynchronizedCounter counter = new CounterDemo.SynchronizedCounter();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    counter.increment();
                }
                latch.countDown();
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executorService.shutdown();

        assertEquals(expectedTotal, counter.getCount(), "SynchronizedCounter 多线程下应保证线程安全");
    }

    @Test
    @DisplayName("测试 AtomicCounter 多线程安全性")
    void testAtomicCounter_MultiThread() throws InterruptedException {
        final int threadCount = 100;
        final int incrementsPerThread = 1000;
        final int expectedTotal = threadCount * incrementsPerThread;

        CounterDemo.AtomicCounter counter = new CounterDemo.AtomicCounter();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    counter.increment();
                }
                latch.countDown();
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executorService.shutdown();

        assertEquals(expectedTotal, counter.getCount(), "AtomicCounter 多线程下应保证线程安全");
    }

    // -------------------------------------------------------
    // 2. 边界情况测试
    // -------------------------------------------------------

    @Test
    @DisplayName("测试计数器初始值为0")
    void testCounter_InitialValue() {
        assertEquals(0, new CounterDemo.UnsafeCounter().getCount());
        assertEquals(0, new CounterDemo.SynchronizedCounter().getCount());
        assertEquals(0, new CounterDemo.AtomicCounter().getCount());
    }

    @Test
    @DisplayName("测试 runTest 方法在 0 线程下的边界情况")
    void testRunTest_ZeroThreads() throws Exception {
        // 使用反射调用私有方法 runTest
        Method runTestMethod = CounterDemo.class.getDeclaredMethod("runTest", 
                CounterDemo.RunnableCounter.class, int.class, int.class, String.class);
        runTestMethod.setAccessible(true);

        CounterDemo.UnsafeCounter counter = new CounterDemo.UnsafeCounter();
        
        // 传入 0 个线程，期望不抛出异常，计数保持为 0
        assertDoesNotThrow(() -> {
            runTestMethod.invoke(null, counter, 0, 100, "ZeroThreadTest");
        });
        
        assertEquals(0, counter.getCount());
    }

    @Test
    @DisplayName("测试 runTest 方法在 0 递增次数下的边界情况")
    void testRunTest_ZeroIncrements() throws Exception {
        Method runTestMethod = CounterDemo.class.getDeclaredMethod("runTest", 
                CounterDemo.RunnableCounter.class, int.class, int.class, String.class);
        runTestMethod.setAccessible(true);

        CounterDemo.SynchronizedCounter counter = new CounterDemo.SynchronizedCounter();
        
        // 传入 10 个线程，但每个线程递增 0 次
        assertDoesNotThrow(() -> {
            runTestMethod.invoke(null, counter, 10, 0, "ZeroIncrementTest");
        });
        
        assertEquals(0, counter.getCount());
    }

    // -------------------------------------------------------
    // 3. 异常情况/非安全行为测试
    // -------------------------------------------------------

    @Test
    @DisplayName("测试 UnsafeCounter 多线程下的非安全行为（数据丢失验证）")
    void testUnsafeCounter_MultiThread_DataRace() throws InterruptedException {
        final int threadCount = 50;
        final int incrementsPerThread = 2000;
        final int expectedTotal = threadCount * incrementsPerThread;

        CounterDemo.UnsafeCounter counter = new CounterDemo.UnsafeCounter();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    counter.increment();
                }
                latch.countDown();
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executorService.shutdown();

        // 由于是线程不安全的，结果通常小于预期值
        // 注意：理论上存在极小概率等于预期值，但在足够并发量下几乎不可能
        assertTrue(counter.getCount() < expectedTotal, 
                "非线程安全计数器在高并发下结果应小于预期值 (实际值: " + counter.getCount() + ")");
        assertTrue(counter.getCount() > 0, "计数器应至少记录部分操作");
    }

    // -------------------------------------------------------
    // 4. 覆盖率补充测试 (反射测试私有方法和 Main 方法)
    // -------------------------------------------------------

    @Test
    @DisplayName("测试 main 方法执行无异常")
    void testMain_Method() {
        // 保存原始的 System.out
        PrintStream originalOut = System.out;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bos));

        try {
            // 调用 main 方法
            CounterDemo.main(new String[]{});
            String output = bos.toString();
            
            // 验证输出包含关键信息
            assertTrue(output.contains("开始多线程计数器演示"));
            assertTrue(output.contains("非线程安全计数器"));
            assertTrue(output.contains("Synchronized 线程安全计数器"));
            assertTrue(output.contains("AtomicInteger 线程安全计数器"));
        } catch (InterruptedException e) {
            fail("Main 方法执行不应抛出 InterruptedException");
        } finally {
            // 恢复 System.out
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("反射测试私有方法 testUnsafeCounter")
    void testPrivateMethod_TestUnsafeCounter() throws Exception {
        Method method = CounterDemo.class.getDeclaredMethod("testUnsafeCounter", int.class, int.class);
        method.setAccessible(true);
        // 调用私有方法，仅验证无异常抛出
        assertDoesNotThrow(() -> method.invoke(null, 10, 100));
    }

    @Test
    @DisplayName("反射测试私有方法 testSynchronizedCounter")
    void testPrivateMethod_TestSynchronizedCounter() throws Exception {
        Method method = CounterDemo.class.getDeclaredMethod("testSynchronizedCounter", int.class, int.class);
        method.setAccessible(true);
        assertDoesNotThrow(() -> method.invoke(null, 10, 100));
    }

    @Test
    @DisplayName("反射测试私有方法 testAtomicCounter")
    void testPrivateMethod_TestAtomicCounter() throws Exception {
        Method method = CounterDemo.class.getDeclaredMethod("testAtomicCounter", int.class, int.class);
        method.setAccessible(true);
        assertDoesNotThrow(() -> method.invoke(null, 10, 100));
    }
    
    @Test
    @DisplayName("测试 RunnableCounter 接口实现")
    void testRunnableCounterInterface() {
        // 验证接口的多态性
        CounterDemo.RunnableCounter counter;
        
        counter = new CounterDemo.UnsafeCounter();
        counter.increment();
        assertEquals(1, counter.getCount());

        counter = new CounterDemo.SynchronizedCounter();
        counter.increment();
        assertEquals(1, counter.getCount());

        counter = new CounterDemo.AtomicCounter();
        counter.increment();
        assertEquals(1, counter.getCount());
    }
}
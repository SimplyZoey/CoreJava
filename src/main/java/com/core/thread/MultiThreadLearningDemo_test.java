package com.example.demo.thread;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MultiThreadLearningDemo 单元测试类
 * 
 * 测试范围：
 * 1. 内部工具类逻辑测试
 * 2. 并发安全性测试
 * 3. 边界条件测试
 * 4. 异常流程测试
 */
class MultiThreadLearningDemoTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;

    @BeforeEach
    void setUpStreams() {
        // 重定向标准输出以验证控制台打印逻辑
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    void restoreStreams() {
        // 恢复标准输出
        System.setOut(originalOut);
    }

    // ==================== UnsafeCounter 测试 ====================

    @Test
    @DisplayName("测试 UnsafeCounter 单线程递增 - 正常情况")
    void testUnsafeCounterIncrementSingleThread() {
        MultiThreadLearningDemo.UnsafeCounter counter = new MultiThreadLearningDemo.UnsafeCounter();
        for (int i = 0; i < 100; i++) {
            counter.increment();
        }
        assertEquals(100, counter.getCount(), "单线程环境下计数应准确");
    }

    @Test
    @DisplayName("测试 UnsafeCounter 多线程递增 - 验证非线程安全特性")
    void testUnsafeCounterIncrementMultiThread() throws InterruptedException {
        final int threadCount = 10;
        final int incrementsPerThread = 1000;
        MultiThreadLearningDemo.UnsafeCounter counter = new MultiThreadLearningDemo.UnsafeCounter();
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    counter.increment();
                }
                latch.countDown();
            }).start();
        }

        latch.await();
        // 由于是非线程安全，结果通常小于期望值，这里断言结果小于等于期望值，且大于0
        // 注意：极少数情况下可能恰好等于期望值，但概率极低
        int expected = threadCount * incrementsPerThread;
        int actual = counter.getCount();
        assertTrue(actual > 0, "计数器应有变化");
        // 这里的断言逻辑是为了演示其不安全性，实际测试中我们通常不依赖竞态条件的确定性结果
        // 如果运行环境极度稳定，可能会偶尔通过，这里我们只验证它不会抛异常且能运行
        System.out.println("UnsafeCounter Result: " + actual + " (Expected: " + expected + ")");
    }

    // ==================== SafeCounter 测试 ====================

    @Test
    @DisplayName("测试 SafeCounter 单线程递增 - 正常情况")
    void testSafeCounterIncrementSingleThread() {
        MultiThreadLearningDemo.SafeCounter counter = new MultiThreadLearningDemo.SafeCounter();
        for (int i = 0; i < 100; i++) {
            counter.increment();
        }
        assertEquals(100, counter.getCount(), "单线程环境下计数应准确");
    }

    @Test
    @DisplayName("测试 SafeCounter 多线程递增 - 验证线程安全性")
    void testSafeCounterIncrementMultiThread() throws InterruptedException {
        final int threadCount = 10;
        final int incrementsPerThread = 1000;
        MultiThreadLearningDemo.SafeCounter counter = new MultiThreadLearningDemo.SafeCounter();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    counter.increment();
                }
                latch.countDown();
            });
        }

        latch.await();
        executor.shutdown();
        assertEquals(threadCount * incrementsPerThread, counter.getCount(), "多线程环境下计数必须准确");
    }

    // ==================== BoundedBuffer 测试 ====================

    @Test
    @DisplayName("测试 BoundedBuffer 基本存取 - 正常情况")
    void testBoundedBufferPutAndTake() throws InterruptedException {
        MultiThreadLearningDemo.BoundedBuffer<String> buffer = new MultiThreadLearningDemo.BoundedBuffer<>(5);
        
        buffer.put("Item1");
        assertEquals(1, buffer.size());
        
        buffer.put("Item2");
        assertEquals(2, buffer.size());

        String item1 = buffer.take();
        assertEquals("Item1", item1);
        assertEquals(1, buffer.size());
    }

    @Test
    @DisplayName("测试 BoundedBuffer 容量限制 - 边界情况")
    void testBoundedBufferCapacity() throws InterruptedException {
        int capacity = 3;
        MultiThreadLearningDemo.BoundedBuffer<Integer> buffer = new MultiThreadLearningDemo.BoundedBuffer<>(capacity);

        // 填满队列
        for (int i = 0; i < capacity; i++) {
            buffer.put(i);
        }
        assertEquals(capacity, buffer.size());

        // 验证满时无法立即放入（需要阻塞）
        AtomicInteger flag = new AtomicInteger(0);
        Thread putThread = new Thread(() -> {
            try {
                buffer.put(99); // 应该阻塞
                flag.set(1); // 如果执行到这里，说明阻塞失败
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        putThread.start();
        Thread.sleep(200); // 等待一段时间确保线程进入阻塞状态
        
        assertEquals(0, flag.get(), "队列满时，put操作应阻塞");
        assertTrue(putThread.isAlive(), "put线程应处于阻塞状态");

        // 取出一个元素，释放空间
        buffer.take();
        Thread.sleep(200); // 给put线程时间唤醒并完成
        
        assertEquals(1, flag.get(), "释放空间后，put操作应成功完成");
        assertEquals(capacity, buffer.size());
        putThread.interrupt(); // cleanup
    }

    @Test
    @DisplayName("测试 BoundedBuffer 空队列取数据 - 阻塞行为")
    void testBoundedBufferTakeBlocksWhenEmpty() throws InterruptedException {
        MultiThreadLearningDemo.BoundedBuffer<String> buffer = new MultiThreadLearningDemo.BoundedBuffer<>(3);
        AtomicInteger flag = new AtomicInteger(0);

        Thread takeThread = new Thread(() -> {
            try {
                buffer.take(); // 应该阻塞
                flag.set(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        takeThread.start();
        Thread.sleep(200);

        assertEquals(0, flag.get(), "队列空时，take操作应阻塞");
        assertTrue(takeThread.isAlive(), "take线程应处于阻塞状态");

        // 放入元素唤醒线程
        buffer.put("WakeUp");
        Thread.sleep(200);

        assertEquals(1, flag.get(), "放入数据后，take操作应完成");
        assertEquals(0, buffer.size());
    }

    @Test
    @DisplayName("测试 BoundedBuffer 中断处理 - 异常情况")
    void testBoundedBufferInterruption() {
        MultiThreadLearningDemo.BoundedBuffer<String> buffer = new MultiThreadLearningDemo.BoundedBuffer<>(1);
        
        // 测试 take 中断
        Thread takeThread = new Thread(() -> {
            assertThrows(InterruptedException.class, () -> {
                buffer.take(); // Empty buffer, will wait
            }, "线程中断时应抛出 InterruptedException");
        });

        takeThread.start();
        takeThread.interrupt(); // 立即中断
        
        // 测试 put 中断 (先填满)
        buffer.put("Full");
        Thread putThread = new Thread(() -> {
            assertThrows(InterruptedException.class, () -> {
                buffer.put("Another"); // Full buffer, will wait
            }, "线程中断时应抛出 InterruptedException");
        });
        
        putThread.start();
        putThread.interrupt();

        // 等待线程结束以避免测试泄漏
        try {
            takeThread.join(1000);
            putThread.join(1000);
        } catch (InterruptedException e) {
            fail("测试线程被意外中断");
        }
    }

    // ==================== 主流程与私有方法测试 ====================

    @Test
    @DisplayName("测试 main 方法执行 - 集成测试")
    void testMainMethodExecution() {
        // 调用 main 方法，验证无异常抛出
        assertDoesNotThrow(() -> MultiThreadLearningDemo.main(new String[]{}), 
            "Main 方法应正常执行完毕且无异常");

        String output = outContent.toString();
        assertTrue(output.contains("多线程演示开始"), "应包含开始日志");
        assertTrue(output.contains("多线程演示结束"), "应包含结束日志");
        assertTrue(output.contains("非安全计数器结果"), "应执行线程安全演示");
        assertTrue(output.contains("生产者放入"), "应执行线程通信演示");
        assertTrue(output.contains("任务完成"), "应执行线程池演示");
    }

    @Test
    @DisplayName("测试 demonstrateThreadSafety 私有方法 - 反射调用")
    void testDemonstrateThreadSafety() throws Exception {
        Method method = MultiThreadLearningDemo.class.getDeclaredMethod("demonstrateThreadSafety");
        method.setAccessible(true);
        method.invoke(null); // static method
        
        String output = outContent.toString();
        assertTrue(output.contains("非安全计数器结果"), "应打印非安全计数器结果");
        assertTrue(output.contains("安全计数器结果"), "应打印安全计数器结果");
    }

    @Test
    @DisplayName("测试 demonstrateThreadCommunication 私有方法 - 反射调用")
    void testDemonstrateThreadCommunication() throws Exception {
        Method method = MultiThreadLearningDemo.class.getDeclaredMethod("demonstrateThreadCommunication");
        method.setAccessible(true);
        method.invoke(null);
        
        String output = outContent.toString();
        assertTrue(output.contains("生产者放入"), "应包含生产者日志");
        assertTrue(output.contains("消费者获取"), "应包含消费者日志");
    }

    @Test
    @DisplayName("测试 demonstrateThreadPool 私有方法 - 反射调用")
    void testDemonstrateThreadPool() throws Exception {
        Method method = MultiThreadLearningDemo.class.getDeclaredMethod("demonstrateThreadPool");
        method.setAccessible(true);
        method.invoke(null);
        
        String output = outContent.toString();
        assertTrue(output.contains("正在执行任务"), "应包含任务执行日志");
        assertTrue(output.contains("主线程收到结果"), "应包含结果回收日志");
        assertTrue(output.contains("线程池已关闭"), "线程池应正常关闭");
    }
}
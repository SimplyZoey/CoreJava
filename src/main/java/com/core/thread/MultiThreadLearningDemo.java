package com.example.demo.thread;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 多线程学习演示主类
 * <p>
 * 综合演示线程安全、线程通信及线程池化技术。
 * 适用场景：新工程初始化或多线程基础教学。
 * </p>
 *
 * @author Professional Java Developer
 * @version 1.0
 */
public class MultiThreadLearningDemo {

    /**
     * 主入口方法
     */
    public static void main(String[] args) throws InterruptedException {
        System.out.println("==================== 多线程演示开始 ====================");

        // 1. 线程安全演示
        demonstrateThreadSafety();

        // 2. 线程通信演示 (生产者-消费者)
        demonstrateThreadCommunication();

        // 3. 线程池技术演示
        demonstrateThreadPool();

        System.out.println("==================== 多线程演示结束 ====================");
    }

    /**
     * 演示线程安全问题及解决方案
     * 对比非线程安全计数器与原子类计数器
     */
    private static void demonstrateThreadSafety() throws InterruptedException {
        System.out.println("\n--- 1. 线程安全演示 ---");

        int threadCount = 10;
        int incrementsPerThread = 1000;

        // 1.1 非线程安全计数器演示
        UnsafeCounter unsafeCounter = new UnsafeCounter();
        CountDownLatch unsafeLatch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    unsafeCounter.increment();
                }
                unsafeLatch.countDown();
            }).start();
        }

        unsafeLatch.await();
        System.out.printf("非安全计数器结果: 期望=%d, 实际=%d (存在并发问题)\n",
                threadCount * incrementsPerThread, unsafeCounter.getCount());

        // 1.2 线程安全计数器演示 {
        SafeCounter safeCounter = new SafeCounter();
        CountDownLatch safeLatch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    safeCounter.increment();
                }
                safeLatch.countDown();
            }).start();
        }

        safeLatch.await();
        System.out.printf("安全计数器结果: 期望=%d, 实际=%d (结果正确)\n",
                threadCount * incrementsPerThread, safeCounter.getCount());
    }

    /**
     * 演示线程间通信：生产者-消费者模型
     * 使用 Lock 和 Condition 实现精准通知
     */
    private static void demonstrateThreadCommunication() {
        System.out.println("\n--- 2. 线程通信演示;

        BoundedBuffer<String> buffer = new BoundedBuffer<>(5);

        // 生产者线程
        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < 10; i++) {
                    buffer.put("数据-" + i);
                    System.out.println("生产者放入: 数据-" + i + " (当前容量: " + buffer.size() + ")");
                    Thread.sleep(100); // 模拟生产耗时
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // 消费者线程
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 10; i++) {
                    String data = buffer.take();
                    System.out.println("消费者获取: " + data + " (当前容量: " + buffer.size() + ")");
                    Thread.sleep(200); // 模拟消费耗时，比生产慢，观察阻塞效果
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();
        consumer.start();

        try {
            producer.join();
            consumer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 演示线程池的使用与监控
     * 包含自定义线程工厂与拒绝策略
     */
    private static void demonstrateThreadPool() {
        System.out.println("\n--- 3. 线程池技术演示 ---");

        // 定义线程池参数
        int corePoolSize = 2;
        int maxPoolSize = 4;
        long keepAliveTime = 10L;
        BlockingQueue<Runnable> workQueue = new ArrayBlockingQueue<>(2);

        // 自定义线程工厂（便于排查问题）
        ThreadFactory threadFactory = r -> {
            Thread t = new Thread(r);
            t.setName("Demo-Pool-" + t.getId());
            t.setDaemon(false);
            return t;
        };

        // 自定义拒绝策略：记录日志并重试
        RejectedExecutionHandler handler = (r, executor) -> {
            System.out.println("任务被拒绝: " + r.toString() + "，尝试重新提交...");
            try {
                // 尝试重新放入队列，如果队列满则阻塞
                executor.getQueue().put(r);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                keepAliveTime,
                TimeUnit.SECONDS,
                workQueue,
                threadFactory,
                handler
        );

        List<Future<String>> futures = new ArrayList<>();

        // 提交任务
        for (int i = 0; i < 10; i++) {
            final int taskId = i;
            Future<String> future = executor.submit(() -> {
                System.out.println(Thread.currentThread().getName() + " 正在执行任务 " + taskId);
                Thread.sleep(500); // 模拟任务执行
                return "任务 " + taskId + " 完成";
            });
            futures.add(future);
        }

        // 获取结果
        for (Future<String> future : futures) {
            try {
                // 阻塞获取结果
                String result = future.get();
                System.out.println("主线程收到结果: " + result);
            } catch (ExecutionException | InterruptedException e) {
                System.err.println("任务执行异常: " + e.getMessage());
                Thread.currentThread().interrupt();
            }
        }

        // 优雅关闭线程池
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("线程池已关闭。");
    }

    // ==================== 内部工具类定义 ====================

    /**
     * 非线程安全计数器
     */
    static class UnsafeCounter {
        private int count = 0;

        public void increment() {
            count++; // 非原子操作
        }

        public int getCount() {
            return count;
        }
    }

    /**
     * 线程安全计数器
     */
    static class SafeCounter {
        private final AtomicInteger count = new AtomicInteger(0);

        public void increment() {
            count.incrementAndGet(); // CAS原子操作
        }

        public int getCount() {
            return count.get();
        }
    }

    /**
     * 有界缓冲区 (生产者-消费者容器)
     * 基于 ReentrantLock 和 Condition 实现
     */
    static class BoundedBuffer<T> {
        private final List<T> buffer;
        private final int capacity;
        private final Lock lock = new ReentrantLock();
        private final Condition notFull = lock.newCondition();
        private final Condition notEmpty = lock.newCondition();

        public BoundedBuffer(int capacity) {
            this.capacity = capacity;
            this.buffer = new ArrayList<>(capacity);
        }

        public void put(T item) throws InterruptedException {
            lock.lock();
            try {
                while (buffer.size() == capacity) {
                    notFull.await(); // 队列满，等待
                }
                buffer.add(item);
                notEmpty.signal(); // 唤醒消费者
            } finally {
                lock.unlock();
            }
        }

        public T take() throws InterruptedException {
            lock.lock();
            try {
                while (buffer.isEmpty()) {
                    notEmpty.await(); // 队列空，等待
                }
                T item = buffer.remove(0);
                notFull.signal(); // 唤醒生产者
                return item;
            } finally {
                lock.unlock();
            }
        }

        public int size() {
            lock.lock();
            try {
                return buffer.size();
            } finally {
                lock.unlock();
            }
        }
    }
}
package com.example.demo.thread;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ThreadPoolExecutorDemo 单元测试类
 * 测试目标：覆盖自定义线程工厂、业务任务执行、拒绝策略及线程池基础行为
 */
class ThreadPoolExecutorDemoTest {

    // 用于捕获控制台输出
    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    @BeforeEach
    void setUpStreams() {
        // 重定向标准输出和错误输出
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }

    @AfterEach
    void restoreStreams() {
        // 恢复标准输出和错误输出
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    /**
     * 测试 NamedThreadFactory 创建线程的基本属性
     * Happy Path: 验证线程名称、守护状态、优先级是否设置正确
     */
    @Test
    @DisplayName("测试自定义线程工厂属性设置")
    void testNamedThreadFactoryAttributes() {
        String prefix = "TestPool";
        ThreadPoolExecutorDemo.NamedThreadFactory factory = new ThreadPoolExecutorDemo.NamedThreadFactory(prefix);
        
        Runnable dummyTask = () -> {};
        Thread thread = factory.newThread(dummyTask);

        // 验证线程名称格式
        assertTrue(thread.getName().startsWith(prefix + "-thread-"), "线程名称前缀应匹配");
        // 验证是否为非守护线程
        assertFalse(thread.isDaemon(), "线程应为非守护线程");
        // 验证优先级
        assertEquals(Thread.NORM_PRIORITY, thread.getPriority(), "线程优先级应为默认值");
        // 验证异常处理器是否设置
        assertNotNull(thread.getUncaughtExceptionHandler(), "未捕获异常处理器应已设置");
    }

    /**
     * 测试 NamedThreadFactory 线程编号递增
     * Edge Case: 验证多线程创建时编号是否唯一递增
     */
    @Test
    @DisplayName("测试线程工厂编号递增")
    void testNamedThreadFactoryNumbering() {
        ThreadPoolExecutorDemo.NamedThreadFactory factory = new ThreadPoolExecutorDemo.NamedThreadFactory("NumTest");
        
        Thread t1 = factory.newThread(() -> {});
        Thread t2 = factory.newThread(() -> {});

        // 验证编号递增逻辑
        assertTrue(t1.getName().endsWith("-1"), "第一个线程编号应为1");
        assertTrue(t2.getName().endsWith("-2"), "第二个线程编号应为2");
    }

    /**
     * 测试 BusinessTask 正常执行逻辑
     * Happy Path: 验证任务执行过程中的输出
     */
    @Test
    @DisplayName("测试业务任务正常执行")
    void testBusinessTaskNormalExecution() throws InterruptedException {
        int taskId = 100;
        ThreadPoolExecutorDemo.BusinessTask task = new ThreadPoolExecutorDemo.BusinessTask(taskId);
        
        Thread thread = new Thread(task);
        thread.start();
        thread.join(3000); // 等待任务执行完毕（任务内部sleep 2秒）

        // 验证控制台输出是否包含预期日志
        String output = outContent.toString();
        assertTrue(output.contains(">>> 任务 ID: [" + taskId + "]"), "应包含任务开始日志");
        assertTrue(output.contains("<<< 任务 ID: [" + taskId + "] 执行完毕"), "应包含任务结束日志");
    }

    /**
     * 测试 BusinessTask 中断逻辑
     * Error Case: 验证任务在睡眠时被中断的处理
     */
    @Test
    @DisplayName("测试业务任务中断处理")
    void testBusinessTaskInterruption() throws InterruptedException {
        ThreadPoolExecutorDemo.BusinessTask task = new ThreadPoolExecutorDemo.BusinessTask(999);
        
        Thread thread = new Thread(task);
        thread.start();
        
        // 等待任务进入睡眠状态
        Thread.sleep(500);
        thread.interrupt();
        thread.join(1000);

        // 验证中断日志输出到标准错误流
        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("任务 ID: [999] 被中断"), "中断时应打印错误日志");
    }

    /**
     * 测试 CustomRejectionPolicy 在非关闭状态下的行为
     * Happy Path: 验证拒绝策略尝试在调用者线程执行任务
     */
    @Test
    @DisplayName("测试自定义拒绝策略 - 调用者运行")
    void testCustomRejectionPolicyRunsTask() {
        ThreadPoolExecutorDemo.CustomRejectionPolicy policy = new ThreadPoolExecutorDemo.CustomRejectionPolicy();
        
        // 创建一个模拟的线程池（未关闭状态）
        ThreadPoolExecutor mockExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(1);
        AtomicInteger counter = new AtomicInteger(0);
        
        // 模拟任务
        Runnable task = counter::incrementAndGet;

        // 执行拒绝策略
        policy.rejectedExecution(task, mockExecutor);

        // 验证任务被执行（CallerRunsPolicy 行为）
        assertEquals(1, counter.get(), "任务应由调用者线程执行");
        assertTrue(errContent.toString().contains("尝试由调用者线程执行任务"), "应打印尝试执行的日志");
        
        mockExecutor.shutdownNow();
    }

    /**
     * 测试 CustomRejectionPolicy 在线程池关闭状态下的行为
     * Edge Case: 验证线程池关闭时不执行任务
     */
    @Test
    @DisplayName("测试自定义拒绝策略 - 线程池已关闭")
    void testCustomRejectionPolicyWhenShutdown() {
        ThreadPoolExecutorDemo.CustomRejectionPolicy policy = new ThreadPoolExecutorDemo.CustomRejectionPolicy();
        
        // 创建并立即关闭线程池
        ThreadPoolExecutor mockExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(1);
        mockExecutor.shutdown();

        AtomicInteger counter = new AtomicInteger(0);
        Runnable task = counter::incrementAndGet;

        // 执行拒绝策略
        policy.rejectedExecution(task, mockExecutor);

        // 验证任务未被执行
        assertEquals(0, counter.get(), "线程池关闭时任务不应执行");
        // 验证日志
        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("被拒绝"), "应打印拒绝日志");
        assertFalse(errOutput.contains("尝试由调用者线程执行"), "不应打印尝试执行日志");
    }

    /**
     * 测试线程池整体流程与拒绝策略触发
     * Integration Test: 模拟任务提交超过队列和最大线程数限制
     */
    @Test
    @DisplayName("测试线程池饱和触发拒绝策略")
    void testThreadPoolRejectionTrigger() throws InterruptedException {
        int corePoolSize = 1;
        int maxPoolSize = 1;
        int queueCapacity = 1;
        
        BlockingQueue<Runnable> workQueue = new ArrayBlockingQueue<>(queueCapacity);
        ThreadPoolExecutorDemo.NamedThreadFactory factory = new ThreadPoolExecutorDemo.NamedThreadFactory("RejectTest");
        ThreadPoolExecutorDemo.CustomRejectionPolicy handler = new ThreadPoolExecutorDemo.CustomRejectionPolicy();

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize, maxPoolSize, 10L, TimeUnit.SECONDS,
                workQueue, factory, handler);

        // 使用 CountDownLatch 控制任务执行，防止任务快速完成导致无法触发拒绝
        CountDownLatch latch = new CountDownLatch(1);
        
        // 任务1：占用唯一的核心线程，直到latch释放
        executor.execute(() -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        
        // 任务2：进入队列
        executor.execute(() -> {});

        // 等待线程池状态稳定
        Thread.sleep(200);

        // 任务3：队列已满，最大线程数已满，应触发拒绝策略
        AtomicInteger rejectedCounter = new AtomicInteger(0);
        executor.execute(rejectedCounter::incrementAndGet);

        // 释放阻塞的任务
        latch.countDown();
        
        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.SECONDS);

        // 验证拒绝策略执行了任务
        assertEquals(1, rejectedCounter.get(), "被拒绝的任务应由拒绝策略执行");
        assertTrue(errContent.toString().contains("被拒绝"), "应触发拒绝日志");
    }
    
    /**
     * 测试 NamedThreadFactory 的异常处理器
     * Error Case: 模拟线程抛出未捕获异常
     */
    @Test
    @DisplayName("测试线程工厂的异常处理器")
    void testThreadFactoryUncaughtExceptionHandler() throws InterruptedException {
        ThreadPoolExecutorDemo.NamedThreadFactory factory = new ThreadPoolExecutorDemo.NamedThreadFactory("ExceptionTest");
        
        Thread thread = factory.newThread(() -> {
            throw new RuntimeException("Test Exception");
        });
        
        thread.start();
        thread.join(1000);

        // 验证异常日志输出
        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("线程 [ExceptionTest-thread-1] 发生异常"), "应捕获并打印异常信息");
        assertTrue(errOutput.contains("Test Exception"), "异常信息应包含具体消息");
    }
}
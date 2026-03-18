package com.example.demo.thread;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ThreadCreationDemo 单元测试类
 * 测试多线程创建的三种方式及其异常处理逻辑
 */
class ThreadCreationDemoTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    /**
     * 在每个测试前重定向系统输出流，以便捕获控制台打印内容
     */
    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }

    /**
     * 在每个测试后恢复系统输出流
     */
    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    /**
     * 测试 CustomThread 类的正常执行逻辑
     */
    @Test
    @DisplayName("测试 CustomThread 正常执行")
    void testCustomThreadRun() throws InterruptedException {
        ThreadCreationDemo.CustomThread customThread = new ThreadCreationDemo.CustomThread();
        customThread.start();
        customThread.join(1000); // 等待线程执行完毕

        String output = outContent.toString();
        assertTrue(output.contains("[方式一] 继承 Thread 类执行中..."));
        assertEquals(Thread.State.TERMINATED, customThread.getState());
    }

    /**
     * 测试 CustomThread 的中断处理逻辑
     */
    @Test
    @DisplayName("测试 CustomThread 中断处理")
    void testCustomThreadInterruption() throws InterruptedException {
        ThreadCreationDemo.CustomThread customThread = new ThreadCreationDemo.CustomThread();
        customThread.start();
        // 稍微等待确保线程启动
        Thread.sleep(50);
        customThread.interrupt();
        customThread.join(1000);

        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("Thread 被中断"));
    }

    /**
     * 测试 CustomRunnable 类的正常执行逻辑
     */
    @Test
    @DisplayName("测试 CustomRunnable 正常执行")
    void testCustomRunnableRun() throws InterruptedException {
        ThreadCreationDemo.CustomRunnable customRunnable = new ThreadCreationDemo.CustomRunnable();
        Thread thread = new Thread(customRunnable);
        thread.start();
        thread.join(1000);

        String output = outContent.toString();
        assertTrue(output.contains("[方式二] 实现 Runnable 接口执行中..."));
    }

    /**
     * 测试 CustomRunnable 的中断处理逻辑
     */
    @Test
    @DisplayName("测试 CustomRunnable 中断处理")
    void testCustomRunnableInterruption() throws InterruptedException {
        ThreadCreationDemo.CustomRunnable customRunnable = new ThreadCreationDemo.CustomRunnable();
        Thread thread = new Thread(customRunnable);
        thread.start();
        Thread.sleep(50); // 确保线程进入 sleep
        thread.interrupt();
        thread.join(1000);

        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("Runnable 被中断"));
    }

    /**
     * 测试 CustomCallable 类的正常执行与返回值
     */
    @Test
    @DisplayName("测试 CustomCallable 正常执行并返回结果")
    void testCustomCallableCall() throws Exception {
        ThreadCreationDemo.CustomCallable customCallable = new ThreadCreationDemo.CustomCallable();
        // 直接调用 call 方法测试返回值
        String result = customCallable.call();

        assertTrue(result.startsWith("Callable 任务执行成功，返回结果 ID:"));
        String output = outContent.toString();
        assertTrue(output.contains("[方式三] 实现 Callable 接口执行中..."));
    }

    /**
     * 测试 demoExtendsThread 私有方法
     */
    @Test
    @DisplayName("测试 demoExtendsThread 方法执行流程")
    void testDemoExtendsThread() throws Exception {
        // 使用反射调用私有方法
        Method method = ThreadCreationDemo.class.getDeclaredMethod("demoExtendsThread");
        method.setAccessible(true);
        method.invoke(null);

        String output = outContent.toString();
        assertTrue(output.contains("--- 1. 继承 Thread 类演示 ---"));
        assertTrue(output.contains("[方式一] 继承 Thread 类执行中..."));
    }

    /**
     * 测试 demoImplRunnable 私有方法
     */
    @Test
    @DisplayName("测试 demoImplRunnable 方法执行流程")
    void testDemoImplRunnable() throws Exception {
        Method method = ThreadCreationDemo.class.getDeclaredMethod("demoImplRunnable");
        method.setAccessible(true);
        method.invoke(null);

        String output = outContent.toString();
        assertTrue(output.contains("--- 2. 实现 Runnable 接口演示 ---"));
        assertTrue(output.contains("[方式二] 实现 Runnable 接口执行中..."));
        assertTrue(output.contains("[方式二-Lambda] 简化写法执行中..."));
    }

    /**
     * 测试 demoImplCallable 私有方法（正常流程）
     */
    @Test
    @DisplayName("测试 demoImplCallable 方法正常流程")
    void testDemoImplCallable() throws Exception {
        Method method = ThreadCreationDemo.class.getDeclaredMethod("demoImplCallable");
        method.setAccessible(true);
        method.invoke(null);

        String output = outContent.toString();
        assertTrue(output.contains("--- 3. 实现 Callable 接口演示 ---"));
        assertTrue(output.contains("[方式三] 获取结果: Callable 任务执行成功"));
    }

    /**
     * 测试 Main 方法入口
     */
    @Test
    @DisplayName("测试 Main 方法完整执行")
    void testMainMethod() {
        ThreadCreationDemo.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("========== 多线程创建方式演示 =========="));
        assertTrue(output.contains("========== 演示结束 =========="));
    }

    /**
     * 边界测试：模拟 Callable 获取结果超时
     * 注意：由于原代码中 demoImplCallable 的超时时间设置为 2秒，而任务睡眠 100ms，
     * 正常情况下不会超时。此测试用例演示如何测试超时逻辑（通过自定义 Callable）。
     */
    @Test
    @DisplayName("边界测试：模拟 Future 获取结果超时场景")
    void testCallableTimeoutScenario() throws InterruptedException {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        // 创建一个睡眠时间很长的任务
        Callable<String> slowTask = () -> {
            TimeUnit.SECONDS.sleep(5); 
            return "Success";
        };

        Future<String> future = executorService.submit(slowTask);
        
        assertThrows(TimeoutException.class, () -> {
            future.get(100, TimeUnit.MILLISECONDS); // 设置极短的超时时间
        });

        future.cancel(true); // 清理资源
        executorService.shutdownNow();
    }

    /**
     * 异常测试：模拟 Callable 执行过程中抛出异常
     */
    @Test
    @DisplayName("异常测试：模拟 Callable 任务执行异常")
    void testCallableExecutionException() {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        
        // 创建一个会抛出异常的 Callable
        Callable<String> failingTask = () -> {
            throw new RuntimeException("模拟业务异常");
        };

        Future<String> future = executorService.submit(failingTask);

        // 捕获 ExecutionException 并验证原因
        ExecutionException exception = assertThrows(ExecutionException.class, () -> {
            future.get();
        });

        assertTrue(exception.getCause() instanceof RuntimeException);
        assertEquals("模拟业务异常", exception.getCause().getMessage());

        executorService.shutdownNow();
    }

    /**
     * 异常测试：模拟 Future get 时的中断
     */
    @Test
    @DisplayName("异常测试：模拟 Future get 被中断")
    void testFutureGetInterruption() throws Exception {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        Future<String> future = executorService.submit(() -> {
            Thread.sleep(2000);
            return "ok";
        });

        Thread mainThread = Thread.currentThread();
        
        // 在另一个线程中中断主线程
        new Thread(() -> {
            try {
                Thread.sleep(100); // 等待主线程进入 future.get()
                mainThread.interrupt();
            } catch (InterruptedException e) {
                // ignore
            }
        }).start();

        assertThrows(InterruptedException.class, () -> {
            future.get();
        });
        
        // 重置中断状态
        Thread.interrupted(); 
        
        executorService.shutdownNow();
    }
}
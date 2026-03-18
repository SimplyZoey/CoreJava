package com.example.juc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JucToolsDemo 单元测试类
 * 测试 CountDownLatch, CyclicBarrier, Semaphore 演示逻辑
 */
class JucToolsDemoTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    /**
     * 在每个测试前重定向标准输出和错误输出，以便捕获控制台打印内容
     */
    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }

    /**
     * 在每个测试后恢复标准输出和错误输出
     */
    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    /**
     * 辅助方法：通过反射调用私有静态方法
     */
    private Object invokePrivateMethod(String methodName) throws Exception {
        Method method = JucToolsDemo.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        return method.invoke(null);
    }

    /**
     * 测试 main 方法执行
     * 验证程序能正常启动并依次执行三个演示模块
     */
    @Test
    @DisplayName("测试 main 方法正常执行流程")
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void testMainExecution() {
        // 执行 main 方法
        JucToolsDemo.main(new String[]{});

        String output = outContent.toString();

        // 验证三个模块是否都被执行
        assertTrue(output.contains("CountDownLatch Demo Start"), "应包含 CountDownLatch 演示开始日志");
        assertTrue(output.contains("CountDownLatch Demo End"), "应包含 CountDownLatch 演示结束日志");
        
        assertTrue(output.contains("CyclicBarrier Demo Start"), "应包含 CyclicBarrier 演示开始日志");
        assertTrue(output.contains("CyclicBarrier Demo End"), "应包含 CyclicBarrier 演示结束日志");
        
        assertTrue(output.contains("Semaphore Demo Start"), "应包含 Semaphore 演示开始日志");
        assertTrue(output.contains("Semaphore Demo End"), "应包含 Semaphore 演示结束日志");
    }

    /**
     * 测试 CountDownLatch 演示 - 正常情况
     * 验证主线程能等待所有子线程执行完毕
     */
    @Test
    @DisplayName("测试 CountDownLatch 正常流程 - 主线程等待子线程完成")
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testRunCountDownLatchDemo_HappyPath() throws Exception {
        invokePrivateMethod("runCountDownLatchDemo");

        String output = outContent.toString();

        // 验证关键逻辑点
        assertTrue(output.contains("Main thread is waiting for configs to load..."), "主线程应进入等待状态");
        assertTrue(output.contains("finished loading config"), "子线程应完成任务");
        assertTrue(output.contains("All configs loaded. System started successfully!"), "主线程应被唤醒并完成执行");
    }

    /**
     * 测试 CountDownLatch 演示 - 异常情况
     * 通过中断主线程模拟 await 被中断的场景
     */
    @Test
    @DisplayName("测试 CountDownLatch 异常流程 - 主线程被中断")
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testRunCountDownLatchDemo_Interrupted() throws Exception {
        // 获取当前线程（主测试线程）
        Thread mainThread = Thread.currentThread();
        
        // 在另一个线程中延迟中断主线程，模拟 await 期间的中断
        Thread interrupter = new Thread(() -> {
            try {
                // 等待一段时间确保主线程已经进入 await 状态
                Thread.sleep(500);
                mainThread.interrupt();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        interrupter.start();

        // 执行方法，预期会捕获中断异常并打印错误信息
        invokePrivateMethod("runCountDownLatchDemo");

        // 等待中断线程结束
        interrupter.join(1000);

        // 验证中断标志位被清除（代码中有 Thread.currentThread().interrupt() 恢复标志位，但 System.err 捕获了输出）
        // 由于我们在 @BeforeEach 中重定向了 err
        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("Main thread interrupted"), "应捕获并打印中断异常信息");

        // 清除中断状态以免影响后续测试
        Thread.interrupted(); 
    }

    /**
     * 测试 CyclicBarrier 演示 - 正常情况
     * 验证所有线程到达屏障后执行汇总动作
     */
    @Test
    @DisplayName("测试 CyclicBarrier 正常流程 - 屏障触发与汇总")
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testRunCyclicBarrierDemo_HappyPath() throws Exception {
        invokePrivateMethod("runCyclicBarrierDemo");

        String output = outContent.toString();

        // 验证屏障动作被执行
        assertTrue(output.contains("All threads reached the barrier. Merging results..."), "屏障动作应被执行");
        // 验证线程继续执行
        assertTrue(output.contains("continues execution after barrier."), "线程应穿过屏障继续执行");
    }

    /**
     * 测试 Semaphore 演示 - 正常情况
     * 验证信号量限制了并发访问数量
     */
    @Test
    @DisplayName("测试 Semaphore 正常流程 - 资源限制访问")
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void testRunSemaphoreDemo_HappyPath() throws Exception {
        invokePrivateMethod("runSemaphoreDemo");

        String output = outContent.toString();

        // 验证车辆进入和离开
        assertTrue(output.contains("enters the parking lot"), "应有车辆进入");
        assertTrue(output.contains("leaves the parking lot"), "应有车辆离开");
        
        // 验证逻辑：由于只有3个许可，任何时候并发进入的车辆不应超过3个
        // 这里通过日志简单验证流程完整性，复杂的并发数验证需要更精细的日志分析或代码改造
        assertTrue(output.contains("Semaphore Demo End"), "演示应正常结束");
    }

    /**
     * 测试 sleep 方法 - 正常情况
     */
    @Test
    @DisplayName("测试 sleep 辅助方法 - 正常休眠")
    void testSleep_HappyPath() throws Exception {
        long startTime = System.currentTimeMillis();
        // 使用反射调用私有 sleep 方法
        Method sleepMethod = JucToolsDemo.class.getDeclaredMethod("sleep", long.class);
        sleepMethod.setAccessible(true);
        sleepMethod.invoke(null, 100L);
        long endTime = System.currentTimeMillis();

        assertTrue((endTime - startTime) >= 100, "休眠时间应至少为 100ms");
    }

    /**
     * 测试 sleep 方法 - 异常情况（中断）
     */
    @Test
    @DisplayName("测试 sleep 辅助方法 - 线程中断处理")
    void testSleep_Interrupted() throws Exception {
        Thread currentThread = Thread.currentThread();
        
        // 创建一个线程去中断当前正在 sleep 的测试线程
        Thread interrupter = new Thread(() -> {
            try {
                Thread.sleep(50); // 确保 sleep 已经开始
                currentThread.interrupt();
            } catch (InterruptedException e) {
                // ignore
            }
        });
        interrupter.start();

        // 调用 sleep，预期会被中断，内部捕获异常并恢复中断标志
        Method sleepMethod = JucToolsDemo.class.getDeclaredMethod("sleep", long.class);
        sleepMethod.setAccessible(true);
        sleepMethod.invoke(null, 5000L); // 长时间休眠

        interrupter.join(1000);

        // 验证中断状态被恢复（代码逻辑：catch 中调用了 Thread.currentThread().interrupt()）
        assertTrue(Thread.interrupted(), "中断标志位应被设置");
    }
    
    /**
     * 测试 sleep 方法 - 边界情况（负数时间）
     * Thread.sleep 如果传入负数会抛出 IllegalArgumentException
     */
    @Test
    @DisplayName("测试 sleep 辅助方法 - 非法参数（负数）")
    void testSleep_NegativeTime() throws Exception {
        Method sleepMethod = JucToolsDemo.class.getDeclaredMethod("sleep", long.class);
        sleepMethod.setAccessible(true);
        
        // 注意：源码中的 sleep 方法没有捕获 IllegalArgumentException，会直接抛出
        // invoke 会将异常包装在 InvocationTargetException 中
        Exception exception = assertThrows(Exception.class, () -> {
            sleepMethod.invoke(null, -100L);
        });
        
        assertTrue(exception.getCause() instanceof IllegalArgumentException, "应抛出 IllegalArgumentException");
    }
}
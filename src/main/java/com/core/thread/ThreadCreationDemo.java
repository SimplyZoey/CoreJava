package com.example.demo.thread;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 多线程创建方式演示与对比
 * <p>
 * 演示三种核心线程创建方式：
 * 1. 继承 Thread 类
 * 2. 实现 Runnable 接口
 * 3. 实现 Callable 接口
 * </p>
 *
 * <p>
 * <b>优缺点对比总结：</b>
 * <ul>
 *   <li><b>继承 Thread 类：</b>
 *     <ul>
 *       <li>优点：代码编写简单，直接使用 this 即可访问当前线程。</li>
 *       <li>缺点：Java 单继承限制，无法继承其他类；线程与任务耦合度高，不利于资源复用。</li>
 *     </ul>
 *   </li>
 *   <li><b>实现 Runnable 接口：</b>
 *     <ul>
 *       <li>优点：避免单继承限制；逻辑与线程解耦，适合资源共享；灵活性高。</li>
 *       <li>缺点：没有返回值，无法抛出受检异常。</li>
 *     </ul>
 *   </li>
 *   <li><b>实现 Callable 接口：</b>
 *     <ul>
 *       <li>优点：支持返回值；支持抛出异常；配合 Future 机制可控制任务状态。</li>
 *       <li>缺点：编程模型相对复杂，需要线程池支持。</li>
 *     </ul>
 *   </li>
 * </ul>
 * </p>
 *
 * @author Professional Java Developer
 * @version 1.0
 */
public class ThreadCreationDemo {

    /**
     * 方式一：继承 Thread 类
     * 特点：简单直接，但受限于单继承。
     */
    static class CustomThread extends Thread {
        @Override
        public void run() {
            // 模拟业务逻辑
            System.out.println("[方式一] 继承 Thread 类执行中... 线程名: " + Thread.currentThread().getName());
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Thread 被中断");
            }
        }
    }

    /**
     * 方式二：实现 Runnable 接口
     * 特点：解耦任务逻辑，推荐方式。
     */
    static class CustomRunnable implements Runnable {
        @Override
        public void run() {
            System.out.println("[方式二] 实现 Runnable 接口执行中... 线程名: " + Thread.currentThread().getName());
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Runnable 被中断");
            }
        }
    }

    /**
     * 方式三：实现 Callable 接口
     * 特点：支持返回值和异常抛出，通常配合线程池使用。
     */
    static class CustomCallable implements Callable<String> {
        @Override
        public String call() throws Exception {
            System.out.println("[方式三] 实现 Callable 接口执行中... 线程名: " + Thread.currentThread().getName());
            TimeUnit.MILLISECONDS.sleep(100);
            return "Callable 任务执行成功，返回结果 ID: " + System.currentTimeMillis();
        }
    }

    public static void main(String[] args) {
        System.out.println("========== 多线程创建方式演示 ==========");

        // 1. 演示继承 Thread 类
        demoExtendsThread();

        // 2. 演示实现 Runnable 接口
        demoImplRunnable();

        // 3. 演示实现 Callable 接口
        demoImplCallable();

        System.out.println("========== 演示结束 ==========");
    }

    /**
     * 演示继承 Thread 类的方式
     */
    private static void demoExtendsThread() {
        System.out.println("\n--- 1. 继承 Thread 类演示 ---");
        CustomThread thread = new CustomThread();
        // 启动线程
        thread.start();
        
        // 等待线程结束（简单处理，实际生产环境建议使用 CountDownLatch 或 join）
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 演示实现 Runnable 接口的方式
     */
    private static void demoImplRunnable() {
        System.out.println("\n--- 2. 实现 Runnable 接口演示 ---");
        // 将 Runnable 实现类作为 Thread 的 target
        Thread thread = new Thread(new CustomRunnable());
        thread.start();

        // 演示 Lambda 表达式写法（Java 8+ 最佳实践）
        Thread lambdaThread = new Thread(() -> {
            System.out.println("[方式二-Lambda] 简化写法执行中... 线程名: " + Thread.currentThread().getName());
        });
        lambdaThread.start();

        try {
            thread.join();
            lambdaThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 演示实现 Callable 接口的方式
     * 通常配合 ExecutorService 使用
     */
    private static void demoImplCallable() {
        System.out.println("\n--- 3. 实现 Callable 接口演示 ---");
        
        // 使用线程池管理，这是生产环境推荐的做法
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        
        try {
            // 提交任务
            Future<String> future = executorService.submit(new CustomCallable());
            
            // 获取结果（设置超时时间，防止无限阻塞）
            try {
                String result = future.get(2, TimeUnit.SECONDS);
                System.out.println("[方式三] 获取结果: " + result);
            } catch (TimeoutException e) {
                System.err.println("获取结果超时");
                future.cancel(true); // 取消任务
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("任务被中断");
            } catch (ExecutionException e) {
                System.err.println("任务执行异常: " + e.getCause().getMessage());
            }
            
        } finally {
            // 关闭线程池，释放资源
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(1, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
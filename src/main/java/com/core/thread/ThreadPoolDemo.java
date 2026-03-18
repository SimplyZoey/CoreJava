package com.example.demo.thread;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自定义线程池构建与拒绝策略演示
 * <p>
 * 演示内容：
 * 1. ThreadPoolExecutor 七大核心参数详解
 * 2. 自定义线程工厂
 * 3. 四种内置拒绝策略演示
 * 4. 自定义拒绝策略实现
 * </p>
 */
public class ThreadPoolExecutorDemo {

    /**
     * 自定义线程工厂，用于设置线程名称和异常处理
     */
    static class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, namePrefix + "-thread-" + threadNumber.getAndIncrement());
            // 设置为非守护线程
            t.setDaemon(false);
            // 设置优先级
            t.setPriority(Thread.NORM_PRIORITY);
            // 设置未捕获异常处理器
            t.setUncaughtExceptionHandler((thread, throwable) -> {
                System.err.println("线程 [" + thread.getName() + "] 发生异常: " + throwable.getMessage());
            });
            return t;
        }
    }

    /**
     * 自定义任务类，模拟业务执行
     */
    static class BusinessTask implements Runnable {
        private final int taskId;

        public BusinessTask(int taskId) {
            this.taskId = taskId;
        }

        @Override
        public void run() {
            try {
                System.out.println(">>> 任务 ID: [" + taskId + "] 正在被线程 [" + Thread.currentThread().getName() + "] 执行...");
                // 模拟任务耗时
                Thread.sleep(2000);
                System.out.println("<<< 任务 ID: [" + taskId + "] 执行完毕。");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("任务 ID: [" + taskId + "] 被中断。");
            }
        }

        @Override
        public String toString() {
            return "BusinessTask{taskId=" + taskId + "}";
        }
    }

    /**
     * 自定义拒绝策略：记录日志并尝试在调用者线程中执行（或降级处理）
     */
    static class CustomRejectionPolicy implements RejectedExecutionHandler {
        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            System.err.println("[自定义拒绝策略] 任务 " + r.toString() + " 被拒绝。当前队列大小: " + executor.getQueue().size());
            
            // 策略选择：
            // 1. 记录日志/告警
            // 2. 尝试由调用者线程执行
            if (!executor.isShutdown()) {
                System.err.println("[自定义拒绝策略] 尝试由调用者线程执行任务...");
                r.run();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("========== ThreadPoolExecutor 核心参数演示 ==========");
        
        /*
         * 核心参数说明：
         * 1. corePoolSize: 核心线程数。线程池维持的最小线程数量，即使空闲也不会回收（除非设置 allowCoreThreadTimeOut）。
         * 2. maximumPoolSize: 最大线程数。线程池允许创建的最大线程数量。
         * 3. keepAliveTime: 存活时间。当线程数大于核心线程数时，多余的空闲线程存活的最长时间。
         * 4. unit: 时间单位。
         * 5. workQueue: 工作队列。保存等待执行任务的阻塞队列。
         *    - ArrayBlockingQueue: 有界队列
         *    - LinkedBlockingQueue: 无界队列（需注意内存溢出）
         *    - SynchronousQueue: 直接提交队列
         * 6. threadFactory: 线程工厂。用于创建线程，可自定义线程名称、优先级等。
         * 7. handler: 拒绝策略。当队列满且线程数达到最大值时，对新任务的处理策略。
         */

        // 1. 定义线程池参数
        int corePoolSize = 2;
        int maximumPoolSize = 4;
        long keepAliveTime = 10L;
        TimeUnit unit = TimeUnit.SECONDS;
        
        // 使用有界队列，容量为2，便于快速触发拒绝策略
        BlockingQueue<Runnable> workQueue = new ArrayBlockingQueue<>(2);
        
        // 使用自定义线程工厂
        ThreadFactory threadFactory = new NamedThreadFactory("DemoPool");
        
        // 使用自定义拒绝策略
        RejectedExecutionHandler handler = new CustomRejectionPolicy();
        // 也可以使用内置策略：
        // new ThreadPoolExecutor.AbortPolicy();       // 抛出 RejectedExecutionException (默认)
        // new ThreadPoolExecutor.CallerRunsPolicy();  // 由调用者线程执行任务
        // new ThreadPoolExecutor.DiscardPolicy();     // 直接丢弃任务，不抛异常
        // new ThreadPoolExecutor.DiscardOldestPolicy(); // 丢弃队列最老的任务，尝试重新提交

        // 2. 创建线程池
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                handler
        );

        // 3. 监控线程池状态（辅助线程）
        new Thread(() -> {
            while (!executor.isTerminated()) {
                System.out.printf("[监控] 活跃线程: %d, 核心线程: %d, 最大线程: %d, 队列大小: %d, 已完成任务: %d%n",
                        executor.getActiveCount(),
                        executor.getCorePoolSize(),
                        executor.getMaximumPoolSize(),
                        executor.getQueue().size(),
                        executor.getCompletedTaskCount());
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }).start();

        System.out.println("开始提交任务...");
        
        // 4. 提交任务
        // 场景：核心线程2个，队列2个，最大线程4个。
        // 任务1,2 -> 核心线程执行
        // 任务3,4 -> 进入队列
        // 任务5,6 -> 扩展至最大线程执行
        // 任务7,8 -> 队列满，最大线程满 -> 触发拒绝策略
        
        for (int i = 1; i <= 8; i++) {
            try {
                System.out.println("提交任务 ID: " + i);
                executor.execute(new BusinessTask(i));
            } catch (RejectedExecutionException e) {
                System.err.println("主线程捕获到拒绝异常: 任务 " + i + " 提交失败");
            }
        }

        // 5. 优雅关闭
        System.out.println("等待任务执行完成，准备关闭线程池...");
        executor.shutdown(); // 不再接受新任务，但执行完已提交任务
        
        try {
            // 等待一段时间，如果任务未完成则强制关闭
            if (!executor.awaitTermination(15, TimeUnit.SECONDS)) {
                System.err.println("线程池未在指定时间内关闭，执行强制关闭。");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        System.out.println("线程池已关闭。");
    }
}
package com.example;

public class SynchronizedAndLambdaDemo {

    public static void main(String[] args) throws InterruptedException {
        demoLambdaTask();
        demoSynchronizedInstanceMethod();
        demoSynchronizedStaticMethod();
        demoSynchronizedBlock();
        demoDifferentInstancesNotMutualExclusive();
        demoInstanceLockVsClassLock();
    }

    // -----------------------------
    // 1) Lambda：为什么这样写就是“定义任务”
    // -----------------------------
    private static void demoLambdaTask() throws InterruptedException {
        System.out.println("\n=== Demo 1: Lambda 定义 Runnable 任务 ===");

        InstanceCounter c = new InstanceCounter();

        // 这句的本质：创建了一个实现 Runnable 的对象，它的 run() 就是花括号里的代码
        Runnable taskByLambda = () -> {
            log("Lambda task start");
            for (int i = 0; i < 5; i++) {
                c.inc(); // synchronized 实例方法
                sleepSilently(50);
            }
            log("Lambda task end");
        };

        // 对照：匿名内部类写法（等价思想：实现 run()）
        Runnable taskByAnonymousClass = new Runnable() {
            @Override
            public void run() {
                log("Anonymous task start");
                for (int i = 0; i < 5; i++) {
                    c.inc();
                    sleepSilently(50);
                }
                log("Anonymous task end");
            }
        };

        Thread t1 = new Thread(taskByLambda, "T-Lambda");
        Thread t2 = new Thread(taskByAnonymousClass, "T-Anon");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("最终计数 c.get() = " + c.get());
        System.out.println("（你可以在 taskByLambda 这一行打断点，看它其实就是 Runnable 对象）");
    }

    // -----------------------------
    // 2) synchronized 修饰实例方法：锁 this
    // -----------------------------
    private static void demoSynchronizedInstanceMethod() throws InterruptedException {
        System.out.println("\n=== Demo 2: synchronized 修饰实例方法（锁 this）===");

        InstanceCounter c = new InstanceCounter();

        Runnable task = () -> {
            for (int i = 0; i < 100_000; i++) {
                c.inc(); // synchronized 实例方法，锁的是同一个对象 c（也就是 this）
            }
        };

        Thread t1 = new Thread(task, "T1");
        Thread t2 = new Thread(task, "T2");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("期望 200000，实际 = " + c.get());
        System.out.println("（可以在 InstanceCounter.inc() 上打断点，看同一时刻只会进一个线程）");
    }

    // -----------------------------
    // 3) synchronized 修饰静态方法：锁 Class 对象（Xxx.class）
    // -----------------------------
    private static void demoSynchronizedStaticMethod() throws InterruptedException {
        System.out.println("\n=== Demo 3: synchronized 修饰静态方法（锁 Class 对象）===");

        StaticCounter.reset();

        Runnable task = () -> {
            for (int i = 0; i < 100_000; i++) {
                StaticCounter.inc(); // static synchronized，锁的是 StaticCounter.class
            }
        };

        Thread t1 = new Thread(task, "T1");
        Thread t2 = new Thread(task, "T2");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("期望 200000，实际 = " + StaticCounter.get());
        System.out.println("（可以在 StaticCounter.inc() 上打断点，观察竞争的是同一把类锁）");
    }

    // -----------------------------
    // 4) synchronized 修饰代码块：锁任意指定对象
    // -----------------------------
    private static void demoSynchronizedBlock() throws InterruptedException {
        System.out.println("\n=== Demo 4: synchronized 修饰代码块（锁 this / 锁专用 lock）===");

        BlockCounter c = new BlockCounter();

        Runnable taskLockThis = () -> {
            for (int i = 0; i < 50_000; i++) {
                c.incLockThis(); // synchronized(this)
            }
        };

        Runnable taskLockObject = () -> {
            for (int i = 0; i < 50_000; i++) {
                c.incLockObject(); // synchronized(lock)
            }
        };

        Thread t1 = new Thread(taskLockThis, "T-lockThis");
        Thread t2 = new Thread(taskLockObject, "T-lockObj");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("最终 count = " + c.get());
        System.out.println("注意：这里用了两把锁（this 和 lock），所以两段临界区不一定互斥。");
        System.out.println("（你可以在 incLockThis / incLockObject 上打断点观察）");
    }

    // -----------------------------
    // 5) 演示：不同实例的 synchronized 实例方法互不影响
    // -----------------------------
    private static void demoDifferentInstancesNotMutualExclusive() throws InterruptedException {
        System.out.println("\n=== Demo 5: 两个不同实例 -> 两把不同的 this 锁 ===");

        Printer p1 = new Printer("P1");
        Printer p2 = new Printer("P2");

        Thread t1 = new Thread(() -> p1.printSlow("A"), "T1");
        Thread t2 = new Thread(() -> p2.printSlow("B"), "T2");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("你会看到输出交错：因为 p1 和 p2 是不同对象，锁不一样。");
    }

    // -----------------------------
    // 6) 演示：实例锁（this）与类锁（Xxx.class）互不影响
    // -----------------------------
    private static void demoInstanceLockVsClassLock() throws InterruptedException {
        System.out.println("\n=== Demo 6: 实例锁 vs 类锁（两把不同的锁）===");

        Mix m = new Mix();

        Thread t1 = new Thread(m::instanceSync, "T-instance");
        Thread t2 = new Thread(Mix::staticSync, "T-static");

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("你会发现它们可以并发执行：一个锁 this，一个锁 Mix.class。");
    }

    // -----------------------------
    // 工具方法
    // -----------------------------
    private static void sleepSilently(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private static void log(String msg) {
        System.out.printf("[%s] %s%n", Thread.currentThread().getName(), msg);
    }

    // -----------------------------
    // 示例类：synchronized 修饰实例方法
    // -----------------------------
    static class InstanceCounter {
        private int count = 0;

        // synchronized 实例方法：锁 this
        public synchronized void inc() {
            count++;
        }

        public int get() {
            return count;
        }
    }

    // -----------------------------
    // 示例类：synchronized 修饰静态方法
    // -----------------------------
    static class StaticCounter {
        private static int count = 0;

        // synchronized 静态方法：锁 StaticCounter.class
        public static synchronized void inc() {
            count++;
        }

        public static int get() {
            return count;
        }

        public static void reset() {
            count = 0;
        }
    }

    // -----------------------------
    // 示例类：synchronized 代码块（锁 this / 锁专用对象）
    // -----------------------------
    static class BlockCounter {
        private int count = 0;
        private final Object lock = new Object(); // 推荐：专用锁对象（private final）

        public void incLockThis() {
            synchronized (this) { // 锁 this
                count++;
            }
        }

        public void incLockObject() {
            synchronized (lock) { // 锁专用 lock
                count++;
            }
        }

        public int get() {
            // 为了读一致性，这里也用同一把锁保护（你也可以选择 lock 或 this，但要一致）
            synchronized (lock) {
                return count;
            }
        }
    }

    // -----------------------------
    // 示例类：演示不同实例锁不互斥
    // -----------------------------
    static class Printer {
        private final String name;

        Printer(String name) {
            this.name = name;
        }

        // synchronized 实例方法：锁的是当前 Printer 对象（this）
        public synchronized void printSlow(String msg) {
            for (int i = 0; i < 5; i++) {
                System.out.printf("[%s] %s -> %s %d%n",
                        Thread.currentThread().getName(), name, msg, i);
                sleepSilently(30);
            }
        }
    }

    // -----------------------------
    // 示例类：实例锁 vs 类锁
    // -----------------------------
    static class Mix {
        public synchronized void instanceSync() {
            log("enter instanceSync (lock this)");
            sleepSilently(200);
            log("exit  instanceSync");
        }

        public static synchronized void staticSync() {
            log("enter staticSync (lock Mix.class)");
            sleepSilently(200);
            log("exit  staticSync");
        }
    }
}

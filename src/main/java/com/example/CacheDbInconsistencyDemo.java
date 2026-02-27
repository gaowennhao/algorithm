package com.example;

import java.time.LocalTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/**
 * 演示：写数据过程中，如果先 delete cache 再 update db，
 * 可能导致读请求把旧值回填进 cache，造成 cache/db 不一致。
 */
public class CacheDbInconsistencyDemo {

    // 用 Map 模拟 DB 和 Cache（真实情况分别是 MySQL 和 Redis）
    private static final Map<String, String> DB = new ConcurrentHashMap<>();
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        String key = "A";

        // 初始状态：db/cache 都是 old
        DB.put(key, "old");
        CACHE.put(key, "old");

        log("INIT", "DB[A]=" + DB.get(key) + ", CACHE[A]=" + CACHE.get(key));
        log("INIT", "--------------------------------------");

        // 控制并发交错顺序：
        // 1) 写线程删 cache 后放行读线程
        CountDownLatch cacheDeleted = new CountDownLatch(1);
        // 2) 读线程读完 db 并回填 cache 后放行写线程更新 db
        CountDownLatch readerFinishedPopulateCache = new CountDownLatch(1);

        Thread writer = new Thread(() -> {
            try {
                // Step 1: 删除 cache
                log("WRITER", "Step1: delete CACHE[A]");
                CACHE.remove(key);

                // 给你 Debug 用：在这里打断点，观察 CACHE 已经没了，但 DB 还是 old
                cacheDeleted.countDown();

                // 模拟写入延迟（比如业务处理、网络、事务等）
                sleep(200);

                // 等待读线程完成“读db并回填cache”
                readerFinishedPopulateCache.await();

                // Step 3: 更新 DB
                log("WRITER", "Step3: update DB[A] = new");
                DB.put(key, "new");

                // 给你 Debug 用：在这里打断点，观察 DB 已经 new，但 cache 可能被回填成 old
                log("WRITER", "END: DB[A]=" + DB.get(key) + ", CACHE[A]=" + CACHE.get(key));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "writer-thread");

        Thread reader = new Thread(() -> {
            try {
                // 确保发生在“写线程删 cache”之后
                cacheDeleted.await();

                log("READER", "Step2: read A (cache-aside)");

                // cache-aside 读：先查 cache
                String v = CACHE.get(key);
                if (v != null) {
                    log("READER", "CACHE HIT -> " + v);
                    return;
                }

                log("READER", "CACHE MISS -> read DB");
                // 模拟读 DB 延迟
                sleep(100);

                // 读 DB（此时 writer 还没更新，所以读到 old）
                String dbVal = DB.get(key);
                log("READER", "DB VALUE -> " + dbVal);

                // 回填 cache（把 old 写回 cache）
                log("READER", "populate CACHE[A] = " + dbVal);
                CACHE.put(key, dbVal);

                // 给你 Debug 用：在这里打断点，观察 cache 被写回 old
                readerFinishedPopulateCache.countDown();

                log("READER", "END: DB[A]=" + DB.get(key) + ", CACHE[A]=" + CACHE.get(key));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "reader-thread");

        writer.start();
        reader.start();
        writer.join();
        reader.join();

        log("MAIN", "--------------------------------------");
        log("MAIN", "FINAL STATE: DB[A]=" + DB.get(key) + ", CACHE[A]=" + CACHE.get(key));

        log("MAIN", "Now do a normal read again (should hit cache):");
        String readAgain = readCacheAside(key);
        log("MAIN", "readAgain=" + readAgain + "  (注意：这里很可能读到 old，但 DB 已经是 new)");
    }

    /**
     * 标准 cache-aside 读：cache miss -> db -> 回填 cache
     */
    private static String readCacheAside(String key) {
        String v = CACHE.get(key);
        if (v != null) return v;

        String dbVal = DB.get(key);
        CACHE.put(key, dbVal);
        return dbVal;
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private static void log(String who, String msg) {
        System.out.printf("%s [%s] %s%n", LocalTime.now(), who, msg);
    }
}

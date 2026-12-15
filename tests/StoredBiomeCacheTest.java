package cc.unilock.dragonfixes.compat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class StoredBiomeCacheTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void concurrentSaves() throws Exception {
        StoredBiomeCache cache = new StoredBiomeCache();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            Future<?>[] results = new Future<?>[4];
            for (int i = 0; i < results.length; i++) {
                final int offset = i;
                results[i] = workers.submit(() -> {
                    start.await();
                    for (int save = 1 + offset; save <= 4000; save += 4) {
                        char[] snapshot = new char[256];
                        snapshot[0] = (char) save;
                        cache.put(save, -20, 15, snapshot);
                        char[] observed = cache.get(save, -20, 15);
                        check(observed == null || observed[0] == save, "crossed save revisions");
                        cache.put(save - 1, -20, 15, new char[256]);
                    }
                    return null;
                });
            }
            start.countDown();
            for (Future<?> result : results) result.get(10, TimeUnit.SECONDS);
            check(cache.get(4000, -20, 15)[0] == 4000, "late writer discarded newest snapshot");
        } finally {
            workers.shutdownNow();
        }
    }

    public static void main(String[] args) throws Exception {
        concurrentSaves();
        byte[] extended = new byte[512];
        byte[] legacy = new byte[512];
        byte[] vanilla = new byte[256];
        for (int i = 0; i < 256; i++) {
            int id = i == 255 ? 65535 : (i * 259) & 65535;
            extended[2 * i] = (byte) id;
            extended[2 * i + 1] = (byte) (id >>> 8);
            legacy[i] = (byte) id;
            legacy[i + 256] = (byte) (id >>> 8);
            vanilla[i] = (byte) id;
        }
        char[] a = StoredBiomeIds.decodeAll(extended, 2);
        char[] b = StoredBiomeIds.decodeAll(legacy, 1);
        char[] c = StoredBiomeIds.decodeAll(vanilla, 0);
        for (int i = 0; i < 256; i++) {
            check(StoredBiomeIds.unpack(a, i) == StoredBiomeIds.extended(extended, i), "extended");
            check(StoredBiomeIds.unpack(b, i) == StoredBiomeIds.legacy(legacy, i), "legacy");
            check(StoredBiomeIds.unpack(c, i) == StoredBiomeIds.vanilla(vanilla, i), "vanilla");
        }
        check(StoredBiomeIds.decodeAll(new byte[255], 0) == null, "bad length");
        check(StoredBiomeIds.decodeAll(new byte[512], 3) == null, "bad format");

        StoredBiomeCache cache = new StoredBiomeCache();
        cache.put(1, -1, 1, a);
        cache.put(1, 1, -1, b);
        check(cache.get(1, -1, 1) == a && cache.get(1, 1, -1) == b, "signed keys");
        check(cache.get(2, -1, 1) == null, "revision invalidation");
        cache.put(1, -1, 1, a);
        check(cache.get(2, -1, 1) == null, "stale insert");
        cache.put(2, -1, 1, a);
        check(cache.get(1, -1, 1) == null, "stale lookup");
        check(cache.get(2, -1, 1) == a, "stale lookup did not invalidate newer data");
        for (int i = 0; i < StoredBiomeCache.LIMIT - 1; i++) cache.put(2, i, 0, b);
        check(cache.get(2, -1, 1) == a, "touch recent entry");
        cache.put(2, 999, 0, c);
        check(cache.get(2, 0, 0) == null && cache.get(2, -1, 1) == a, "LRU eviction");
        check(new StoredBiomeCache().get(2, -1, 1) == null, "loader isolation");
        System.out.println("Stored biome cache parity and invalidation passed");
    }
}

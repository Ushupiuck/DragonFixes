package cc.unilock.dragonfixes.compat;

public final class StoredBiomeCacheTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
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

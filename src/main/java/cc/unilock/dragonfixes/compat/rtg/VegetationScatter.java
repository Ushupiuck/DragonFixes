package cc.unilock.dragonfixes.compat.rtg;

import java.util.Random;

/** Historical triangular offsets with bounded work and no repeated world queries. */
public final class VegetationScatter {
    private VegetationScatter() {}

    @FunctionalInterface
    public interface Placement {
        void tryPlace(int x, int y, int z);
    }

    public static void scatter(Random random, int x, int y, int z, int attempts, int radius, Placement placement) {
        attempts = Math.max(1, Math.min(128, attempts));
        radius = Math.max(1, Math.min(8, radius));
        int width = radius * 2 - 1;
        // One bit per possible offset; at radius 8 this is just 25 longs.
        long[] visited = attempts > 1 ? new long[(width * width * 7 + 63) >>> 6] : null;
        for (int i = 0; i < attempts; i++) {
            int dx = random.nextInt(radius) - random.nextInt(radius);
            int dy = random.nextInt(4) - random.nextInt(4);
            int dz = random.nextInt(radius) - random.nextInt(radius);
            int targetY = y + dy;
            if (targetY < 0 || targetY > 255) continue;
            if (visited != null) {
                int index = ((dx + radius - 1) * 7 + dy + 3) * width + dz + radius - 1;
                int word = index >>> 6;
                long mask = 1L << (index & 63);
                if ((visited[word] & mask) != 0L) continue;
                visited[word] |= mask;
            }
            // All candidate draws still occur, even for duplicate offsets.
            placement.tryPlace(x + dx, targetY, z + dz);
        }
    }
}

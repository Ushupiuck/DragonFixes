package cc.unilock.dragonfixes.compat.battletowers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Seeded pentagons and octagons with local deterministic greedy separation. */
public final class TowerPentagons {
    public static final int RADIUS_STEP = 816;
    public static final int RETRY_CHUNKS = 10;
    public static final int MIN_SEPARATION = 600;
    public static final int POSITION_JITTER = 320;
    private static final double ROUNDING_REACH = Math.sqrt(128) + 1;
    private static final int LIMIT = 30000000;
    private static final int CELL = (MIN_SEPARATION + 15) / 16;
    private static final int CACHE_LIMIT = 2048;
    private final long seed;
    private final Shape pentagon;
    private final Shape octagon;
    private final int colorOffset;
    private final Map<Long, List<Long>> cache = new LinkedHashMap<>(128, 0.75F, true);

    public TowerPentagons(long seed, int dimension) {
        this.seed = mix(seed ^ (0x9e3779b97f4a7c15L * dimension) ^ 0x4254544f57455253L);
        double phase = unit(this.seed) * 2 * Math.PI;
        pentagon = new Shape(5, phase);
        octagon = new Shape(8, phase + Math.PI / 8);
        colorOffset = (int) (this.seed & 3);
    }

    public static int sides(int ring) {
        return (ring & 1) == 0 ? 8 : 5;
    }

    public static int slotsPerSide(int ring) {
        return (ring & 1) == 0 ? Math.max(1, (int) Math.round(5.0 * ring / 8)) : ring;
    }

    public int[] candidate(int ring, int side, int slot) {
        if (ring < 1 || side < 0 || side >= sides(ring) || slot < 0 || slot >= slotsPerSide(ring)) {
            throw new IllegalArgumentException("Invalid polygon slot");
        }
        long key = ((ring & 1) == 0 ? octagon : pentagon).candidate(ring, side, slot);
        return new int[] {x(key), z(key)};
    }

    public boolean isRawPrimary(int cx, int cz) {
        if (!inBounds(cx, cz)) return false;
        double x = 16.0 * cx + 8;
        double z = 16.0 * cz + 8;
        return pentagon.matches(cx, cz, x, z, 1) || octagon.matches(cx, cz, x, z, 0);
    }

    public synchronized boolean isPrimary(int cx, int cz) {
        return isRawPrimary(cx, cz)
                && acceptedCell(Math.floorDiv(cx, CELL), Math.floorDiv(cz, CELL)).contains(key(cx, cz));
    }

    // Four cell colors: same-color cells cannot conflict; lower numeric colors
    // have priority. Recursion is at most four levels. Within each cell, use
    // seeded candidate order. Only accepted candidates exclude other candidates.
    private List<Long> acceptedCell(int cx, int cz) {
        long cellKey = key(cx, cz);
        List<Long> cached = cache.get(cellKey);
        if (cached != null) return cached;
        List<Long> neighbors = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (color(cx + dx, cz + dz) < color(cx, cz)) {
                    neighbors.addAll(acceptedCell(cx + dx, cz + dz));
                }
            }
        }
        Set<Long> raw = new HashSet<>();
        pentagon.collect(cx, cz, 1, raw);
        octagon.collect(cx, cz, 0, raw);
        List<Long> candidates = new ArrayList<>(raw);
        candidates.sort((a, b) -> Long.compareUnsigned(mix(seed ^ a), mix(seed ^ b)));
        List<Long> accepted = new ArrayList<>();
        for (long candidate : candidates) {
            if (!conflicts(candidate, neighbors) && !conflicts(candidate, accepted)) accepted.add(candidate);
        }
        cache.put(cellKey, accepted);
        if (cache.size() > CACHE_LIMIT) cache.remove(cache.keySet().iterator().next());
        return accepted;
    }

    private int color(int x, int z) {
        return ((x & 1) | ((z & 1) << 1)) ^ colorOffset;
    }

    private static boolean conflicts(long candidate, List<Long> others) {
        for (long other : others) if (tooClose(candidate, other)) return true;
        return false;
    }

    private static boolean tooClose(long a, long b) {
        long dx = 16L * (x(a) - (long) x(b));
        long dz = 16L * (z(a) - (long) z(b));
        return dx * dx + dz * dz < (long) MIN_SEPARATION * MIN_SEPARATION;
    }

    public synchronized boolean retryClear(int sx, int sz, int rx, int rz) {
        if (!inBounds(rx, rz) || isRawPrimary(rx, rz)) return false;
        int cx = Math.floorDiv(rx, CELL);
        int cz = Math.floorDiv(rz, CELL);
        long source = key(sx, sz);
        long retry = key(rx, rz);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (long other : acceptedCell(cx + dx, cz + dz)) {
                    if (other != source && tooClose(retry, other)) return false;
                }
            }
        }
        return true;
    }

    // A separate random stream, evaluated only at the final placement gate.
    // Never reroll a skipped site on another visit or consume the world's RNG.
    public boolean skipPlacement(int cx, int cz, int percent) {
        if (percent <= 0) return false;
        if (percent >= 100) return true;
        return unit(mix(seed ^ key(cx, cz) ^ 0x534b4950544f5745L)) < percent / 100.0;
    }

    public int[] retry(int cx, int cz) {
        double angle = unit(mix(seed ^ key(cx, cz) ^ 0x52455452594c4f4eL)) * 2 * Math.PI;
        return new int[] {cx + (int) Math.round(RETRY_CHUNKS * Math.cos(angle)),
                cz + (int) Math.round(RETRY_CHUNKS * Math.sin(angle))};
    }

    private final class Shape {
        final int sides;
        final double apothem;
        final double[] vx;
        final double[] vz;
        final double[] normalX, normalZ;
        final double edgeLength;

        Shape(int sides, double phase) {
            this.sides = sides;
            apothem = Math.cos(Math.PI / sides);
            vx = new double[sides];
            vz = new double[sides];
            normalX = new double[sides];
            normalZ = new double[sides];
            edgeLength = 2 * Math.sin(Math.PI / sides);
            for (int i = 0; i < sides; i++) {
                double angle = phase + i * 2 * Math.PI / sides;
                vx[i] = Math.cos(angle);
                vz[i] = Math.sin(angle);
            }
            for (int i = 0; i < sides; i++) {
                int next = (i + 1) % sides;
                normalX[i] = (vx[i] + vx[next]) / (2 * apothem);
                normalZ[i] = (vz[i] + vz[next]) / (2 * apothem);
            }
        }

        double gauge(double x, double z) {
            double result = Double.NEGATIVE_INFINITY;
            for (int side = 0; side < sides; side++) {
                result = Math.max(result, normalX[side] * x + normalZ[side] * z);
            }
            return result / apothem;
        }

        long candidate(int ring, int side, int slot) {
            int next = (side + 1) % sides;
            double radius = ring * (double) RADIUS_STEP;
            double fraction = (double) slot / slotsPerSide(ring);
            // Independent, seeded displacement uniformly distributed over a disk.
            // Identify the slot before rounding, so neighboring chunk queries agree.
            long id = mix(seed ^ ((long) ring << 32) ^ ((long) side << 24) ^ slot
                    ^ 0x4a4954544552534cL);
            double angle = unit(id) * 2 * Math.PI;
            double distance = POSITION_JITTER * Math.sqrt(unit(mix(id ^ 0x5241444955534c4fL)));
            return key(chunk(radius * (vx[side] + (vx[next] - vx[side]) * fraction)
                            + distance * Math.cos(angle)),
                    chunk(radius * (vz[side] + (vz[next] - vz[side]) * fraction)
                            + distance * Math.sin(angle)));
        }

        double projectedSlot(int ring, int side, double x, double z) {
            int next = (side + 1) % sides;
            double radius = ring * (double) RADIUS_STEP;
            double dx = vx[next] - vx[side];
            double dz = vz[next] - vz[side];
            return ((x - vx[side] * radius) * dx + (z - vz[side] * radius) * dz)
                    * slotsPerSide(ring) / (radius * (dx * dx + dz * dz));
        }

        boolean matches(int cx, int cz, double x, double z, int parity) {
            double g = gauge(x, z);
            double reach = POSITION_JITTER + ROUNDING_REACH;
            double band = reach / apothem;
            int low = Math.max(1, (int) Math.ceil((g - band) / RADIUS_STEP));
            int high = (int) Math.floor((g + band) / RADIUS_STEP);
            for (int ring = low; ring <= high; ring++) {
                if ((ring & 1) != parity) continue;
                int slots = slotsPerSide(ring);
                double step = edgeLength * ring * RADIUS_STEP / slots;
                int half = (int) Math.ceil(reach / step) + 1;
                double edgeDistance = ring * RADIUS_STEP * apothem;
                for (int side = 0; side < sides; side++) {
                    // Even an infinite edge cannot reach this query after jitter and rounding.
                    if (Math.abs(normalX[side] * x + normalZ[side] * z - edgeDistance) > reach) continue;
                    int slot = (int) Math.round(projectedSlot(ring, side, x, z));
                    for (int i = Math.max(0, slot - half); i <= Math.min(slots - 1, slot + half); i++) {
                        if (candidate(ring, side, i) == key(cx, cz)) return true;
                    }
                }
            }
            return false;
        }

        void collect(int cx, int cz, int parity, Set<Long> result) {
            int minX = cx * CELL;
            int minZ = cz * CELL;
            double x = 16.0 * minX + 8.0 * CELL;
            double z = 16.0 * minZ + 8.0 * CELL;
            double reach = Math.sqrt(2) * 8 * CELL + POSITION_JITTER + ROUNDING_REACH;
            double g = gauge(x, z);
            double band = reach / apothem;
            int low = Math.max(1, (int) Math.ceil((g - band) / RADIUS_STEP));
            int high = (int) Math.floor((g + band) / RADIUS_STEP);
            for (int ring = low; ring <= high; ring++) {
                if ((ring & 1) != parity) continue;
                int slots = slotsPerSide(ring);
                double step = edgeLength * ring * RADIUS_STEP / slots;
                int half = (int) Math.ceil(reach / step) + 1;
                double edgeDistance = ring * RADIUS_STEP * apothem;
                for (int side = 0; side < sides; side++) {
                    // Even an infinite edge cannot reach this query after jitter and rounding.
                    if (Math.abs(normalX[side] * x + normalZ[side] * z - edgeDistance) > reach) continue;
                    int middle = (int) Math.round(projectedSlot(ring, side, x, z));
                    for (int slot = Math.max(0, middle - half); slot <= Math.min(slots - 1, middle + half); slot++) {
                        long candidate = candidate(ring, side, slot);
                        int px = x(candidate);
                        int pz = z(candidate);
                        if (px >= minX && px < minX + CELL && pz >= minZ && pz < minZ + CELL
                                && inBounds(px, pz)) result.add(candidate);
                    }
                }
            }
        }
    }

    private static boolean inBounds(int x, int z) {
        return Math.abs(16L * x + 8) < LIMIT - 16 && Math.abs(16L * z + 8) < LIMIT - 16;
    }

    private static int chunk(double block) {
        return (int) Math.floor(block / 16);
    }

    private static int x(long key) {
        return (int) (key >> 32);
    }

    private static int z(long key) {
        return (int) key;
    }

    public static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static long mix(long x) {
        x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
        x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
        return x ^ (x >>> 31);
    }

    private static double unit(long x) {
        return (x >>> 11) * 0x1.0p-53;
    }
}

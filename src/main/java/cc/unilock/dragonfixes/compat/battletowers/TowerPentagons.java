package cc.unilock.dragonfixes.compat.battletowers;

/** Seeded alternating regular and inverted pentagons, with n candidate slots per side on ring n. */
public final class TowerPentagons {
    public static final int RADIUS_STEP = 816;
    public static final int RETRY_CHUNKS = 10;
    private static final int LIMIT = 30000000;
    private static final double APOTHEM_RATIO = Math.cos(Math.PI / 5);
    private final long seed;
    private final double[] vx = new double[5];
    private final double[] vz = new double[5];

    public TowerPentagons(long seed, int dimension) {
        this.seed = mix(seed ^ (0x9e3779b97f4a7c15L * dimension) ^ 0x4254544f57455253L);
        double phase = unit(this.seed) * 2 * Math.PI;
        for (int i = 0; i < 5; i++) {
            double angle = phase + i * 2 * Math.PI / 5;
            vx[i] = Math.cos(angle);
            vz[i] = Math.sin(angle);
        }
    }

    public boolean isPrimary(int chunkX, int chunkZ) {
        long x = 16L * chunkX + 8;
        long z = 16L * chunkZ + 8;
        if (Math.abs(x) >= LIMIT - 16 || Math.abs(z) >= LIMIT - 16) return false;
        return matchesOrientation(chunkX, chunkZ, x, z, 1)
                || matchesOrientation(chunkX, chunkZ, x, z, -1);
    }

    private boolean matchesOrientation(int chunkX, int chunkZ, long x, long z, int orientation) {
        double gauge = Double.NEGATIVE_INFINITY;
        for (int side = 0; side < 5; side++) {
            int next = (side + 1) % 5;
            // Midpoint of unit-circle edge is the outward normal times apothem.
            double projection = ((vx[side] + vx[next]) * x + (vz[side] + vz[next]) * z)
                    * orientation / (2 * APOTHEM_RATIO * APOTHEM_RATIO);
            gauge = Math.max(gauge, projection);
        }
        int ring = (int) Math.round(gauge / RADIUS_STEP);
        // Chunk-center rounding moves a point by at most sqrt(128) blocks.
        if (ring < 1 || orientation != orientation(ring)
                || Math.abs(gauge - ring * (double) RADIUS_STEP) > 16) return false;
        // Inverse edge projection finds the nearby slot directly, even millions
        // of blocks from origin. Never enumerate the full pentagon.
        for (int side = 0; side < 5; side++) {
            int next = (side + 1) % 5;
            double ax = orientation * vx[side] * ring * RADIUS_STEP;
            double az = orientation * vz[side] * ring * RADIUS_STEP;
            double dx = orientation * (vx[next] - vx[side]) * RADIUS_STEP;
            double dz = orientation * (vz[next] - vz[side]) * RADIUS_STEP;
            int slot = (int) Math.round(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz));
            for (int i = Math.max(0, slot - 1); i <= Math.min(ring - 1, slot + 1); i++) {
                if (chunk(ax + i * dx) == chunkX && chunk(az + i * dz) == chunkZ) return true;
            }
        }
        return false;
    }

    public int[] candidate(int ring, int side, int slot) {
        if (ring < 1 || side < 0 || side >= 5 || slot < 0 || slot >= ring) {
            throw new IllegalArgumentException("Invalid pentagon slot");
        }
        int next = (side + 1) % 5;
        int orientation = orientation(ring);
        double x = orientation * vx[side] * ring * RADIUS_STEP + orientation * (vx[next] - vx[side]) * RADIUS_STEP * slot;
        double z = orientation * vz[side] * ring * RADIUS_STEP + orientation * (vz[next] - vz[side]) * RADIUS_STEP * slot;
        return new int[] {chunk(x), chunk(z)};
    }

    private static int orientation(int ring) {
        return (ring & 1) == 0 ? -1 : 1;
    }

    public int[] retry(int chunkX, int chunkZ) {
        double angle = unit(mix(seed ^ key(chunkX, chunkZ) ^ 0x52455452594c4f4eL)) * 2 * Math.PI;
        return new int[] {chunkX + (int) Math.round(RETRY_CHUNKS * Math.cos(angle)),
                chunkZ + (int) Math.round(RETRY_CHUNKS * Math.sin(angle))};
    }

    private static int chunk(double block) {
        return (int) Math.floor(block / 16);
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

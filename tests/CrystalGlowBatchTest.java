import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import cc.unilock.dragonfixes.compat.client.CrystalGlowBatch;
import net.minecraft.client.renderer.Tessellator;

public final class CrystalGlowBatchTest {
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    // Independent mapping from the canonical top face to each mounting direction.
    private static double[] expected(int side, double[] vertex) {
        double x = vertex[0], y = vertex[1], z = vertex[2], u = vertex[3], v = vertex[4];
        switch (side) {
            case 0: return new double[] {x, 1-y, z, u, v};
            case 1: return new double[] {x, y, z, u, v};
            case 2: return new double[] {x, z, 1-y, u, v};
            case 3: return new double[] {x, z, y, u, v};
            case 4: return new double[] {1-y, x, z, u, v};
            case 5: return new double[] {y, x, z, u, v};
            default: throw new AssertionError();
        }
    }

    private static void pass(CrystalGlowBatch batch, Random random, int side, int count) {
        List<double[]> actual = Tessellator.instance.draws.get();
        actual.clear();
        double[][] input = new double[count][5];
        for (double[] v : input) {
            for (int i = 0; i < v.length; i++) v[i] = random.nextDouble();
            batch.addVertexWithUV(v[0], v[1], v[2], v[3], v[4]);
        }
        switch (side) {
            case 0: batch.invertY(); break;
            case 2: batch.rotateYtoZ(); batch.invertZ(); break;
            case 3: batch.rotateYtoZ(); break;
            case 4: batch.rotateYtoX(); batch.invertX(); break;
            case 5: batch.rotateYtoX(); break;
        }
        batch.render();
        check(actual.size() == count, "vertex count");
        boolean reversed = side == 0 || side == 3 || side == 5;
        for (int i = 0; i < count; i++) {
            double[] ref = expected(side, input[reversed ? count-1-i : i]);
            check(Arrays.equals(actual.get(i), ref), "position, winding or UV changed on side " + side);
        }
    }

    private static void worker(int seed) {
        Random random = new Random(seed);
        for (int frame = 0; frame < 64; frame++) {
            for (int side = 0; side < 6; side++) {
                CrystalGlowBatch batch = CrystalGlowBatch.acquire();
                pass(batch, random, side, 44);
                CrystalGlowBatch nested = CrystalGlowBatch.acquire();
                check(nested != batch, "nested alias");
                pass(nested, random, side, 92);
                nested.release();
                batch.clear();
                pass(batch, random, side, 44);
                batch.release();
                CrystalGlowBatch reused = CrystalGlowBatch.acquire();
                check(reused == batch, "did not recycle worker buffer");
                pass(reused, random, 1, 0);
                reused.release();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            Future<?>[] results = new Future<?>[4];
            for (int i = 0; i < results.length; i++) {
                final int seed = i;
                results[i] = pool.submit(() -> worker(seed));
            }
            for (Future<?> result : results) result.get(20, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        System.out.println("Crystal Glow passed for six orientations, both passes, nested draws and four workers");
    }
}

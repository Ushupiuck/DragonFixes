package cc.unilock.dragonfixes.compat.client;

import java.util.Arrays;

import Reika.DragonAPI.Instantiable.Rendering.TessellatorVertexList;
import net.minecraft.client.renderer.Tessellator;

/**
 * Scratch space for CrystalGlowRenderer's two UV-only passes. The renderer still
 * supplies the geometry, atlas UVs, translation and brightness for every draw.
 * Only the no-argument (zero origin) vertex list in this renderer is replaced.
 */
public final class CrystalGlowBatch extends TessellatorVertexList {
    private static final ThreadLocal<CrystalGlowBatch> SPARE = new ThreadLocal<>();
    private static final int STRIDE = 5;
    private double[] vertices = new double[44 * STRIDE];
    private int end;
    private boolean reversed;

    private CrystalGlowBatch() {}

    public static CrystalGlowBatch acquire() {
        CrystalGlowBatch batch = SPARE.get();
        if (batch == null) return new CrystalGlowBatch();
        // Detach while in use. A nested render cannot overwrite its caller's vertices.
        SPARE.set(null);
        return batch;
    }

    public void release() {
        clear();
        SPARE.set(this);
    }

    @Override
    public void clear() {
        end = 0;
        reversed = false;
    }

    @Override
    public void addVertexWithUV(double x, double y, double z, double u, double v) {
        if (end == vertices.length) vertices = Arrays.copyOf(vertices, end * 2);
        vertices[end++] = x;
        vertices[end++] = y;
        vertices[end++] = z;
        vertices[end++] = u;
        vertices[end++] = v;
    }

    // DragonAPI reverses the entire vertex order after each reflection or axis swap.
    // Defer the reversal until emission. Each pass builds first, then transforms.
    private void reflect(int axis) {
        for (int i = axis; i < end; i += STRIDE) vertices[i] = 1.0 - vertices[i];
        reversed = !reversed;
    }

    private void swapY(int axis) {
        for (int i = 0; i < end; i += STRIDE) {
            double other = vertices[i + axis];
            vertices[i + axis] = vertices[i + 1];
            vertices[i + 1] = other;
        }
        reversed = !reversed;
    }

    @Override public void invertX() { reflect(0); }
    @Override public void invertY() { reflect(1); }
    @Override public void invertZ() { reflect(2); }
    @Override public void rotateYtoX() { swapY(0); }
    @Override public void rotateYtoZ() { swapY(2); }

    @Override
    public void render() {
        // Use the same tessellator as the surrounding renderer. Never start or flush
        // a chunk batch here, and never retain a tessellator across passes or workers.
        Tessellator sink = Tessellator.instance;
        int step = reversed ? -STRIDE : STRIDE;
        int i = reversed ? end - STRIDE : 0;
        for (int remaining = end; remaining > 0; remaining -= STRIDE, i += step) {
            sink.addVertexWithUV(vertices[i], vertices[i + 1], vertices[i + 2], vertices[i + 3], vertices[i + 4]);
        }
    }
}

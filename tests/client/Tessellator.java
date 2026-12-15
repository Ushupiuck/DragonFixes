package net.minecraft.client.renderer;

import java.util.ArrayList;
import java.util.List;

// Capture the vertex stream in place of submitting quads to OpenGL.
public final class Tessellator {
    public static final Tessellator instance = new Tessellator();
    public final ThreadLocal<List<double[]>> draws = ThreadLocal.withInitial(ArrayList::new);

    public void addVertexWithUV(double x, double y, double z, double u, double v) {
        draws.get().add(new double[] {x, y, z, u, v});
    }
}

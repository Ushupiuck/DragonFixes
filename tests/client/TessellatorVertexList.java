package Reika.DragonAPI.Instantiable.Rendering;

// Headless signature fixture. The actual mod build compiles against DragonAPI.
public abstract class TessellatorVertexList {
    public abstract void addVertexWithUV(double x, double y, double z, double u, double v);
    public abstract void clear();
    public abstract void invertX();
    public abstract void invertY();
    public abstract void invertZ();
    public abstract void rotateYtoX();
    public abstract void rotateYtoZ();
    public abstract void render();
}

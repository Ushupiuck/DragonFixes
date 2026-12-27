package cc.unilock.dragonfixes.asm.dragonapi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public class MultiMapNbtCompatTest {
    private static final String MAP = "Reika.DragonAPI.Instantiable.Data.Maps.MultiMap";

    @Test
    public void registryCanLoadBeforeMinecraftNbt() throws Exception {
        // Read the real DragonAPI dependency as bytes so the parent loader
        // cannot pre-verify the class before our transformer sees it.
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = getClass().getResourceAsStream("/" + MAP.replace('.', '/') + ".class")) {
            assertNotNull("DragonAPI MultiMap missing from test runtime", in);
            byte[] chunk = new byte[4096];
            int count;
            while ((count = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, count);
            }
        }

        byte[] original = buffer.toByteArray();
        MultiMapNbtCompatASM transformer = new MultiMapNbtCompatASM();
        assertSame(original, transformer.transform(MAP, MAP + "$CollectionType", original));
        byte[] patched = transformer.transform(MAP, MAP, original);
        assertNotSame(original, patched);
        assertSame(patched, transformer.transform(MAP, MAP, patched));

        new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if ("net.minecraft.nbt.NBTTagCompound".equals(name)) {
                    throw new AssertionError("Early NBTTagCompound load during DragonAPI registry setup");
                }
                return super.loadClass(name, resolve);
            }

            void constructRegistry() throws ReflectiveOperationException {
                defineClass(MAP, patched, 0, patched.length).getConstructor().newInstance();
            }
        }.constructRegistry();
    }
}

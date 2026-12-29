package cc.unilock.dragonfixes.asm.dragonapi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class MultiMapNbtCompatTest {
    private static final String MAP = "Reika.DragonAPI.Instantiable.Data.Maps.MultiMap";

    private enum Legacy { CHANGE_MAX_NETWORK_NBT_SIZE_LIMIT }
    private enum Fixed { CHANGE_MAX_NETWORK_NBT_SIZE_LIMIT, TRACK_NETWORK_NBT_COMPOUND_SIZE }

    private static ClassLoader hodgepodge(Class<?> registry) {
        return new ClassLoader(null) {
            @Override
            public URL getResource(String name) {
                if (!name.endsWith("/MixinNBTTagCompound_SizeTracking.class") && !name.endsWith("/Mixins.class")) {
                    return null;
                }
                return registry.getResource("/" + registry.getName().replace('.', '/') + ".class");
            }
        };
    }

    @Test
    public void onlyLegacyCompoundTrackingNeedsThePatch() {
        assertFalse(MultiMapNbtCompatASM.needsWorkaround(new ClassLoader(null) {}));
        assertTrue(MultiMapNbtCompatASM.needsWorkaround(hodgepodge(Legacy.class)));
        assertFalse(MultiMapNbtCompatASM.needsWorkaround(hodgepodge(Fixed.class)));
    }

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
        byte[] patched = MultiMapNbtCompatASM.deferNbtChecks(original);
        assertNotSame(original, patched);
        assertSame(patched, MultiMapNbtCompatASM.deferNbtChecks(patched));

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

package cc.unilock.dragonfixes.compat;

import cc.unilock.dragonfixes.DragonFixes;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.tileentity.TileEntity;

/**
 * ProjectRed gates are parts inside a TileMultipart, not TileEntities.
 * Keep the original six exclusions, but evaluate each container's live
 * contents rather than caching a decision against the container class.
 */
public final class ProjectRedAcceleratorCompat {
    private ProjectRedAcceleratorCompat() {}

    static final class Access {
        final Class<?> multipart;
        final Class<?> gate;
        final MethodHandle parts;
        final MethodHandle subId;

        Access(Class<?> multipart, Class<?> gate) throws ReflectiveOperationException {
            this.multipart = multipart;
            this.gate = gate;
            // FMP 2.1's Scala view is a legacy shim. Use the Java list on both generations.
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            parts = lookup.findVirtual(multipart, "jPartList", MethodType.methodType(List.class))
                    .asType(MethodType.methodType(List.class, Object.class));
            subId = lookup.findVirtual(gate, "subID", MethodType.methodType(int.class))
                    .asType(MethodType.methodType(int.class, Object.class));
        }

        boolean containsProtectedGate(Object tile) throws Throwable {
            // Adding or removing a part replaces the list in FMP 2.1.
            List<?> current = (List<?>) parts.invokeExact(tile);
            for (int i = 0, size = current.size(); i < size; i++) {
                Object part = current.get(i);
                if (gate.isInstance(part) && isProtectedGate((int) subId.invokeExact(part))) return true;
            }
            return false;
        }
    }

    private static final class Integration {
        static final Access ACCESS = resolve();
    }
    private static boolean lookupFailureLogged;

    private static Access resolve() {
        try {
            ClassLoader loader = Launch.classLoader;
            Access access = new Access(Class.forName("codechicken.multipart.TileMultipart", false, loader),
                    Class.forName("mrtjp.projectred.integration.GatePart", false, loader));
            DragonFixes.LOGGER.info("ProjectRed accelerator compatibility: using live multipart gate exclusions");
            return access;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            DragonFixes.LOGGER.warn("Unable to resolve ProjectRed multipart gate API; leaving legacy accelerator registrations intact", e);
            return null;
        }
    }

    public static boolean replacesLegacyRegistration(String name) {
        if (Integration.ACCESS == null) return false;
        switch (name) {
            case "mrtjp.projectred.integration.Timer":
            case "mrtjp.projectred.integration.Sequencer":
            case "mrtjp.projectred.integration.Repeater":
            case "mrtjp.projectred.integration.PulseFormer":
            case "mrtjp.projectred.integration.StateCell":
            case "mrtjp.projectred.integration.Synchronizer":
                return true;
            default:
                return false;
        }
    }

    /**
     * GateDefinition ordinals in ProjectRed 4.13.4-GTNH, matching the
     * six gate item metadata values in ChromatiCraft's original blacklist.
     */
    static boolean isProtectedGate(int id) {
        switch (id) {
            case 9:  // Pulse
            case 10: // Repeater
            case 17: // Timer
            case 18: // Sequencer
            case 20: // State Cell
            case 21: // Synchronizer
                return true;
            default:
                return false;
        }
    }

    public static boolean containsProtectedGate(TileEntity tile) {
        Access access = Integration.ACCESS;
        if (access == null || tile == null || tile.isInvalid() || !access.multipart.isInstance(tile)) {
            return false;
        }
        try {
            return access.containsProtectedGate(tile);
        } catch (Throwable e) {
            if (e instanceof Error && !(e instanceof LinkageError)) throw (Error) e;
            // Do not accelerate a container we cannot safely inspect.
            if (!lookupFailureLogged) {
                lookupFailureLogged = true;
                DragonFixes.LOGGER.warn("Unable to inspect a multipart accelerator target; refusing extra ticks for that target", e);
            }
            return true;
        }
    }
}

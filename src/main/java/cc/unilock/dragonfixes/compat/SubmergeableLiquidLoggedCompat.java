package cc.unilock.dragonfixes.compat;

import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.gtnewhorizons.liquidlogged.api.FluidHolderPredicate;
import com.gtnewhorizons.liquidlogged.api.IFluidHolder;
import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;

import Reika.DragonAPI.Interfaces.Block.Submergeable;
import cc.unilock.dragonfixes.DragonFixes;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameData;

/** Reika decides where water can coexist with a block. LiquidLogged owns the actual fluid. */
public final class SubmergeableLiquidLoggedCompat {

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();
    private static volatile FluidLookup lookup;

    @FunctionalInterface
    private interface FluidLookup {

        Fluid get(IBlockAccess world, int x, int y, int z);
    }

    private SubmergeableLiquidLoggedCompat() {}

    public static void register() {
        if (!Loader.isModLoaded("liquidlogged") || !Loader.isModLoaded("DragonAPI")
            || !REGISTERED.compareAndSet(false, true)) {
            return;
        }
        try {
            int count = Bridge.register();
            DragonFixes.LOGGER.info("Registered {} Reika Submergeable blocks as water holders in LiquidLogged", count);
        } catch (LinkageError | RuntimeException e) {
            DragonFixes.LOGGER.warn("Unable to register optional LiquidLogged/Submergeable bridge", e);
        }
    }

    // Keep the optional API out of the outer class's linkage. One stateless
    // predicate covers all registered blocks without a proxy or boxed coordinates.
    private static final class Bridge {

        static int register() {
            lookup = LiquidLoggedAPI::getFluid;
            FluidHolderPredicate predicate = (world, x, y, z, block, meta, fluid) -> {
                if (fluid != FluidRegistry.WATER) return null;
                return ((Submergeable) block).isSubmergeable(world, x, y, z);
            };
            int count = 0;
            for (Object candidate : GameData.getBlockRegistry()) {
                if (candidate instanceof Block && candidate instanceof Submergeable
                    && !(candidate instanceof IFluidHolder)) {
                    LiquidLoggedAPI.registerPredicate((Block) candidate, predicate);
                    count++;
                }
            }
            return count;
        }
    }

    /** Only consult the stored fluid for a Reika block that wants to draw water. */
    public static boolean hasStoredFluid(IBlockAccess world, int x, int y, int z) {
        FluidLookup getter = lookup;
        if (getter == null) return false;
        try {
            return getter.get(world, x, y, z) != null;
        } catch (RuntimeException | LinkageError e) {
            // Fall back to Reika's visual water when an optional access cannot read this cell.
            return false;
        }
    }
}

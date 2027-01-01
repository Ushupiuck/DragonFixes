package cc.unilock.dragonfixes.compat;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cc.unilock.dragonfixes.DragonFixes;

/**
 * AE2's optional item CSV exporter runs during FMLInitializationEvent and
 * enumerates ItemBlock.getSubItems on a background thread. This can trigger
 * ChromatiCraft's circular research-class initializers before ChromatiCraft
 * initializes them on the main thread, permanently marking a class erroneous.
 *
 * Delay only this service until FMLLoadCompleteEvent. Keep the original
 * Thread/ExportProcess, caching, and CSV generation entirely unchanged.
 */
public final class AE2CSVExportBridge {
    private static final Queue<Thread> DEFERRED = new ArrayDeque<>();
    private static boolean loadComplete;
    private static final Set<String> WARNED_NAMES = new HashSet<>();
    private static final int WARNING_LIMIT = 8;

    private AE2CSVExportBridge() {}

    /**
     * Replaces only the Thread.start invocation in AppEng.startService.
     * AE2 has already set the thread name/priority and logged the service.
     */
    public static void startOrDefer(Thread thread, String serviceName) {
        if ("AE2 CSV Export".equals(serviceName)) {
            synchronized (DEFERRED) {
                if (!loadComplete) {
                    DEFERRED.add(thread);
                    DragonFixes.LOGGER.info("Deferred {} until Forge completes mod loading", serviceName);
                    return;
                }
            }
        }
        thread.start();
    }

    /**
     * AE2's CSV exporter should not die because a third-party item provides
     * an invalid display name (e.g. a BuildCraft facade containing a GregTech
     * frame with a null material). This is only used by the CSV exporter.
     */
    public static String csvDisplayName(ItemStack stack) {
        if (stack == null) {
            return "<null stack>";
        }
        try {
            return stack.getDisplayName();
        } catch (RuntimeException e) {
            Item item = stack.getItem();
            int id = item == null ? -1 : Item.getIdFromItem(item);
            int meta = item == null ? -1 : stack.getItemDamage();
            warnOnce(id, meta, e);
            return "<item " + id + ":" + meta + " (name unavailable)>";
        }
    }

    // Facades with the same ID and metadata can carry different NBT. Only deduplicate
    // warnings. Always resolve each stack's display name independently.
    private static synchronized void warnOnce(int id, int meta, RuntimeException failure) {
        if (WARNED_NAMES.size() > WARNING_LIMIT) return;
        if (!WARNED_NAMES.add(id + ":" + meta + ":" + failure.getClass().getName())) return;
        if (WARNED_NAMES.size() > WARNING_LIMIT) {
            DragonFixes.LOGGER.warn("AE2 CSV exporter: suppressing further invalid display name warnings");
            return;
        }
        DragonFixes.LOGGER.warn("AE2 CSV exporter: unusable item display name "
                + "(item ID {}, meta {}); exporting fallback instead", id, meta, failure);
    }

    public static void startDeferred() {
        // Close the queue atomically with respect to startOrDefer. Start the workers outside the lock.
        Queue<Thread> ready;
        synchronized (DEFERRED) {
            loadComplete = true;
            if (DEFERRED.isEmpty()) return;
            ready = new ArrayDeque<>(DEFERRED);
            DEFERRED.clear();
        }
        for (Thread thread : ready) {
            DragonFixes.LOGGER.info("Starting deferred {}", thread.getName());
            thread.start();
        }
    }
}

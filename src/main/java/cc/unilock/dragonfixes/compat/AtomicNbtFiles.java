package cc.unilock.dragonfixes.compat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/** Preserve DragonAPI's on-disk byte reversal, without destructive reads or writes. */
public final class AtomicNbtFiles {
    private AtomicNbtFiles() {}

    @FunctionalInterface
    public interface Writer {
        void write(OutputStream out) throws IOException;
    }

    private static void reverse(byte[] data) {
        for (int i = 0, j = data.length - 1; i < j; i++, j--) {
            byte swap = data[i];
            data[i] = data[j];
            data[j] = swap;
        }
    }

    public static InputStream readReversed(File file) throws IOException {
        byte[] data = Files.readAllBytes(file.toPath());
        reverse(data);
        return new ByteArrayInputStream(data);
    }

    public static void write(File file, boolean reversed, Writer writer) throws IOException {
        Path target = file.toPath().toAbsolutePath();
        Path parent = target.getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, ".dragonfixes-nbt-", ".tmp");
        try {
            if (reversed) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                writer.write(buffer);
                byte[] data = buffer.toByteArray();
                reverse(data);
                Files.write(temporary, data);
            } else {
                try (OutputStream out = Files.newOutputStream(temporary)) {
                    writer.write(out);
                }
            }
            // Fail safely on filesystems without atomic replacement rather than
            // deleting the previous save or exposing an incomplete destination.
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static void reverseFile(File file) throws IOException {
        byte[] data = Files.readAllBytes(file.toPath());
        reverse(data);
        write(file, false, out -> out.write(data));
    }

    // Keep the prior version of every cache about to be written. Remove obsolete
    // UUID-named caches as before, but leave unrelated files and recovery copies alone.
    public static void removeObsoleteCaches(File directory, Map<UUID, ?> current) {
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            String name = file.getName();
            if (!file.isFile() || !name.endsWith(".dat")) continue;
            String id = name.substring(0, name.length() - 4);
            try {
                UUID uuid = UUID.fromString(id);
                if (uuid.toString().equals(id) && !current.containsKey(uuid)) file.delete();
            } catch (IllegalArgumentException ignored) {
                // Not a progression cache filename.
            }
        }
    }
}

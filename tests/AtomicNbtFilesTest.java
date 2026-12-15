import cc.unilock.dragonfixes.compat.AtomicNbtFiles;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class AtomicNbtFilesTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static byte[] read(InputStream in) throws IOException {
        try (InputStream input = in; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            for (int n; (n = input.read(buffer)) != -1;) bytes.write(buffer, 0, n);
            return bytes.toByteArray();
        }
    }

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("dragonfixes-nbt-test");
        try {
            Path file = dir.resolve("cache.dat");
            // Known uncompressed NBT: unnamed compound containing a TAG_Byte "x" = 42.
            byte[] plain = {10, 0, 0, 1, 0, 1, 120, 42, 0};
            byte[] legacy = {0, 42, 120, 1, 0, 1, 0, 0, 10};
            Files.write(file, legacy);
            for (int i = 0; i < 10; i++) {
                check(Arrays.equals(plain, read(AtomicNbtFiles.readReversed(file.toFile()))), "legacy read");
                check(Arrays.equals(legacy, Files.readAllBytes(file)), "read mutated file");
                AtomicNbtFiles.write(file.toFile(), true, out -> out.write(plain));
                check(Arrays.equals(legacy, Files.readAllBytes(file)), "legacy write");
            }
            for (boolean reversed : new boolean[] {false, true}) {
                try {
                    AtomicNbtFiles.write(file.toFile(), reversed, out -> {
                        out.write(123);
                        throw new IOException("simulated failed serialization");
                    });
                    throw new AssertionError("failure swallowed");
                } catch (IOException expected) {
                    check(Arrays.equals(legacy, Files.readAllBytes(file)), "failed write destroyed original");
                }
            }
            try (Stream<Path> entries = Files.list(dir)) {
                check(entries.count() == 1, "temporary files leaked");
            }

            AtomicNbtFiles.write(file.toFile(), true, out -> {
                try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
                    gzip.write(plain);
                }
            });
            byte[] compressed = Files.readAllBytes(file);
            for (int i = 0; i < 3; i++) {
                check(Arrays.equals(plain, read(new GZIPInputStream(AtomicNbtFiles.readReversed(file.toFile())))),
                        "compressed reversed payload");
                check(Arrays.equals(compressed, Files.readAllBytes(file)), "compressed read mutated file");
            }
            AtomicNbtFiles.write(file.toFile(), false, out -> out.write(plain));
            check(Arrays.equals(plain, Files.readAllBytes(file)), "plain backup format");
            AtomicNbtFiles.reverseFile(file.toFile());
            check(Arrays.equals(legacy, Files.readAllBytes(file)), "safe reversal");
            AtomicNbtFiles.reverseFile(file.toFile());
            check(Arrays.equals(plain, Files.readAllBytes(file)), "safe inverse reversal");

            UUID active = UUID.randomUUID();
            UUID stale = UUID.randomUUID();
            Path retained = dir.resolve(active + ".dat");
            Path obsolete = dir.resolve(stale + ".dat");
            Path unrelated = dir.resolve("recovery.dat");
            Files.write(retained, legacy);
            Files.write(obsolete, legacy);
            Files.write(unrelated, plain);
            AtomicNbtFiles.removeObsoleteCaches(dir.toFile(), Collections.singletonMap(active, Boolean.TRUE));
            check(Files.exists(retained) && !Files.exists(obsolete) && Files.exists(unrelated), "cache cleanup");

            Path nested = dir.resolve("nested").resolve("first.dat");
            AtomicNbtFiles.write(nested.toFile(), true, out -> out.write(plain));
            check(Arrays.equals(legacy, Files.readAllBytes(nested)), "first save");
            Files.delete(nested);
            Files.delete(nested.getParent());
            System.out.println("NBT byte format, non-destructive reads, failed writes and cache cleanup passed");
        } finally {
            try (Stream<Path> entries = Files.list(dir)) {
                for (Path file : (Iterable<Path>) entries::iterator) Files.deleteIfExists(file);
            }
            Files.deleteIfExists(dir);
        }
    }
}

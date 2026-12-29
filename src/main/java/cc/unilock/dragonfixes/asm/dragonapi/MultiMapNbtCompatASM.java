package cc.unilock.dragonfixes.asm.dragonapi;

import java.io.IOException;
import java.io.InputStream;
import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraft.launchwrapper.Launch;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * DragonAPI uses MultiMap for its ASM registry. Verifying its two serializers
 * resolves NBTTagCompound to prove it extends NBTBase, before Hodgepodge can
 * mix into it. Explicit casts defer that check until the serializers run.
 */
public final class MultiMapNbtCompatASM implements IClassTransformer {
    private static final String TARGET = "Reika.DragonAPI.Instantiable.Data.Maps.MultiMap";
    private static final String BASE = "net/minecraft/nbt/NBTBase";
    private static final String HELPER = "Reika/DragonAPI/Libraries/ReikaNBTHelper";
    private static final String MIXINS = "com/mitchej123/hodgepodge/mixins/";

    // Check at the MultiMap load, after coremod discovery. Loading the enum
    // itself here would initialize Hodgepodge before its configuration is ready.
    static boolean needsWorkaround(ClassLoader loader) {
        if (loader.getResource(MIXINS + "early/minecraft/nbt/MixinNBTTagCompound_SizeTracking.class") == null) {
            return false;
        }
        try (InputStream in = loader.getResourceAsStream(MIXINS + "Mixins.class")) {
            if (in == null) return true;
            ClassNode registry = new ClassNode();
            new ClassReader(in).accept(registry, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            // Hodgepodge #1174 split this mixin out and excluded DragonAPI.
            for (FieldNode field : registry.fields) {
                if ("TRACK_NETWORK_NBT_COMPOUND_SIZE".equals(field.name)) return false;
            }
        } catch (IOException | RuntimeException e) {
            LogManager.getLogger("DragonFixes").warn("Cannot inspect Hodgepodge, retaining legacy NBT fix", e);
        }
        return true;
    }

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || bytes.length == 0 || !TARGET.equals(transformedName) || !needsWorkaround(Launch.classLoader)) {
            return bytes;
        }
        return deferNbtChecks(bytes);
    }

    static byte[] deferNbtChecks(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        int changes = 0;
        for (MethodNode method : node.methods) {
            boolean write = "writeToNBT".equals(method.name);
            if (!write && !"readFromNBT".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) insn;
                AbstractInsnNode before;
                if (write && "net/minecraft/nbt/NBTTagList".equals(call.owner)
                        && ("appendTag".equals(call.name) || "func_74742_a".equals(call.name))
                        && ("(L" + BASE + ";)V").equals(call.desc)) {
                    before = call;
                } else if (!write && HELPER.equals(call.owner) && "getValue".equals(call.name)
                        && ("(L" + BASE + ";L" + HELPER + "$NBTIO;)Ljava/lang/Object;").equals(call.desc)
                        && call.getPrevious().getOpcode() == Opcodes.ALOAD) {
                    // getValue(entry.getCompoundTag("key"), converterK): cast before loading converterK.
                    before = call.getPrevious();
                } else {
                    continue;
                }
                AbstractInsnNode previous = before.getPrevious();
                if (previous instanceof TypeInsnNode && previous.getOpcode() == Opcodes.CHECKCAST
                        && BASE.equals(((TypeInsnNode) previous).desc)) {
                    continue;
                }
                method.instructions.insertBefore(before, new TypeInsnNode(Opcodes.CHECKCAST, BASE));
                changes++;
            }
        }
        if (changes == 0) {
            return bytes;
        }

        // Stack height and control flow are unchanged. Recomputing frames can
        // itself load Minecraft classes through ClassWriter.getCommonSuperClass.
        ClassWriter writer = new ClassWriter(reader, 0);
        node.accept(writer);
        LogManager.getLogger("DragonFixes").info("Deferred {} NBT type checks in DragonAPI MultiMap", changes);
        return writer.toByteArray();
    }
}

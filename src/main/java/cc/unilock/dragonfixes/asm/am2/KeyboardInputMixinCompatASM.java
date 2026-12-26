package cc.unilock.dragonfixes.asm.am2;

import java.util.List;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Temporary compatibility for AM2 2.1.0's mandatory keyboard injection. */
public class KeyboardInputMixinCompatASM implements IClassTransformer {

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !("am2.mixins.early.EntityPlayerSPMixin".equals(transformedName)
                || "am2.mixins.early.EntityPlayerSPMixin".equals(name))) {
            return basicClass;
        }

        LogManager.getLogger("DragonFixes").info("Inspecting AM2 keyboard Mixin through MixingASM");
        ClassNode node = new ClassNode();
        new ClassReader(basicClass).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"arsmagica2$overrideKeyboardInput".equals(method.name) || method.visibleAnnotations == null) {
                continue;
            }
            for (AnnotationNode annotation : method.visibleAnnotations) {
                if (!"Lorg/spongepowered/asm/mixin/injection/Inject;".equals(annotation.desc)
                        || annotation.values == null) {
                    continue;
                }
                for (int i = 0; i < annotation.values.size(); i += 2) {
                    if (!"method".equals(annotation.values.get(i))) {
                        continue;
                    }
                    Object value = annotation.values.get(i + 1);
                    if (!(value instanceof List)) {
                        continue;
                    }
                    @SuppressWarnings("unchecked")
                    List<String> selectors = (List<String>) value;
                    // Match only the original selector; leave upstream fixes alone.
                    if (selectors.size() != 1 || !"onLivingUpdate".equals(selectors.get(0))) {
                        continue;
                    }
                    // PlayerAPI relocates the original body to this unmapped name.
                    // Preserve the original refmap, injection point and require=1.
                    selectors.add("localOnLivingUpdate()V");
                    ClassWriter writer = new ClassWriter(0);
                    node.accept(writer);
                    LogManager.getLogger("DragonFixes").info("Added PlayerAPI keyboard selector to AM2 Mixin");
                    return writer.toByteArray();
                }
            }
        }
        return basicClass;
    }
}

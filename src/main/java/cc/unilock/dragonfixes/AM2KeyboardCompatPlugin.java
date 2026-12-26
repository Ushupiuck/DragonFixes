package cc.unilock.dragonfixes;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.lib.tree.AbstractInsnNode;
import org.spongepowered.asm.lib.tree.ClassNode;
import org.spongepowered.asm.lib.tree.MethodInsnNode;
import org.spongepowered.asm.lib.tree.MethodNode;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.Config;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.refmap.IReferenceMapper;

/** Temporary AM2 2.1.0 compatibility, after PlayerAPI has transformed the target. */
public class AM2KeyboardCompatPlugin implements IMixinConfigPlugin {

    private static final String AM2_MIXIN = "am2.mixins.early.EntityPlayerSPMixin";

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!mixinClassName.endsWith(".PlayerAPIKeyboardCompatMixin")) {
            return;
        }

        boolean relocated = false;
        for (MethodNode method : targetClass.methods) {
            if (!"localOnLivingUpdate".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) instruction;
                    if ("()V".equals(call.desc) && ("updatePlayerMoveState".equals(call.name)
                            || "func_78898_a".equals(call.name) || "a".equals(call.name))) {
                        relocated = true;
                    }
                }
            }
        }
        if (!relocated) {
            DragonFixes.LOGGER.warn("AM2 keyboard compatibility: relocated movement method not found");
            return;
        }

        for (Config candidate : Mixins.getConfigs()) {
            if (!"mixins.arsmagica2.early.json".equals(candidate.getName())) {
                continue;
            }
            try {
                Field configField = Config.class.getDeclaredField("config");
                configField.setAccessible(true);
                Object config = configField.get(candidate);
                Field field = config.getClass().getDeclaredField("refMapper");
                field.setAccessible(true);
                IReferenceMapper original = (IReferenceMapper) field.get(config);
                IReferenceMapper replacement = (IReferenceMapper) Proxy.newProxyInstance(
                        IReferenceMapper.class.getClassLoader(), new Class<?>[] { IReferenceMapper.class },
                        (proxy, method, args) -> {
                            if (("remap".equals(method.getName()) || "remapWithContext".equals(method.getName()))
                                    && args != null && args.length >= 2) {
                                Object owner = args[args.length - 2];
                                Object reference = args[args.length - 1];
                                if (owner instanceof String
                                        && AM2_MIXIN.equals(((String) owner).replace('/', '.'))
                                        && ("onLivingUpdate".equals(reference)
                                                || "onLivingUpdate()V".equals(reference))) {
                                    return "localOnLivingUpdate()V";
                                }
                            }
                            try {
                                return method.invoke(original, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        });
                field.set(config, replacement);
                DragonFixes.LOGGER.info("Redirected AM2 keyboard selector to PlayerAPI localOnLivingUpdate");
            } catch (ReflectiveOperationException | RuntimeException e) {
                DragonFixes.LOGGER.warn("Unable to redirect AM2 keyboard selector", e);
            }
            return;
        }
        DragonFixes.LOGGER.warn("AM2 keyboard compatibility: AM2 configuration not found");
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}

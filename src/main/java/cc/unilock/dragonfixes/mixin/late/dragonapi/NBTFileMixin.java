package cc.unilock.dragonfixes.mixin.late.dragonapi;

import Reika.DragonAPI.IO.ReikaFileReader;
import Reika.DragonAPI.Instantiable.IO.NBTFile;
import cc.unilock.dragonfixes.compat.AtomicNbtFiles;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

@Mixin(value = NBTFile.class, remap = false)
public abstract class NBTFileMixin {
    @Shadow @Final private String filepath;
    @Shadow @Final private Class<?> reference;
    @Shadow public boolean compressData;
    @Shadow public boolean encryptData;

    @Shadow
    private NBTTagCompound getDataAsLines() {
        throw new AssertionError();
    }

    @Shadow
    private void setDataFromLines(NBTTagCompound tag) {
        throw new AssertionError();
    }

    @Inject(method = "encryptFileData", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$reverseSafely(File file, boolean unpack, CallbackInfo ci) throws IOException {
        AtomicNbtFiles.reverseFile(file);
        ci.cancel();
    }

    @Inject(method = "load", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$readWithoutChangingFile(CallbackInfo ci) throws IOException {
        // The resource-backed branch already decodes a stream without touching disk.
        if (reference != null || !encryptData) return;
        File file = new File(filepath);
        if (file.exists()) {
            try (InputStream in = AtomicNbtFiles.readReversed(file)) {
                NBTTagCompound tag = compressData ? CompressedStreamTools.readCompressed(in)
                        : ReikaFileReader.readUncompressedNBT(in);
                this.setDataFromLines(tag);
            }
        }
        ci.cancel();
    }

    @Inject(method = "save", at = @At("HEAD"), cancellable = true, require = 1)
    private void dragonfixes$saveAtomically(CallbackInfo ci) throws IOException {
        // Leave DragonAPI's resource-to-source path resolution unchanged.
        // Its final reversal is nevertheless repaired by the hook above.
        if (reference != null) return;
        NBTTagCompound tag = this.getDataAsLines();
        AtomicNbtFiles.write(new File(filepath), encryptData, out -> {
            if (compressData) {
                CompressedStreamTools.writeCompressed(tag, out);
            } else {
                ReikaFileReader.writeUncompressedNBT(tag, out);
            }
        });
        ci.cancel();
    }
}

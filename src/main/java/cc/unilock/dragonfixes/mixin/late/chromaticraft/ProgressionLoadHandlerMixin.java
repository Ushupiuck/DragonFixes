package cc.unilock.dragonfixes.mixin.late.chromaticraft;

import Reika.ChromatiCraft.Magic.Progression.ProgressionLoadHandler;
import Reika.DragonAPI.IO.ReikaFileReader;
import cc.unilock.dragonfixes.compat.AtomicNbtFiles;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

@Mixin(value = ProgressionLoadHandler.class, remap = false)
public abstract class ProgressionLoadHandlerMixin {
    @Shadow @Final private HashMap<UUID, ?> progressCache;

    @Redirect(method = "savePlayer", at = @At(value = "INVOKE",
            target = "LReika/DragonAPI/IO/ReikaFileReader;clearFile(Ljava/io/File;)V"), require = 1)
    private void dragonfixes$keepPreviousCache(File file) {
        // NBTFile.save replaces the file only after successful serialization.
    }

    @Redirect(method = "saveAll", at = @At(value = "INVOKE",
            target = "LReika/DragonAPI/IO/ReikaFileReader;emptyDirectory(Ljava/io/File;)V"), require = 1)
    private void dragonfixes$removeOnlyObsoleteCaches(File directory) {
        AtomicNbtFiles.removeObsoleteCaches(directory, progressCache);
    }

    @Redirect(method = "updateBackup", at = @At(value = "INVOKE",
            target = "Ljava/io/File;delete()Z"), require = 1)
    private boolean dragonfixes$keepPreviousBackup(File file) {
        return false;
    }

    @Redirect(method = "updateBackup", at = @At(value = "INVOKE",
            target = "Ljava/io/File;createNewFile()Z"), require = 1)
    private boolean dragonfixes$avoidEmptyBackup(File file) {
        return false;
    }

    @Redirect(method = "updateBackup", at = @At(value = "INVOKE",
            target = "LReika/DragonAPI/IO/ReikaFileReader;writeUncompressedNBT(Lnet/minecraft/nbt/NBTTagCompound;Ljava/io/File;)V"),
            require = 1)
    private void dragonfixes$saveBackupAtomically(NBTTagCompound tag, File file) throws IOException {
        AtomicNbtFiles.write(file, false, out -> ReikaFileReader.writeUncompressedNBT(tag, out));
    }
}

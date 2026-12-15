package cc.unilock.dragonfixes;

import com.gtnewhorizon.gtnhlib.config.Config;

/**
 * Visual settings live in their own category because other DragonFixes
 * options in "general" really do require restarting Minecraft.
 */
@Config(modid = "dragonfixes", category = "visual")
public class DragonFixesVisualConfig {
    @Config.Comment("Reuse per-worker vertex buffers when building ChromatiCraft Crystal Glow meshes. Disable to restore DragonAPI's vertex list on the next chunk rebuild.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMod("ChromatiCraft")
    public static boolean batchCrystalGlowVertices;

    @Config.Comment("ChromatiCraft Unknown Artefact zone outline shader strength: 0 = off, 0.25 = subtle, 1 = original. Client-side visual effect only. Takes effect immediately.")
    @Config.DefaultFloat(0.25F)
    @Config.RangeFloat(min = 0.0F, max = 1.0F)
    public static float artefactZoneShaderStrength;

    @Config.Comment("Maximum brightness of added ChromatiCraft Unknown Artefact zone glow, per color channel. Original scene brightness is preserved; 1 = original unlimited glow, 0.65 = softer highlights. Takes effect immediately.")
    @Config.DefaultFloat(0.65F)
    @Config.RangeFloat(min = 0.0F, max = 1.0F)
    public static float artefactZoneGlowBrightnessCeiling;
}

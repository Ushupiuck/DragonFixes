package cc.unilock.dragonfixes.compat.am2;

import java.nio.ByteBuffer;

import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.potion.PotionEffect;

/**
 * S1E still encodes the effect ID as one unsigned byte. Use a separate clientbound
 * payload only when that would remove a different effect. Keep S1E byte-for-byte
 * compatible and let clients without this handler ignore the unknown channel.
 */
public final class PotionRemoval {

    public static final String CHANNEL = "DF|RemoveEffect";
    private static final int SIZE = 2 * Integer.BYTES;

    private PotionRemoval() {}

    public static Packet forPlayer(Packet original, int entityId, int potionId) {
        if (!(original instanceof S1EPacketRemoveEntityEffect) || potionId <= 255) return original;
        byte[] data = ByteBuffer.allocate(SIZE)
            .putInt(entityId)
            .putInt(potionId)
            .array();
        return new S3FPacketCustomPayload(CHANNEL, data);
    }

    public static S1EPacketRemoveEntityEffect decode(byte[] data, int capacity) {
        if (data == null || data.length != SIZE) return null;
        ByteBuffer input = ByteBuffer.wrap(data);
        int entityId = input.getInt();
        int potionId = input.getInt();
        if (potionId <= 255 || potionId >= capacity) return null;
        // The in-memory S1E constructor and vanilla client handler both use full-width IDs.
        return new S1EPacketRemoveEntityEffect(entityId, new PotionEffect(potionId, 0));
    }
}

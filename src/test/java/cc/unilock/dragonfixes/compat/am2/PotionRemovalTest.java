package cc.unilock.dragonfixes.compat.am2;

import static org.junit.Assert.*;

import java.nio.ByteBuffer;

import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.potion.PotionEffect;

import org.junit.Test;

import io.netty.buffer.Unpooled;

public class PotionRemovalTest {

    @Test
    public void keepVanillaPacketsThrough255() throws Exception {
        for (int id = 0; id <= 255; ++id) {
            S1EPacketRemoveEntityEffect original = new S1EPacketRemoveEntityEffect(932, new PotionEffect(id, 1));
            assertSame(original, PotionRemoval.forPlayer(original, 932, id));
            PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
            try {
                original.writePacketData(wire);
                assertEquals(5, wire.readableBytes());
                assertEquals(932, wire.readInt());
                assertEquals(id, wire.readUnsignedByte());
            } finally {
                wire.release();
            }
        }
    }

    @Test
    public void roundTripExtendedIdsWithoutRemovingTheLowByteAlias() throws Exception {
        for (int id : new int[] { 256, 257, 32767, 32768, 65535 }) {
            S1EPacketRemoveEntityEffect original = new S1EPacketRemoveEntityEffect(932, new PotionEffect(id, 1));
            Packet packet = PotionRemoval.forPlayer(original, 932, id);
            assertTrue(packet instanceof S3FPacketCustomPayload);
            assertSame(packet, PotionRemoval.forPlayer(packet, 932, id));
            PacketBuffer wire = new PacketBuffer(Unpooled.buffer());
            try {
                packet.writePacketData(wire);
                S3FPacketCustomPayload received = new S3FPacketCustomPayload();
                received.readPacketData(wire);
                assertFalse(wire.isReadable());
                assertEquals(PotionRemoval.CHANNEL, received.func_149169_c());
                S1EPacketRemoveEntityEffect decoded = PotionRemoval.decode(received.func_149168_d(), 65536);
                assertNotNull(decoded);
                assertEquals(932, decoded.func_149076_c());
                assertEquals(id, decoded.func_149075_d());
            } finally {
                wire.release();
            }
        }
    }

    @Test
    public void ignoreMalformedAndOutOfRangeRemovals() {
        assertNull(PotionRemoval.decode(null, 65536));
        assertNull(PotionRemoval.decode(new byte[7], 65536));
        assertNull(PotionRemoval.decode(new byte[9], 65536));
        for (int id : new int[] { -1, 0, 255, 65536, Integer.MAX_VALUE }) {
            assertNull(
                PotionRemoval.decode(
                    ByteBuffer.allocate(8)
                        .putInt(42)
                        .putInt(id)
                        .array(),
                    65536));
        }
    }
}

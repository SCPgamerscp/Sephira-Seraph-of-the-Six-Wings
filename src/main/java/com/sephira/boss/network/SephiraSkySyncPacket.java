package com.sephira.boss.network;

import com.sephira.boss.client.ClientSkyState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Synchronizes active Sephira boss presence, world coordinates, phase (1..3),
 * and Doors of Guf pulse intensity to nearby clients (within 128..160 blocks).
 */
public class SephiraSkySyncPacket {
    public final boolean active;
    public final int phase;
    public final double bossX;
    public final double bossY;
    public final double bossZ;
    public final float pulseIntensity;

    public SephiraSkySyncPacket(boolean active, int phase, double bossX, double bossY, double bossZ, float pulseIntensity) {
        this.active = active;
        this.phase = phase;
        this.bossX = bossX;
        this.bossY = bossY;
        this.bossZ = bossZ;
        this.pulseIntensity = pulseIntensity;
    }

    public static void encode(SephiraSkySyncPacket pkt, FriendlyByteBuf buf) {
        buf.writeBoolean(pkt.active);
        buf.writeByte(pkt.phase);
        buf.writeDouble(pkt.bossX);
        buf.writeDouble(pkt.bossY);
        buf.writeDouble(pkt.bossZ);
        buf.writeFloat(pkt.pulseIntensity);
    }

    public static SephiraSkySyncPacket decode(FriendlyByteBuf buf) {
        return new SephiraSkySyncPacket(
                buf.readBoolean(),
                buf.readByte(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat()
        );
    }

    public static void handle(SephiraSkySyncPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientSkyState.updateFromServer(pkt.active, pkt.phase, pkt.bossX, pkt.bossY, pkt.bossZ, pkt.pulseIntensity)
        ));
        ctx.get().setPacketHandled(true);
    }
}

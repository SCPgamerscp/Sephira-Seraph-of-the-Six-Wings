package com.sephira.boss.network;

import com.sephira.boss.client.CrossExplosionParticles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Triggers the giant Golden Cross-Explosion particle pillar & celestial shockwave on clients.
 */
public class CrossExplosionPacket {
    public final double x;
    public final double y;
    public final double z;
    public final float scale;

    public CrossExplosionPacket(double x, double y, double z, float scale) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.scale = scale;
    }

    public static void encode(CrossExplosionPacket pkt, FriendlyByteBuf buf) {
        buf.writeDouble(pkt.x);
        buf.writeDouble(pkt.y);
        buf.writeDouble(pkt.z);
        buf.writeFloat(pkt.scale);
    }

    public static CrossExplosionPacket decode(FriendlyByteBuf buf) {
        return new CrossExplosionPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
    }

    public static void handle(CrossExplosionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                CrossExplosionParticles.spawn(pkt.x, pkt.y, pkt.z, pkt.scale)
        ));
        ctx.get().setPacketHandled(true);
    }
}

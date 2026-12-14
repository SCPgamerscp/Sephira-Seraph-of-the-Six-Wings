package com.sephira.boss.network;

import com.sephira.boss.SephiraBossMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SephiraBossMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.registerMessage(
                packetId++,
                SephiraSkySyncPacket.class,
                SephiraSkySyncPacket::encode,
                SephiraSkySyncPacket::decode,
                SephiraSkySyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                packetId++,
                CrossExplosionPacket.class,
                CrossExplosionPacket::encode,
                CrossExplosionPacket::decode,
                CrossExplosionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTracking(net.minecraft.server.level.ServerLevel level, double x, double y, double z, double radius, Object packet) {
        for (ServerPlayer player : java.util.List.copyOf(level.players())) {
            if (player.distanceToSqr(x, y, z) <= radius * radius) {
                sendToPlayer(player, packet);
            }
        }
    }
}

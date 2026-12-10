package com.example.gojimz.net;

import com.example.gojimz.GojiMZMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class GojiNet {
    private static final String PROTOCOL = "1";
    private static boolean registered;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GojiMZMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private GojiNet() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.registerMessage(0, FxPacket.class, FxPacket::encode, FxPacket::decode, FxPacket::handle);
        CHANNEL.registerMessage(1, ParticlePacket.class, ParticlePacket::encode, ParticlePacket::decode, ParticlePacket::handle);
    }

    public static void sendTo(ServerPlayer player, FxPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    /** Sends to every player in this level within radius blocks of pos. */
    public static void sendNear(ServerLevel level, Vec3 pos, double radius, FxPacket packet) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= radius * radius) {
                sendTo(player, packet);
            }
        }
    }

    public static FxPacket shake(float intensity, double seconds) {
        return new FxPacket(FxPacket.SHAKE, intensity, (int) Math.round(seconds * 20.0D), 0, 0);
    }

    /** White screen flash: fade in, hold, fade out (all in ticks). */
    public static FxPacket flash(int fadeIn, int hold, int fadeOut) {
        return new FxPacket(FxPacket.FLASH, 0.0F, fadeIn, hold, fadeOut);
    }

    public static FxPacket fog(boolean on) {
        return new FxPacket(FxPacket.FOG, on ? 1.0F : 0.0F, 0, 0, 0);
    }
}

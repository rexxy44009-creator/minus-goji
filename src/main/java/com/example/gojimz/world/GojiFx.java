package com.example.gojimz.world;

import com.example.gojimz.GojiStats;
import com.example.gojimz.net.GojiNet;
import com.example.gojimz.net.ParticlePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Server-side triggers for the Bedrock particle effects (the clients do the actual rendering). */
public final class GojiFx {
    private static final String[] NUKE = {"nuke_cloud1", "nuke_flash", "nuke_fireball", "nuke_shockwave", "nuke_spark1",
            "nuke_dust", "nuke_cap_ring", "nuke_cap_ring2", "nuke_cloud_u", "nuke_cloud2", "nuke_black_rain",
            "nuke_light_effect2", "nuke_light_effect"};

    private GojiFx() {}

    public static void play(ServerLevel level, String effect, Vec3 pos, float yawDeg, float pitchDownDeg,
                            double radius, Map<String, Float> vars) {
        ParticlePacket packet = new ParticlePacket(effect, pos.x, pos.y, pos.z, yawDeg, pitchDownDeg, vars);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= radius * radius) {
                GojiNet.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), packet);
            }
        }
    }

    public static void play(ServerLevel level, String effect, Vec3 pos) {
        play(level, effect, pos, 0.0F, 0.0F, GojiStats.PARTICLE_RANGE, null);
    }

    /** gojidraw_mz_nuke.mcfunction: 13 effects at ^ ^-5 ^85 of the nuke (10 blocks above the crater floor). */
    public static void nuke(ServerLevel level, int cx, int cy, int cz) {
        Vec3 pos = new Vec3(cx + 0.5D, cy + 10.0D, cz + 0.5D);
        for (String effect : NUKE) {
            play(level, effect, pos, 0.0F, 0.0F, 600.0D, null);
        }
    }

    /**
     * Breath split debris and dust along the edge of the corridor. (dx, dz) points sideways away from the
     * beam, (bx, bz) along it; the effects use those as variable.dx, dz, bx, bz.
     */
    public static void breathSplit(ServerLevel level, double x, double y, double z, double dx, double dz, double bx, double bz) {
        Map<String, Float> vars = new HashMap<>();
        vars.put("dx", (float) dx);
        vars.put("dz", (float) dz);
        vars.put("bx", (float) bx);
        vars.put("bz", (float) bz);
        Vec3 pos = new Vec3(x, y, z);
        play(level, "breath_split_debris", pos, 0.0F, 0.0F, 250.0D, vars);
        if (level.random.nextFloat() < 0.6F) {
            play(level, "breath_split_dust", pos, 0.0F, 0.0F, 250.0D, vars);
        }
    }

    /** Giant smoke when he appears: a billowing burst plus a rising column. */
    public static void spawnSmoke(ServerLevel level, Vec3 pos) {
        play(level, "spawn_smoke", pos, 0.0F, 0.0F, 400.0D, null);
        play(level, "spawn_column", pos, 0.0F, 0.0F, 400.0D, null);
    }
}

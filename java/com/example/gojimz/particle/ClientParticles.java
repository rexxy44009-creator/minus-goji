package com.example.gojimz.particle;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.GojiStats;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Client side of the Bedrock particle engine: keeps the running emitters and starts new ones. */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientParticles {
    private static final List<BedrockEmitter> EMITTERS = new ArrayList<>();

    private ClientParticles() {}

    static void add(BedrockEmitter emitter) {
        EMITTERS.add(emitter);
    }

    /** Start an effect at a world position. yaw / pitchDown are the emitter orientation in degrees. */
    public static void play(String effect, Vec3 pos, float yawDeg, float pitchDownDeg, Map<String, Float> vars) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ParticleDef def = ParticleLibrary.get(effect);
        if (def == null) {
            return;
        }
        EMITTERS.add(new BedrockEmitter(def, level, pos, yawDeg, pitchDownDeg, vars));
    }

    /**
     * An animation particle keyframe: "key" is the short name used inside the animation, "locator" the
     * named point on the model (stomp feet, mouth, dorsal plates ...). Locator positions are the rest
     * pose of the model, scaled like the model is.
     */
    public static void fromKeyframe(GojiEntity goji, String key, String locator) {
        String name = GojiLocators.EFFECTS.getOrDefault(key, key);
        Vec3 pos = goji.position();
        float yaw = goji.yBodyRot;
        float pitch = 0.0F;
        if (locator != null && !locator.isEmpty()) {
            GojiLocators.Locator l = GojiLocators.LOCATORS.get(locator);
            if (l != null) {
                double s = GojiStats.MODEL_SCALE / 16.0D;
                double yawRad = Math.toRadians(yaw);
                double cy = Math.cos(yawRad);
                double sy = Math.sin(yawRad);
                double lx = l.x() * s;
                double lz = l.z() * s;
                // model -z is forward, +x is the entity's right (same mapping as BedrockEmitter#toWorld)
                pos = pos.add(-cy * lx + sy * lz, l.y() * s, -sy * lx - cy * lz);
                pitch = (float) l.rotX();
            }
        }
        play(name, pos, yaw, pitch, null);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || EMITTERS.isEmpty() || Minecraft.getInstance().isPaused()) {
            return;
        }
        for (int i = EMITTERS.size() - 1; i >= 0; i--) {
            if (EMITTERS.get(i).tick()) {
                EMITTERS.remove(i);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        EMITTERS.clear();
    }

    @Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reload {
        private Reload() {}

        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                    manager -> ParticleLibrary.clear());
        }
    }
}

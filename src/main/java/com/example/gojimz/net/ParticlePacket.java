package com.example.gojimz.net;

import com.example.gojimz.particle.ClientParticles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Server tells nearby clients to start a Bedrock particle effect. */
public class ParticlePacket {
    private final String effect;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final Map<String, Float> vars;

    public ParticlePacket(String effect, double x, double y, double z, float yaw, float pitch, Map<String, Float> vars) {
        this.effect = effect;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.vars = vars == null ? new HashMap<>() : vars;
    }

    public static void encode(ParticlePacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.effect);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.yaw);
        buf.writeFloat(p.pitch);
        buf.writeVarInt(p.vars.size());
        for (Map.Entry<String, Float> e : p.vars.entrySet()) {
            buf.writeUtf(e.getKey());
            buf.writeFloat(e.getValue());
        }
    }

    public static ParticlePacket decode(FriendlyByteBuf buf) {
        String effect = buf.readUtf();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        float yaw = buf.readFloat();
        float pitch = buf.readFloat();
        int n = buf.readVarInt();
        Map<String, Float> vars = new HashMap<>();
        for (int i = 0; i < n; i++) {
            vars.put(buf.readUtf(), buf.readFloat());
        }
        return new ParticlePacket(effect, x, y, z, yaw, pitch, vars);
    }

    public static void handle(ParticlePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientParticles.play(p.effect, new Vec3(p.x, p.y, p.z), p.yaw, p.pitch, p.vars)));
        ctx.get().setPacketHandled(true);
    }
}

package com.example.gojimz.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** A running Bedrock emitter: spawns particles according to its definition. Ticked 20 times per second. */
public final class BedrockEmitter {
    private static final double DT = 0.05D;

    final ParticleDef def;
    final ClientLevel level;
    final Vec3 origin;
    final float yawRad;
    final float pitchRad;   // positive = pointing downwards
    final Molang.Ctx ctx;
    double age;
    int alive;
    private double accumulator;
    private boolean started;
    private int nextEvent;

    public BedrockEmitter(ParticleDef def, ClientLevel level, Vec3 origin, float yawDeg, float pitchDownDeg,
                          Map<String, Float> variables) {
        this.def = def;
        this.level = level;
        this.origin = origin;
        this.yawRad = (float) Math.toRadians(yawDeg);
        this.pitchRad = (float) Math.toRadians(pitchDownDeg);
        this.ctx = new Molang.Ctx(Molang.size() + 16);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int idx : Molang.EMITTER_RANDOM) {
            this.ctx.set(idx, r.nextDouble());
        }
        this.ctx.set(Molang.EMITTER_LIFETIME, def.activeTime);
        if (variables != null) {
            for (Map.Entry<String, Float> e : variables.entrySet()) {
                this.ctx.set(Molang.var(e.getKey()), e.getValue());
            }
        }
        if (def.creation != null) {
            def.creation.eval(this.ctx);
        }
    }

    /** Local emitter axes to world: local -z is forward (the way the entity faces), +x is its right. */
    Vec3 toWorld(Vec3 local) {
        double cp = Math.cos(this.pitchRad);
        double sp = Math.sin(this.pitchRad);
        double y1 = local.y * cp + local.z * sp;
        double z1 = -local.y * sp + local.z * cp;
        double cy = Math.cos(this.yawRad);
        double sy = Math.sin(this.yawRad);
        return new Vec3(-cy * local.x + sy * z1, y1, -sy * local.x - cy * z1);
    }

    /** @return true when the emitter is finished (its particles live on by themselves). */
    boolean tick() {
        if (!this.started) {
            this.started = true;
            if (this.def.instantCount != null) {
                int n = (int) Math.max(0.0D, this.def.instantCount.eval(this.ctx));
                for (int k = 0; k < n; k++) {
                    spawn();
                }
            }
        }
        if (this.def.steadyRate != null && this.age < this.def.activeTime) {
            this.accumulator += this.def.steadyRate.eval(this.ctx) * DT;
            int max = this.def.steadyMax == null ? 1000 : (int) this.def.steadyMax.eval(this.ctx);
            while (this.accumulator >= 1.0D) {
                this.accumulator -= 1.0D;
                if (this.alive < max) {
                    spawn();
                }
            }
        }
        while (this.nextEvent < this.def.timeline.size() && this.age >= this.def.timeline.get(this.nextEvent).time()) {
            String effect = this.def.eventEffects.get(this.def.timeline.get(this.nextEvent).event());
            this.nextEvent++;
            if (effect != null) {
                ParticleDef nested = ParticleLibrary.get(effect);
                if (nested != null) {
                    ClientParticles.add(new BedrockEmitter(nested, this.level, this.origin,
                            (float) Math.toDegrees(this.yawRad), (float) Math.toDegrees(this.pitchRad), null));
                }
            }
        }
        this.age += DT;
        this.ctx.set(Molang.EMITTER_AGE, this.age);
        return this.age >= this.def.activeTime && this.nextEvent >= this.def.timeline.size();
    }

    private Vec3 vec(Molang.Expr[] e, Molang.Ctx c, Vec3 fallback) {
        if (e == null) {
            return fallback;
        }
        return new Vec3(e[0].eval(c), e[1].eval(c), e[2].eval(c));
    }

    private static Vec3 randomUnit() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double x = r.nextGaussian();
        double y = r.nextGaussian();
        double z = r.nextGaussian();
        double len = Math.sqrt(x * x + y * y + z * z);
        return len < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(x / len, y / len, z / len);
    }

    private void spawn() {
        if (Minecraft.getInstance().level != this.level) {
            return;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Molang.Ctx pc = this.ctx.copy();
        for (int idx : Molang.PARTICLE_RANDOM) {
            pc.set(idx, r.nextDouble());
        }
        pc.set(Molang.PARTICLE_AGE, 0.0D);
        double life = this.def.lifetime == null ? 1.0D : this.def.lifetime.eval(pc);
        life = Math.max(0.05D, life);
        pc.set(Molang.PARTICLE_LIFETIME, life);

        Vec3 center = vec(this.def.shapeOffset, pc, Vec3.ZERO);
        Vec3 pos = center;
        Vec3 direction = Vec3.ZERO;
        switch (this.def.shape) {
            case SPHERE -> {
                double rad = this.def.radius == null ? 1.0D : this.def.radius.eval(pc);
                Vec3 n = randomUnit();
                double rr = this.def.surfaceOnly ? rad : rad * Math.cbrt(r.nextDouble());
                pos = center.add(n.scale(rr));
                direction = n;
            }
            case DISC -> {
                double rad = this.def.radius == null ? 1.0D : this.def.radius.eval(pc);
                Vec3 normal = vec(this.def.planeNormal, pc, new Vec3(0.0D, 1.0D, 0.0D));
                normal = normal.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : normal.normalize();
                Vec3 helper = Math.abs(normal.y) < 0.9D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
                Vec3 b1 = normal.cross(helper).normalize();
                Vec3 b2 = normal.cross(b1).normalize();
                double ang = r.nextDouble() * Math.PI * 2.0D;
                double rr = this.def.surfaceOnly ? rad : rad * Math.sqrt(r.nextDouble());
                Vec3 p = b1.scale(Math.cos(ang) * rr).add(b2.scale(Math.sin(ang) * rr));
                pos = center.add(p);
                direction = p.lengthSqr() < 1.0E-8D ? Vec3.ZERO : p.normalize();
            }
            case BOX -> {
                Vec3 hd = vec(this.def.half, pc, Vec3.ZERO);
                double x = (r.nextDouble() * 2.0D - 1.0D) * hd.x;
                double y = (r.nextDouble() * 2.0D - 1.0D) * hd.y;
                double z = (r.nextDouble() * 2.0D - 1.0D) * hd.z;
                if (this.def.surfaceOnly) {
                    switch (r.nextInt(3)) {
                        case 0 -> x = (r.nextBoolean() ? 1.0D : -1.0D) * hd.x;
                        case 1 -> y = (r.nextBoolean() ? 1.0D : -1.0D) * hd.y;
                        default -> z = (r.nextBoolean() ? 1.0D : -1.0D) * hd.z;
                    }
                }
                Vec3 p = new Vec3(x, y, z);
                pos = center.add(p);
                direction = p.lengthSqr() < 1.0E-8D ? Vec3.ZERO : p.normalize();
            }
            default -> {
                direction = Vec3.ZERO;
            }
        }
        switch (this.def.dirMode) {
            case "custom" -> direction = vec(this.def.dir, pc, Vec3.ZERO);
            case "inwards" -> direction = direction.scale(-1.0D);
            case "outwards" -> { }
            default -> {
                if (this.def.shape == ParticleDef.Shape.POINT) {
                    direction = Vec3.ZERO;
                }
            }
        }
        double speed = this.def.speed == null ? 0.0D : this.def.speed.eval(pc);
        Vec3 velocity = direction.lengthSqr() < 1.0E-10D ? Vec3.ZERO : direction.normalize().scale(speed);

        boolean rotate = this.def.localRot;
        Vec3 worldPos = this.origin.add(rotate ? toWorld(pos) : pos);
        Vec3 worldVel = rotate ? toWorld(velocity) : velocity;
        BedrockParticle p = new BedrockParticle(this, pc, worldPos, worldVel, rotate ? toWorld(pos) : pos, life);
        this.alive++;
        Minecraft.getInstance().particleEngine.add(p);
    }
}

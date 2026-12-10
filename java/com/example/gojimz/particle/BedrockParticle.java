package com.example.gojimz.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One billboard of a Bedrock effect. Position, size, colour and UV are driven by Molang expressions. */
public class BedrockParticle extends Particle {
    private static final double DT = 0.05D;

    private final BedrockEmitter emitter;
    private final ParticleDef def;
    private final Molang.Ctx ctx;
    private final Vec3 localOffset;
    private double vx;
    private double vy;
    private double vz;
    private double rollDeg;
    private double rollRate;
    private boolean counted = true;
    private double killSign;
    private boolean hasKillSign;

    public BedrockParticle(BedrockEmitter emitter, Molang.Ctx ctx, Vec3 pos, Vec3 velocity, Vec3 localOffset, double lifeSeconds) {
        super(emitter.level, pos.x, pos.y, pos.z);
        this.emitter = emitter;
        this.def = emitter.def;
        this.ctx = ctx;
        this.localOffset = localOffset;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.vx = velocity.x;
        this.vy = velocity.y;
        this.vz = velocity.z;
        this.lifetime = Math.max(1, (int) Math.ceil(lifeSeconds * 20.0D));
        if (this.def.spinRot != null) {
            this.rollDeg = this.def.spinRot.eval(ctx);
        }
        if (this.def.spinRate != null) {
            this.rollRate = this.def.spinRate.eval(ctx);
        }
        if (this.def.kill != null) {
            this.killSign = planeValue();
            this.hasKillSign = true;
        }
    }

    private double planeValue() {
        double rx = this.x - this.emitter.origin.x;
        double ry = this.y - this.emitter.origin.y;
        double rz = this.z - this.emitter.origin.z;
        double[] k = this.def.kill;
        return k[0] * rx + k[1] * ry + k[2] * rz + k[3];
    }

    private void updateVars(double ageSec) {
        this.ctx.set(Molang.PARTICLE_AGE, ageSec);
        for (ParticleDef.Curve curve : this.def.curves) {
            double range = curve.range().eval(this.ctx);
            double t = range == 0.0D ? 0.0D : Mth.clamp(curve.input().eval(this.ctx) / range, 0.0D, 1.0D);
            double[] n = curve.nodes();
            double value;
            if (n.length == 0) {
                value = 0.0D;
            } else if (n.length == 4 && curve.type().equals("bezier")) {
                double u = 1.0D - t;
                value = u * u * u * n[0] + 3 * u * u * t * n[1] + 3 * u * t * t * n[2] + t * t * t * n[3];
            } else {
                double p = t * (n.length - 1);
                int i = Math.min(n.length - 2, (int) Math.floor(p));
                i = Math.max(0, i);
                value = n.length == 1 ? n[0] : n[i] + (n[i + 1] - n[i]) * (p - i);
            }
            this.ctx.set(curve.var(), value);
        }
    }

    private Vec3 parametricPosition() {
        Vec3 rel = new Vec3(this.def.param[0].eval(this.ctx), this.def.param[1].eval(this.ctx), this.def.param[2].eval(this.ctx));
        Vec3 w = this.def.localRot ? this.emitter.toWorld(rel) : rel;
        Vec3 base = this.emitter.origin.add(this.localOffset);
        return base.add(w);
    }

    private boolean solid(double px, double py, double pz) {
        BlockPos pos = BlockPos.containing(px, py, pz);
        BlockState state = this.level.getBlockState(pos);
        return !state.getCollisionShape(this.level, pos).isEmpty();
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        double ageSec = this.age * DT;
        updateVars(ageSec);
        this.rollDeg += this.rollRate * DT;

        if (this.def.param != null) {
            Vec3 p = parametricPosition();
            this.x = p.x;
            this.y = p.y;
            this.z = p.z;
        } else {
            double ax = 0.0D;
            double ay = 0.0D;
            double az = 0.0D;
            if (this.def.accel != null) {
                Vec3 a = new Vec3(this.def.accel[0].eval(this.ctx), this.def.accel[1].eval(this.ctx), this.def.accel[2].eval(this.ctx));
                if (this.def.localRot) {
                    a = this.emitter.toWorld(a);
                }
                ax = a.x;
                ay = a.y;
                az = a.z;
            }
            double drag = this.def.drag == null ? 0.0D : this.def.drag.eval(this.ctx);
            this.vx += (ax - drag * this.vx) * DT;
            this.vy += (ay - drag * this.vy) * DT;
            this.vz += (az - drag * this.vz) * DT;
            double nx = this.x + this.vx * DT;
            double ny = this.y + this.vy * DT;
            double nz = this.z + this.vz * DT;
            boolean collide = this.def.collision
                    && (this.def.collisionEnabled == null || this.def.collisionEnabled.eval(this.ctx) != 0.0D);
            if (collide) {
                double r = this.def.collisionRadius;
                double rest = this.def.collisionRestitution;
                double friction = Math.max(0.0D, 1.0D - this.def.collisionDrag * DT);
                if (solid(nx, this.y, this.z)) {
                    this.vx = -this.vx * rest;
                    nx = this.x;
                }
                if (solid(this.x, this.y, nz)) {
                    this.vz = -this.vz * rest;
                    nz = this.z;
                }
                if (solid(this.x, ny + (this.vy < 0 ? -r : r), this.z)) {
                    this.vy = -this.vy * rest;
                    this.vx *= friction;
                    this.vz *= friction;
                    ny = this.y;
                }
            }
            this.x = nx;
            this.y = ny;
            this.z = nz;
        }

        if (this.hasKillSign && planeValue() * this.killSign < 0.0D) {
            this.remove();
            return;
        }
        if (!this.def.expireBlocks.isEmpty()) {
            BlockState state = this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z));
            if (this.def.expireBlocks.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())) {
                this.remove();
            }
        }
    }

    @Override
    public void remove() {
        if (this.counted) {
            this.counted = false;
            this.emitter.alive--;
        }
        super.remove();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return BedrockRenderTypes.of(this.def.material, this.def.texture);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        double ageSec = (this.age + partialTick) * DT;
        updateVars(ageSec);

        double px;
        double py;
        double pz;
        if (this.def.param != null) {
            Vec3 p = parametricPosition();
            px = p.x;
            py = p.y;
            pz = p.z;
        } else {
            px = Mth.lerp(partialTick, this.xo, this.x);
            py = Mth.lerp(partialTick, this.yo, this.y);
            pz = Mth.lerp(partialTick, this.zo, this.z);
        }
        Vec3 cam = camera.getPosition();
        float fx = (float) (px - cam.x);
        float fy = (float) (py - cam.y);
        float fz = (float) (pz - cam.z);

        float w = (float) this.def.size[0].eval(this.ctx) * 0.5F;
        float h = (float) this.def.size[1].eval(this.ctx) * 0.5F;
        if (w == 0.0F || h == 0.0F) {
            return;
        }

        float r = 1.0F;
        float g = 1.0F;
        float b = 1.0F;
        float a = 1.0F;
        if (this.def.rgba != null) {
            r = (float) this.def.rgba[0].eval(this.ctx);
            g = (float) this.def.rgba[1].eval(this.ctx);
            b = (float) this.def.rgba[2].eval(this.ctx);
            a = (float) this.def.rgba[3].eval(this.ctx);
        } else if (this.def.stops != null && this.def.stops.length > 0) {
            double t = this.def.interpolant.eval(this.ctx);
            double[] s = this.def.stops;
            int[] cols = this.def.colors;
            int hi = 0;
            while (hi < s.length && s[hi] < t) {
                hi++;
            }
            int argb;
            float[] mix = new float[4];
            if (hi == 0) {
                argb = cols[0];
                fill(mix, argb, argb, 0.0F);
            } else if (hi >= s.length) {
                argb = cols[s.length - 1];
                fill(mix, argb, argb, 0.0F);
            } else {
                float f = (float) ((t - s[hi - 1]) / Math.max(1.0E-9D, s[hi] - s[hi - 1]));
                fill(mix, cols[hi - 1], cols[hi], f);
            }
            r = mix[0];
            g = mix[1];
            b = mix[2];
            a = mix[3];
        }
        a = Mth.clamp(a, 0.0F, 1.0F);
        if (a <= 0.003F) {
            return;
        }
        r = Mth.clamp(r, 0.0F, 1.0F);
        g = Mth.clamp(g, 0.0F, 1.0F);
        b = Mth.clamp(b, 0.0F, 1.0F);

        float u0 = 0.0F;
        float v0 = 0.0F;
        float u1 = 1.0F;
        float v1 = 1.0F;
        if (this.def.hasUv) {
            if (this.def.flipbook) {
                double lifeSec = this.ctx.get(Molang.PARTICLE_LIFETIME);
                double frame = this.def.fbStretch
                        ? Math.floor(ageSec / Math.max(1.0E-6D, lifeSec) * this.def.fbMax)
                        : Math.floor(ageSec * this.def.fbFps);
                frame = this.def.fbLoop ? frame % Math.max(1.0D, this.def.fbMax) : Math.min(frame, this.def.fbMax - 1.0D);
                double bu = this.def.fbBase[0] + this.def.fbStep[0] * frame;
                double bv = this.def.fbBase[1] + this.def.fbStep[1] * frame;
                u0 = (float) (bu / this.def.texW);
                v0 = (float) (bv / this.def.texH);
                u1 = (float) ((bu + this.def.fbSize[0]) / this.def.texW);
                v1 = (float) ((bv + this.def.fbSize[1]) / this.def.texH);
            } else {
                double bu = this.def.uv[0].eval(this.ctx);
                double bv = this.def.uv[1].eval(this.ctx);
                u0 = (float) (bu / this.def.texW);
                v0 = (float) (bv / this.def.texH);
                u1 = (float) ((bu + this.def.uvSize[0].eval(this.ctx)) / this.def.texW);
                v1 = (float) ((bv + this.def.uvSize[1].eval(this.ctx)) / this.def.texH);
            }
        }

        Vector3f right = new Vector3f();
        Vector3f up = new Vector3f();
        float roll = (float) Math.toRadians(this.rollDeg + this.rollRate * partialTick * DT);
        switch (this.def.facing) {
            case "emitter_transform_xz" -> {
                right.set((float) Math.cos(roll), 0.0F, (float) Math.sin(roll));
                up.set(-(float) Math.sin(roll), 0.0F, (float) Math.cos(roll));
            }
            case "emitter_transform_yz" -> {
                Vec3 f = this.emitter.toWorld(new Vec3(0.0D, 0.0D, 1.0D));
                right.set((float) f.x, (float) f.y, (float) f.z);
                up.set(0.0F, 1.0F, 0.0F);
            }
            case "emitter_transform_xy" -> {
                Vec3 f = this.emitter.toWorld(new Vec3(1.0D, 0.0D, 0.0D));
                right.set((float) f.x, (float) f.y, (float) f.z);
                up.set(0.0F, 1.0F, 0.0F);
            }
            case "lookat_y", "rotate_y", "direction_y" -> {
                Vec3 side = new Vec3(-fz, 0.0D, fx);
                side = side.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
                right.set((float) side.x, 0.0F, (float) side.z);
                up.set(0.0F, 1.0F, 0.0F);
            }
            case "lookat_direction" -> {
                Vec3 dir;
                if (this.def.dirCustom) {
                    Vec3 d = new Vec3(this.def.customDir[0], this.def.customDir[1], this.def.customDir[2]);
                    dir = this.def.localRot ? this.emitter.toWorld(d) : d;
                } else {
                    dir = new Vec3(this.vx, this.vy, this.vz);
                }
                dir = dir.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : dir.normalize();
                Vec3 toCam = new Vec3(-fx, -fy, -fz);
                Vec3 perp = dir.cross(toCam);
                perp = perp.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : perp.normalize();
                // the long side of the quad runs along the direction
                if (w >= h) {
                    right.set((float) dir.x, (float) dir.y, (float) dir.z);
                    up.set((float) perp.x, (float) perp.y, (float) perp.z);
                } else {
                    up.set((float) dir.x, (float) dir.y, (float) dir.z);
                    right.set((float) perp.x, (float) perp.y, (float) perp.z);
                }
            }
            default -> {
                Quaternionf q = new Quaternionf(camera.rotation());
                if (roll != 0.0F) {
                    q.rotateZ(roll);
                }
                right.set(-1.0F, 0.0F, 0.0F).rotate(q);   // vanilla billboards use -x as the screen's right
                up.set(0.0F, 1.0F, 0.0F).rotate(q);
            }
        }

        int light = this.def.lit ? this.getLightColor(partialTick) : LightTexture.FULL_BRIGHT;
        float rx = right.x * w;
        float ry = right.y * w;
        float rz = right.z * w;
        float ux = up.x * h;
        float uy = up.y * h;
        float uz = up.z * h;
        vertex(buffer, fx - rx - ux, fy - ry - uy, fz - rz - uz, u0, v1, r, g, b, a, light);
        vertex(buffer, fx - rx + ux, fy - ry + uy, fz - rz + uz, u0, v0, r, g, b, a, light);
        vertex(buffer, fx + rx + ux, fy + ry + uy, fz + rz + uz, u1, v0, r, g, b, a, light);
        vertex(buffer, fx + rx - ux, fy + ry - uy, fz + rz - uz, u1, v1, r, g, b, a, light);
    }

    private static void vertex(VertexConsumer buffer, float x, float y, float z, float u, float v,
                               float r, float g, float b, float a, int light) {
        buffer.vertex(x, y, z).uv(u, v).color(r, g, b, a).uv2(light).endVertex();
    }

    private static void fill(float[] out, int c0, int c1, float f) {
        float a0 = (c0 >>> 24 & 255) / 255.0F;
        float r0 = (c0 >> 16 & 255) / 255.0F;
        float g0 = (c0 >> 8 & 255) / 255.0F;
        float b0 = (c0 & 255) / 255.0F;
        float a1 = (c1 >>> 24 & 255) / 255.0F;
        float r1 = (c1 >> 16 & 255) / 255.0F;
        float g1 = (c1 >> 8 & 255) / 255.0F;
        float b1 = (c1 & 255) / 255.0F;
        out[0] = r0 + (r1 - r0) * f;
        out[1] = g0 + (g1 - g0) * f;
        out[2] = b0 + (b1 - b0) * f;
        out[3] = a0 + (a1 - a0) * f;
    }
}

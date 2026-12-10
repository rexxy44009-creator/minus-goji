package com.example.gojimz.world;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.GojiStats;
import com.example.gojimz.entity.GojiEntity;
import com.example.gojimz.net.GojiNet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Things that keep going after the animation has moved on (and that must survive Godzilla changing
 * state or dying mid-way): breath split, nuke crater, leaf clearing, fallout.
 */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GojiWorldTasks {
    public interface Task {
        /** Returns true when the task is finished. */
        boolean tick(MinecraftServer server);
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();
    private static Fallout activeFallout;

    private GojiWorldTasks() {}

    public static void add(Task task) {
        PENDING.add(task);
    }

    public static void startBreathSplit(ServerLevel level, UUID gojiId, Vec3 pos, float yawDegrees) {
        add(new BreathSplit(level.dimension(), gojiId, pos, yawDegrees));
    }

    public static void startNuke(ServerLevel level, int cx, int cy, int cz) {
        add(new NukeBlast(level.dimension(), cx, cy, cz));
    }

    public static void startBreakAround(ServerLevel level, int cx, int y, int cz) {
        add(new BreakAround(level.dimension(), cx, y, cz));
    }

    public static void startFallout(ServerLevel level, Vec3 center) {
        MinecraftServer server = level.getServer();
        long now = server.overworld().getGameTime();
        if (activeFallout != null) {
            activeFallout.center = center;
            activeFallout.dim = level.dimension();
            activeFallout.end = now + GojiStats.FALLOUT_DURATION_TICKS;
            return;
        }
        activeFallout = new Fallout(level.dimension(), center, now + GojiStats.FALLOUT_DURATION_TICKS);
        add(activeFallout);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        if (TASKS.isEmpty()) {
            return;
        }
        TASKS.removeIf(task -> task.tick(server));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TASKS.clear();
        PENDING.clear();
        activeFallout = null;
    }

    // ------------------------------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------------------------------

    private static void ensureChunk(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
    }

    private static void clearAir(ServerLevel level, int x, int z, int y0, int y1) {
        ensureChunk(level, x, z);
        int lo = Math.max(level.getMinBuildHeight(), y0);
        int hi = Math.min(level.getMaxBuildHeight() - 1, y1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = lo; y <= hi; y++) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(Blocks.BEDROCK)) {
                continue;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // noise from minus_z_nuke.js
    private static double hash(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * (int) 2246822519L;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFFFFL) / 4294967296.0D;
    }

    private static double vnoise(double x, double z, int seed) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double sx = fx * fx * (3 - 2 * fx);
        double sz = fz * fz * (3 - 2 * fz);
        double a = hash(ix, iz, seed);
        double b = hash(ix + 1, iz, seed);
        double c = hash(ix, iz + 1, seed);
        double d = hash(ix + 1, iz + 1, seed);
        return a + (b - a) * sx + (c - a) * sz + (a - b - c + d) * sx * sz;
    }

    private static double fbm(double x, double z, int seed, double scale) {
        return vnoise(x / scale, z / scale, seed) * 0.65D + vnoise(x / (scale / 2.3D), z / (scale / 2.3D), seed + 7) * 0.35D;
    }

    // ------------------------------------------------------------------------------------------
    // breath split (breath_split.js): a corridor in front of him is cleared and everything in it is hit
    // ------------------------------------------------------------------------------------------

    private static final class BreathSplit implements Task {
        private final ResourceKey<Level> dim;
        private final UUID gojiId;
        private final Vec3 origin;
        private final double fx;
        private final double fz;
        private final double rx;
        private final double rz;
        private final int baseY;
        private final Set<Long> cleared = new HashSet<>();
        private double front = GojiStats.BREATH_START_AT;
        private int age;

        BreathSplit(ResourceKey<Level> dim, UUID gojiId, Vec3 origin, float yawDegrees) {
            this.dim = dim;
            this.gojiId = gojiId;
            this.origin = origin;
            double yaw = Math.toRadians(yawDegrees);
            this.fx = -Math.sin(yaw);
            this.fz = Math.cos(yaw);
            this.rx = Math.cos(yaw);
            this.rz = Math.sin(yaw);
            this.baseY = Mth.floor(origin.y);
        }

        private static double widthAt(double t) {
            return GojiStats.BREATH_WIDTH_NEAR
                    + (GojiStats.BREATH_WIDTH_FAR - GojiStats.BREATH_WIDTH_NEAR) * Math.min(1.0D, t / GojiStats.BREATH_FORWARD);
        }

        @Override
        public boolean tick(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            if (level == null || age >= GojiStats.BREATH_DURATION_TICKS) {
                return true;
            }
            age++;
            if (age % GojiStats.BREATH_DAMAGE_EVERY == 0) {
                damage(level);
            }
            if (front < GojiStats.BREATH_FORWARD) {
                advance(level);
            } else {
                for (int i = 0; i < 4; i++) {
                    double t = GojiStats.BREATH_START_AT
                            + level.random.nextDouble() * (GojiStats.BREATH_FORWARD - GojiStats.BREATH_START_AT);
                    double half = widthAt(t) / 2.0D;
                    double side = level.random.nextBoolean() ? 1.0D : -1.0D;
                    GojiFx.breathSplit(level, origin.x + fx * t + rx * half * side, baseY + 1,
                            origin.z + fz * t + rz * half * side, rx * side, rz * side, fx, fz);
                }
            }
            return false;
        }

        private void damage(ServerLevel level) {
            double reach = GojiStats.BREATH_FORWARD / 2.0D + GojiStats.BREATH_WIDTH_FAR;
            Vec3 mid = new Vec3(origin.x + fx * GojiStats.BREATH_FORWARD / 2.0D, origin.y,
                    origin.z + fz * GojiStats.BREATH_FORWARD / 2.0D);
            AABB box = new AABB(mid, mid).inflate(reach + GojiStats.BREATH_HEIGHT);
            Entity goji = level.getEntity(gojiId);
            DamageSource source = goji instanceof LivingEntity living
                    ? level.damageSources().mobAttack(living) : level.damageSources().magic();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, GojiEntity::canHarm)) {
                double dx = e.getX() - origin.x;
                double dz = e.getZ() - origin.z;
                double t = dx * fx + dz * fz;
                double side = dx * rx + dz * rz;
                if (t < GojiStats.BREATH_START_AT - 2 || t > GojiStats.BREATH_FORWARD + 2
                        || Math.abs(side) > widthAt(t) / 2.0D + 2.0D) {
                    continue;
                }
                if (e.getY() < baseY - GojiStats.BREATH_DEPTH - 2 || e.getY() > baseY + GojiStats.BREATH_HEIGHT) {
                    continue;
                }
                double dir = side >= 0 ? 1.0D : -1.0D;
                e.setDeltaMovement(rx * dir * GojiStats.BREATH_PUSH_SIDE, GojiStats.BREATH_PUSH_UP,
                        rz * dir * GojiStats.BREATH_PUSH_SIDE);
                e.hurtMarked = true;
                e.hurt(source, GojiStats.BREATH_DAMAGE);
            }
        }

        private void advance(ServerLevel level) {
            double from = front;
            double to = Math.min(GojiStats.BREATH_FORWARD, from + GojiStats.BREATH_FRONT_SPEED);
            double hw = GojiStats.BREATH_WIDTH_FAR / 2.0D + 1.0D;
            double[][] corners = {{from, -hw}, {from, hw}, {to, -hw}, {to, hw}};
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double minZ = Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;
            for (double[] c : corners) {
                double cx = origin.x + fx * c[0] + rx * c[1];
                double cz = origin.z + fz * c[0] + rz * c[1];
                minX = Math.min(minX, cx);
                maxX = Math.max(maxX, cx);
                minZ = Math.min(minZ, cz);
                maxZ = Math.max(maxZ, cz);
            }
            for (int x = Mth.floor(minX); x <= Mth.floor(maxX); x++) {
                for (int z = Mth.floor(minZ); z <= Mth.floor(maxZ); z++) {
                    double dx = x + 0.5D - origin.x;
                    double dz = z + 0.5D - origin.z;
                    double t = dx * fx + dz * fz;
                    double side = dx * rx + dz * rz;
                    if (t < from || t >= to || Math.abs(side) > widthAt(t) / 2.0D + 0.5D) {
                        continue;
                    }
                    long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
                    if (!cleared.add(key)) {
                        continue;
                    }
                    clearAir(level, x, z, baseY - GojiStats.BREATH_DEPTH, baseY + GojiStats.BREATH_HEIGHT);
                }
            }
            int spawns = 0;
            for (double t = from; t < to && spawns < 10; t += 1.0D) {
                if (((int) Math.floor(t)) % 3 != 0) {
                    continue;
                }
                double half = widthAt(t) / 2.0D;
                double cx = origin.x + fx * t;
                double cz = origin.z + fz * t;
                GojiFx.breathSplit(level, cx + rx * half, baseY + 1, cz + rz * half, rx, rz, fx, fz);
                GojiFx.breathSplit(level, cx - rx * half, baseY + 1, cz - rz * half, -rx, -rz, fx, fz);
                spawns += 2;
            }
            front = to;
        }
    }

    // ------------------------------------------------------------------------------------------
    // nuke crater (minus_z_nuke.js): water removed, rough hole carved, shell lined with blackstone /
    // basalt / tuff, then fires are scattered and leaves wiped out
    // ------------------------------------------------------------------------------------------

    private static final class Col {
        int x;
        int z;
        double d;
        int[] water;
        int[] clear;
        final List<int[]> lining = new ArrayList<>();
        BlockState block;
    }

    private static final class NukeBlast implements Task {
        private final ResourceKey<Level> dim;
        private final int cx;
        private final int cy;
        private final int cz;
        private final int seed;
        private final RandomSource rnd = RandomSource.create();
        private List<Col> cols;
        private int index;

        NukeBlast(ResourceKey<Level> dim, int cx, int cy, int cz) {
            this.dim = dim;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.seed = rnd.nextInt(1_000_000);
        }

        private BlockState zoneBlock(double dist, int x, int z) {
            double j = dist + (fbm(x, z, seed + 3, 9) - 0.5D) * 2.0D * GojiStats.NUKE_ZONE_BLUR;
            BlockState block = j < 29 ? Blocks.BLACKSTONE.defaultBlockState()
                    : j < 70 ? Blocks.SMOOTH_BASALT.defaultBlockState() : Blocks.TUFF.defaultBlockState();
            double r = rnd.nextDouble();
            if (r < 0.03D) {
                return Blocks.GRAVEL.defaultBlockState();
            }
            if (r < 0.05D) {
                return Blocks.MUD.defaultBlockState();
            }
            if (r < 0.07D) {
                return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            }
            return block;
        }

        private void build(ServerLevel level) {
            cols = new ArrayList<>();
            int lo = level.getMinBuildHeight();
            int hi = level.getMaxBuildHeight() - 1;
            double wobble = GojiStats.NUKE_EDGE_WOBBLE;
            int hole = GojiStats.NUKE_HOLE_RADIUS;
            int ro = hole + GojiStats.NUKE_SHELL;
            int wr = Math.max(GojiStats.NUKE_WATER_RADIUS, (int) Math.ceil(ro * (1 + wobble)));
            for (int dx = -wr; dx <= wr; dx++) {
                for (int dz = -wr; dz <= wr; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > wr * wr) {
                        continue;
                    }
                    double d = Math.sqrt(d2);
                    int wx = cx + dx;
                    int wz = cz + dz;
                    Col col = new Col();
                    col.x = wx;
                    col.z = wz;
                    col.d = d;
                    col.block = zoneBlock(d, wx, wz);
                    if (d <= GojiStats.NUKE_WATER_RADIUS) {
                        int hw = (int) Math.floor(Math.sqrt(GojiStats.NUKE_WATER_RADIUS * GojiStats.NUKE_WATER_RADIUS - d2));
                        col.water = new int[] {Math.max(lo, cy - hw), Math.min(hi, cy + hw)};
                    }
                    double rHole = hole * (1 + (fbm(wx, wz, seed + 11, 22) - 0.5D) * 2.0D * wobble);
                    double rOut = Math.max(rHole + 4, ro * (1 + (fbm(wx, wz, seed + 23, 26) - 0.5D) * 2.0D * wobble));
                    if (d <= rOut) {
                        int jit = (int) Math.round((fbm(wx, wz, seed + 31, 5) - 0.5D) * 2.0D * GojiStats.NUKE_FLOOR_JITTER);
                        int hO = (int) Math.floor(Math.sqrt(rOut * rOut - d2)) + jit;
                        boolean inner = d <= rHole;
                        int hI = inner ? Math.max(0, (int) Math.floor(Math.sqrt(rHole * rHole - d2)) + jit) : -1;
                        if (inner) {
                            col.clear = new int[] {Math.max(lo, cy - hI), Math.min(hi, cy + hI)};
                        }
                        col.lining.add(new int[] {Math.max(lo, cy - hO), Math.min(hi, cy - hI - 1)});
                        if (inner) {
                            col.lining.add(new int[] {Math.max(lo, cy + hI + 1), Math.min(hi, cy + hO)});
                        }
                    }
                    cols.add(col);
                }
            }
            cols.sort(Comparator.comparingDouble(c -> c.d));
        }

        @Override
        public boolean tick(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            if (level == null) {
                return true;
            }
            if (cols == null) {
                build(level);
            }
            int n = 0;
            while (n < GojiStats.NUKE_COLUMNS_PER_TICK && index < cols.size()) {
                process(level, cols.get(index++));
                n++;
            }
            if (index >= cols.size()) {
                scatterFire(level);
                add(new LeafClear(dim, cx, cy, cz));
                return true;
            }
            return false;
        }

        private void process(ServerLevel level, Col q) {
            ensureChunk(level, q.x, q.z);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            if (q.water != null) {
                for (int y = q.water[0]; y <= q.water[1]; y++) {
                    pos.set(q.x, y, q.z);
                    if (level.getFluidState(pos).is(FluidTags.WATER)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            if (q.clear != null) {
                for (int y = q.clear[0]; y <= q.clear[1]; y++) {
                    pos.set(q.x, y, q.z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && !state.is(Blocks.BEDROCK)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            for (int[] seg : q.lining) {
                for (int y = seg[0]; y <= seg[1]; y++) {
                    pos.set(q.x, y, q.z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.is(Blocks.BEDROCK) || state.is(Blocks.WATER)) {
                        continue;
                    }
                    level.setBlock(pos, q.block, Block.UPDATE_CLIENTS);
                }
            }
        }

        private boolean isLining(BlockState s) {
            return s.is(Blocks.BLACKSTONE) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.TUFF)
                    || s.is(Blocks.GRAVEL) || s.is(Blocks.MUD) || s.is(Blocks.COBBLED_DEEPSLATE);
        }

        private void scatterFire(ServerLevel level) {
            int ro = GojiStats.NUKE_HOLE_RADIUS + GojiStats.NUKE_SHELL;
            int nPatch = 6 + rnd.nextInt(3);
            double[][] patches = new double[nPatch][4];
            double totalW = 0.0D;
            for (int i = 0; i < nPatch; i++) {
                double a = rnd.nextDouble() * Math.PI * 2.0D;
                double r = Math.sqrt(rnd.nextDouble()) * ro * 0.85D;
                patches[i][0] = cx + Math.cos(a) * r;
                patches[i][1] = cz + Math.sin(a) * r;
                patches[i][2] = 3.0D + rnd.nextDouble() * 6.0D;
                patches[i][3] = 0.5D + rnd.nextDouble();
                totalW += patches[i][3];
            }
            int placed = 0;
            for (int n = 0; n < GojiStats.NUKE_FIRE_COUNT * 6 && placed < GojiStats.NUKE_FIRE_COUNT; n++) {
                double x;
                double z;
                if (rnd.nextDouble() < 0.18D) {
                    double a = rnd.nextDouble() * Math.PI * 2.0D;
                    double r = Math.sqrt(rnd.nextDouble()) * ro;
                    x = cx + Math.cos(a) * r;
                    z = cz + Math.sin(a) * r;
                } else {
                    double pick = rnd.nextDouble() * totalW;
                    double[] p = patches[0];
                    for (double[] q : patches) {
                        pick -= q[3];
                        if (pick <= 0.0D) {
                            p = q;
                            break;
                        }
                    }
                    x = p[0] + rnd.nextGaussian() * p[2];
                    z = p[1] + rnd.nextGaussian() * p[2];
                }
                int bx = Mth.floor(x);
                int bz = Mth.floor(z);
                if (!level.hasChunkAt(new BlockPos(bx, cy, bz))) {
                    continue;
                }
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;
                BlockPos top = new BlockPos(bx, topY, bz);
                BlockPos above = top.above();
                if (!isLining(level.getBlockState(top)) || !level.getBlockState(above).isAir()) {
                    continue;
                }
                if (rnd.nextDouble() < 0.8D) {
                    level.setBlock(top, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(above, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed++;
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // leaves wiped out around the crater, from the middle outwards
    // ------------------------------------------------------------------------------------------

    private static final class LeafClear implements Task {
        private final ResourceKey<Level> dim;
        private final int cx;
        private final int cy;
        private final int cz;
        private List<Col> cols;
        private int index;

        LeafClear(ResourceKey<Level> dim, int cx, int cy, int cz) {
            this.dim = dim;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
        }

        private void build(ServerLevel level) {
            cols = new ArrayList<>();
            RandomSource rnd = RandomSource.create();
            int seed = rnd.nextInt(1_000_000);
            double wobble = GojiStats.NUKE_EDGE_WOBBLE;
            int wr = (int) Math.ceil(GojiStats.LEAF_RADIUS * (1 + wobble));
            for (int dx = -wr; dx <= wr; dx++) {
                for (int dz = -wr; dz <= wr; dz++) {
                    double d = Math.hypot(dx, dz);
                    double edge = GojiStats.LEAF_RADIUS * (1 + (fbm(cx + dx, cz + dz, seed, 40) - 0.5D) * 2.0D * wobble);
                    if (d > edge) {
                        continue;
                    }
                    double fade = d > edge * 0.85D ? (edge - d) / (edge * 0.15D) : 1.0D;
                    if (rnd.nextDouble() > fade) {
                        continue;
                    }
                    Col c = new Col();
                    c.x = cx + dx;
                    c.z = cz + dz;
                    c.d = d;
                    cols.add(c);
                }
            }
            cols.sort(Comparator.comparingDouble(c -> c.d));
        }

        @Override
        public boolean tick(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            if (level == null) {
                return true;
            }
            if (cols == null) {
                build(level);
            }
            int y0 = Math.max(level.getMinBuildHeight(), cy - GojiStats.LEAF_Y_DOWN);
            int y1 = Math.min(level.getMaxBuildHeight() - 1, cy + GojiStats.LEAF_Y_UP);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int n = 0;
            while (n < GojiStats.LEAF_PER_TICK && index < cols.size()) {
                Col q = cols.get(index++);
                n++;
                if (!level.hasChunkAt(pos.set(q.x, cy, q.z))) {
                    continue;
                }
                for (int y = y0; y <= y1; y++) {
                    pos.set(q.x, y, q.z);
                    if (level.getBlockState(pos).is(BlockTags.LEAVES)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            return index >= cols.size();
        }
    }

    // ------------------------------------------------------------------------------------------
    // fallout (nuke_fallout.js): 90 s of poison, nausea, weakness and slowness plus fog within 500 blocks
    // ------------------------------------------------------------------------------------------

    private static final class Fallout implements Task {
        private ResourceKey<Level> dim;
        private Vec3 center;
        private long end;
        private final Set<UUID> fogged = new HashSet<>();
        private int age;

        Fallout(ResourceKey<Level> dim, Vec3 center, long end) {
            this.dim = dim;
            this.center = center;
            this.end = end;
        }

        private static void give(LivingEntity e) {
            int d = GojiStats.FALLOUT_REFRESH_TICKS + 40;
            e.addEffect(new MobEffectInstance(MobEffects.POISON, d, 5, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, d, 0, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, d, 1, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, d, 1, false, false));
        }

        private static void clear(LivingEntity e) {
            e.removeEffect(MobEffects.POISON);
            e.removeEffect(MobEffects.CONFUSION);
            e.removeEffect(MobEffects.WEAKNESS);
            e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }

        @Override
        public boolean tick(MinecraftServer server) {
            long now = server.overworld().getGameTime();
            if (now >= end) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (fogged.remove(p.getUUID())) {
                        GojiNet.sendTo(p, GojiNet.fog(false));
                        clear(p);
                    }
                }
                activeFallout = null;
                return true;
            }
            if (age++ % GojiStats.FALLOUT_REFRESH_TICKS != 0) {
                return false;
            }
            ServerLevel level = server.getLevel(dim);
            if (level == null) {
                return false;
            }
            double r2 = (double) GojiStats.FALLOUT_RADIUS * GojiStats.FALLOUT_RADIUS;
            Set<UUID> inside = new HashSet<>();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.level() != level || p.distanceToSqr(center) > r2) {
                    continue;
                }
                inside.add(p.getUUID());
                if (p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
                    give(p);
                }
                boolean noFog = p.getTags().contains("no_nuke_fog");
                if (fogged.contains(p.getUUID()) && noFog) {
                    GojiNet.sendTo(p, GojiNet.fog(false));
                    fogged.remove(p.getUUID());
                } else if (!fogged.contains(p.getUUID()) && !noFog) {
                    GojiNet.sendTo(p, GojiNet.fog(true));
                    fogged.add(p.getUUID());
                }
            }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (fogged.contains(p.getUUID()) && !inside.contains(p.getUUID())) {
                    GojiNet.sendTo(p, GojiNet.fog(false));
                    clear(p);
                    fogged.remove(p.getUUID());
                }
            }
            AABB box = new AABB(center, center).inflate(GojiStats.FALLOUT_RADIUS);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e instanceof GojiEntity || e instanceof Player || e.distanceToSqr(center) > r2) {
                    continue;
                }
                give(e);
            }
            return false;
        }
    }

    // ------------------------------------------------------------------------------------------
    // ocean spawn: whatever hangs over the spot he rises from (cliffs, ice, islands) is cleared
    // ------------------------------------------------------------------------------------------

    private static final class BreakAround implements Task {
        private final ResourceKey<Level> dim;
        private final int y;
        private final List<int[]> cols = new ArrayList<>();

        BreakAround(ResourceKey<Level> dim, int cx, int y, int cz) {
            this.dim = dim;
            this.y = y;
            int r = GojiStats.OCEAN_BREAK_RADIUS;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= r * r) {
                        cols.add(new int[] {cx + dx, cz + dz});
                    }
                }
            }
        }

        @Override
        public boolean tick(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            if (level == null) {
                return true;
            }
            int y0 = y + 1;
            int y1 = Math.min(level.getMaxBuildHeight() - 1, y + GojiStats.OCEAN_BREAK_HEIGHT);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int n = 0; n < 150 && !cols.isEmpty(); n++) {
                int[] c = cols.remove(cols.size() - 1);
                ensureChunk(level, c[0], c[1]);
                for (int yy = y0; yy <= y1; yy++) {
                    pos.set(c[0], yy, c[1]);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.is(Blocks.BEDROCK) || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            return cols.isEmpty();
        }
    }
}

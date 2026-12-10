package com.example.gojimz.world;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.GojiStats;
import com.example.gojimz.entity.GojiEntity;
import com.example.gojimz.registry.ModEntities;
import com.example.gojimz.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Decides when and where Godzilla shows up (minus_zero_attack.js).
 * <ul>
 *   <li>Shore event: a survival player who stays near deep ocean water sees smoke rise from the sea, then
 *       he rises out of the water and roars.</li>
 *   <li>Escaping him gives you "Godzilla's Omen"; with the omen, a village near you draws him in.</li>
 *   <li>A random distant roar is played for everyone every few minutes.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GojiDirector {
    public static final String OMEN_TAG = "goji_omen";
    public static final String EVENT_TAG = "goji_event";
    public static final String OCEAN_TAG = "goji_ocean";
    public static final String LEAVING_TAG = "goji_leaving";
    public static final String LOST_TAG = "goji_lost";

    private static final class VillageEvent {
        Vec3 village;
        long born;
        long lostAt;
        boolean lost;
    }

    private static final class OceanEvent {
        final Set<UUID> met = new HashSet<>();
        long idleSince;
        Vec3 last;
        ResourceKey<Level> dim;
    }

    private static final class Warning {
        ResourceKey<Level> dim;
        int x;
        int y;
        int z;
        int ticksLeft;
        UUID player;
    }

    private static final Map<UUID, VillageEvent> ACTIVE = new HashMap<>();
    private static final Map<UUID, OceanEvent> OCEAN = new HashMap<>();
    private static final Map<UUID, List<Vec3>> VISITED = new HashMap<>();
    private static final Map<UUID, Long> DESPAWN_AT = new HashMap<>();
    private static final Map<UUID, Integer> SHORE = new HashMap<>();
    private static final Set<UUID> KILLED = new HashSet<>();
    private static final Set<UUID> ESCAPED = new HashSet<>();
    private static Warning warning;
    private static long shoreCooldownUntil;
    private static long nextGhidorah = -1L;

    private GojiDirector() {}

    // ------------------------------------------------------------------------------------------
    // public hooks
    // ------------------------------------------------------------------------------------------

    public static void markKilled(UUID id) {
        KILLED.add(id);
    }

    public static void despawn(MinecraftServer server, Entity goji) {
        goji.addTag(LEAVING_TAG);
        DESPAWN_AT.put(goji.getUUID(), server.overworld().getGameTime() + GojiStats.DESPAWN_GRACE);
    }

    /** /gojimz ocean: start the shore event next to this player right now. */
    public static String forceShore(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return "no server";
        }
        if (anyGoji(server)) {
            return "a Godzilla already exists (only one allowed)";
        }
        if (warning != null) {
            return "the shore event is already starting";
        }
        return startWarning(player.serverLevel(), player) ? "smoke is rising from the sea..." : "no deep water found around you";
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        OCEAN.clear();
        VISITED.clear();
        DESPAWN_AT.clear();
        SHORE.clear();
        KILLED.clear();
        ESCAPED.clear();
        warning = null;
        nextGhidorah = -1L;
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
        long now = server.overworld().getGameTime();
        tickDespawns(server, now);
        if (warning != null) {
            tickWarning(server, now);
        }
        if (now % 20 == 0) {
            if (GojiStats.SHORE_ENABLED) {
                shoreCheck(server, now);
            }
            oceanTick(server, now);
            villageEventTick(server, now);
            ghidorah(server, now);
        }
        if (now % GojiStats.VILLAGE_SCAN_EVERY == 0) {
            villageScan(server, now);
        }
        if (GojiStats.RANDOM_OCEAN_ENABLED && now % (20 * 60) == 0 && server.overworld().random.nextFloat() < 0.5F) {
            List<ServerPlayer> players = server.overworld().players();
            if (!players.isEmpty() && warning == null && !anyGoji(server)) {
                startWarning(server.overworld(), players.get(server.overworld().random.nextInt(players.size())));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------------------------------

    private static double hdist(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static Entity find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e != null) {
                return e;
            }
        }
        return null;
    }

    private static boolean anyGoji(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (!level.getEntities(ModEntities.GOJI.get(), e -> !e.getTags().contains(LEAVING_TAG)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void tickDespawns(MinecraftServer server, long now) {
        if (DESPAWN_AT.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> it = DESPAWN_AT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now < entry.getValue()) {
                continue;
            }
            Entity e = find(server, entry.getKey());
            if (e != null) {
                e.discard();
            }
            it.remove();
        }
    }

    private static void giveOmen(ServerPlayer player) {
        if (player.getTags().contains(OMEN_TAG)) {
            return;
        }
        player.addTag(OMEN_TAG);
        player.displayClientMessage(Component.literal("\u00a77You escaped... but Godzilla remembers. \u00a7r\u00a76(Godzilla's Omen)"), true);
    }

    // ------------------------------------------------------------------------------------------
    // shore event: stay near the sea, smoke rises, he rises out of the water and roars
    // ------------------------------------------------------------------------------------------

    /** y of the water surface if there is deep water (OCEAN_DEPTH blocks) at x,z near sea level, else null. */
    private static Integer oceanSpot(ServerLevel level, int x, int z) {
        int sea = level.getSeaLevel();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Integer top = null;
        for (int y = sea + 3; y >= sea - 3; y--) {
            pos.set(x, y, z);
            if (!level.hasChunkAt(pos)) {
                return null;
            }
            if (level.getBlockState(pos).is(Blocks.WATER)) {
                top = y;
                break;
            }
        }
        if (top == null) {
            return null;
        }
        pos.set(x, top - GojiStats.OCEAN_DEPTH, z);
        return level.getBlockState(pos).is(Blocks.WATER) ? top : null;
    }

    private static boolean nearShore(ServerLevel level, ServerPlayer player) {
        if (Math.abs(player.getY() - level.getSeaLevel()) > 12.0D) {
            return false;
        }
        BlockPos below = player.blockPosition().below(2);
        if (player.isInWater() && level.getFluidState(below).isSource()) {
            return false;   // swimming in deep water is not "on the shore"
        }
        for (int step = 0; step < 16; step++) {
            double angle = step * (Math.PI / 8.0D);
            for (int r = 6; r <= GojiStats.SHORE_RANGE; r += 6) {
                int x = Mth.floor(player.getX() + Math.cos(angle) * r);
                int z = Mth.floor(player.getZ() + Math.sin(angle) * r);
                if (oceanSpot(level, x, z) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void shoreCheck(MinecraftServer server, long now) {
        ServerLevel overworld = server.overworld();
        for (ServerPlayer player : overworld.players()) {
            if (player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
                SHORE.remove(player.getUUID());
                continue;
            }
            int t = SHORE.getOrDefault(player.getUUID(), 0);
            t = nearShore(overworld, player) ? t + 20 : Math.max(0, t - 40);
            SHORE.put(player.getUUID(), t);
            if (t >= GojiStats.SHORE_STAY_TICKS && warning == null && now >= shoreCooldownUntil
                    && OCEAN.isEmpty() && ACTIVE.isEmpty() && !anyGoji(server)) {
                if (startWarning(overworld, player)) {
                    SHORE.put(player.getUUID(), 0);
                } else {
                    SHORE.put(player.getUUID(), GojiStats.SHORE_STAY_TICKS / 2);
                }
            }
        }
    }

    private static boolean startWarning(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < GojiStats.OCEAN_TRIES; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double dist = GojiStats.OCEAN_MIN_DIST
                    + level.random.nextDouble() * (GojiStats.OCEAN_MAX_DIST - GojiStats.OCEAN_MIN_DIST);
            int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);
            Integer y = oceanSpot(level, x, z);
            if (y == null) {
                continue;
            }
            Warning w = new Warning();
            w.dim = level.dimension();
            w.x = x;
            w.y = y;
            w.z = z;
            w.ticksLeft = GojiStats.SHORE_WARNING_TICKS;
            w.player = player.getUUID();
            warning = w;
            return true;
        }
        return false;
    }

    private static void tickWarning(MinecraftServer server, long now) {
        Warning w = warning;
        ServerLevel level = server.getLevel(w.dim);
        if (level == null) {
            warning = null;
            return;
        }
        w.ticksLeft--;
        if (w.ticksLeft % 4 == 0) {
            double progress = 1.0D - (double) w.ticksLeft / GojiStats.SHORE_WARNING_TICKS;
            int more = (int) (progress * 8.0D);
            double x = w.x + 0.5D;
            double y = w.y + 1.0D;
            double z = w.z + 0.5D;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(x, y, z) > 160.0D * 160.0D) {
                    continue;
                }
                level.sendParticles(player, ParticleTypes.LARGE_SMOKE, true, x, y, z, 4 + more, 4.0D, 1.0D, 4.0D, 0.02D);
                level.sendParticles(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, y, z, 2 + more / 2, 3.0D, 0.5D, 3.0D, 0.04D);
                level.sendParticles(player, ParticleTypes.BUBBLE, true, x, y - 1.0D, z, 10 + more, 4.0D, 2.0D, 4.0D, 0.1D);
            }
        }
        if (w.ticksLeft <= 0) {
            warning = null;
            spawnOcean(server, level, w, now);
        }
    }

    private static void spawnOcean(MinecraftServer server, ServerLevel level, Warning w, long now) {
        GojiEntity goji = ModEntities.GOJI.get().create(level);
        if (goji == null) {
            return;
        }
        double x = w.x + 0.5D;
        double y = w.y + 0.5D;
        double z = w.z + 0.5D;
        float yaw = level.random.nextFloat() * 360.0F;
        ServerPlayer target = server.getPlayerList().getPlayer(w.player);
        if (target != null && target.level() == level) {
            yaw = (float) (Mth.atan2(target.getZ() - z, target.getX() - x) * (180.0D / Math.PI)) - 90.0F;
        }
        goji.moveTo(x, y, z, yaw, 0.0F);
        goji.setYHeadRot(yaw);
        goji.yBodyRot = yaw;
        goji.startOceanSpawn();
        goji.addTag(OCEAN_TAG);
        if (!level.addFreshEntity(goji)) {
            return;
        }
        registerOcean(goji, level, now);
        GojiWorldTasks.startBreakAround(level, w.x, w.y, w.z);
        shoreCooldownUntil = now + GojiStats.SHORE_COOLDOWN_TICKS;
    }

    private static void registerOcean(Entity goji, ServerLevel level, long now) {
        OceanEvent ev = new OceanEvent();
        ev.idleSince = now;
        ev.last = goji.position();
        ev.dim = level.dimension();
        OCEAN.put(goji.getUUID(), ev);
    }

    private static void escaped(MinecraftServer server, UUID id, OceanEvent st) {
        Set<UUID> got = new HashSet<>();
        for (UUID pid : st.met) {
            ServerPlayer p = server.getPlayerList().getPlayer(pid);
            if (p != null && p.isAlive()) {
                giveOmen(p);
                got.add(pid);
            }
        }
        ServerLevel level = server.getLevel(st.dim);
        if (level != null) {
            for (ServerPlayer p : level.players()) {
                if (!got.contains(p.getUUID()) && hdist(p.position(), st.last) <= GojiStats.OMEN_AREA) {
                    giveOmen(p);
                }
            }
        }
        ESCAPED.add(id);
    }

    private static void oceanTick(MinecraftServer server, long now) {
        // pick up ocean Godzillas that were saved with the world
        ServerLevel overworld = server.overworld();
        for (GojiEntity g : overworld.getEntities(ModEntities.GOJI.get(),
                e -> e.getTags().contains(OCEAN_TAG) && !e.getTags().contains(LEAVING_TAG))) {
            if (ESCAPED.contains(g.getUUID())) {
                despawn(server, g);
            } else if (!OCEAN.containsKey(g.getUUID())) {
                registerOcean(g, overworld, now);
            }
        }

        Iterator<Map.Entry<UUID, OceanEvent>> it = OCEAN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, OceanEvent> entry = it.next();
            UUID id = entry.getKey();
            OceanEvent st = entry.getValue();
            ServerLevel level = server.getLevel(st.dim);
            Entity g = level == null ? null : level.getEntity(id);
            if (g == null || !g.isAlive()) {
                if (KILLED.remove(id)) {
                    it.remove();
                    continue;
                }
                if (level != null && !level.hasChunkAt(BlockPos.containing(st.last))) {
                    continue;   // probably just unloaded, wait
                }
                if (!st.met.isEmpty()) {
                    escaped(server, id, st);
                }
                it.remove();
                continue;
            }
            st.last = g.position();
            boolean anyNear = false;
            for (ServerPlayer p : level.players()) {
                double d = hdist(p.position(), g.position());
                if (d <= GojiStats.CHASE_RANGE) {
                    st.met.add(p.getUUID());
                }
                if (d <= GojiStats.OMEN_AREA) {
                    anyNear = true;
                }
            }
            if (anyNear) {
                st.idleSince = now;
            }
            boolean escapedNow = false;
            for (UUID pid : st.met) {
                ServerPlayer p = server.getPlayerList().getPlayer(pid);
                if (p != null && p.isAlive() && p.level() == level
                        && hdist(p.position(), g.position()) >= GojiStats.ESCAPE_RANGE) {
                    escapedNow = true;
                    break;
                }
            }
            if (escapedNow) {
                despawn(server, g);
                escaped(server, id, st);
                it.remove();
                continue;
            }
            if (st.met.isEmpty() && now - st.idleSince > GojiStats.OCEAN_IDLE_LIMIT) {
                despawn(server, g);
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // omen: a village near an omen carrier draws him in
    // ------------------------------------------------------------------------------------------

    private static Vec3 findVillage(ServerLevel level, ServerPlayer player) {
        double range = GojiStats.VILLAGE_SCAN_RANGE;
        AABB box = new AABB(player.position(), player.position()).inflate(range);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box,
                v -> v.distanceToSqr(player) <= range * range);
        if (villagers.size() < GojiStats.MIN_VILLAGERS) {
            return null;
        }
        double cx = 0.0D;
        double cy = 0.0D;
        double cz = 0.0D;
        for (Villager v : villagers) {
            cx += v.getX();
            cy += v.getY();
            cz += v.getZ();
        }
        cx /= villagers.size();
        cy /= villagers.size();
        cz /= villagers.size();
        final double mx = cx;
        final double my = cy;
        final double mz = cz;
        Vec3 centroid = new Vec3(mx, my, mz);
        Optional<BlockPos> bell = level.getPoiManager()
                .findAll(h -> h.is(PoiTypes.MEETING), p -> true, BlockPos.containing(centroid),
                        GojiStats.BELL_RANGE, PoiManager.Occupancy.ANY)
                .min((a, b) -> Double.compare(a.distToCenterSqr(mx, my, mz), b.distToCenterSqr(mx, my, mz)));
        return bell.map(Vec3::atCenterOf).orElse(centroid);
    }

    private static void villageScan(MinecraftServer server, long now) {
        if (!GojiStats.VILLAGE_EVENT_ENABLED || !ACTIVE.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.getTags().contains(OMEN_TAG) || ACTIVE.size() >= 1) {
                continue;
            }
            ServerLevel level = player.serverLevel();
            Vec3 village = findVillage(level, player);
            if (village == null) {
                continue;
            }
            List<Vec3> seen = VISITED.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
            boolean known = false;
            for (Vec3 c : seen) {
                if (hdist(c, village) < GojiStats.SAME_VILLAGE) {
                    known = true;
                    break;
                }
            }
            if (known || anyGoji(server)) {
                continue;
            }
            if (spawnVillageGoji(level, village, now)) {
                seen.add(village);
                if (GojiStats.CONSUME_OMEN) {
                    player.removeTag(OMEN_TAG);
                }
            }
        }
    }

    private static boolean spawnVillageGoji(ServerLevel level, Vec3 village, long now) {
        double a = level.random.nextDouble() * Math.PI * 2.0D;
        int x = Mth.floor(village.x + Math.cos(a) * GojiStats.VILLAGE_SPAWN_DISTANCE);
        int z = Mth.floor(village.z + Math.sin(a) * GojiStats.VILLAGE_SPAWN_DISTANCE);
        if (!level.hasChunkAt(new BlockPos(x, (int) village.y, z))) {
            return false;
        }
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        GojiEntity goji = ModEntities.GOJI.get().create(level);
        if (goji == null) {
            return false;
        }
        goji.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        goji.startLandSpawn();
        goji.addTag(EVENT_TAG);
        if (!level.addFreshEntity(goji)) {
            return false;
        }
        VillageEvent ev = new VillageEvent();
        ev.village = village;
        ev.born = now;
        ACTIVE.put(goji.getUUID(), ev);
        return true;
    }

    private static void villageEventTick(MinecraftServer server, long now) {
        Iterator<Map.Entry<UUID, VillageEvent>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, VillageEvent> entry = it.next();
            Entity g = find(server, entry.getKey());
            if (g == null || !g.isAlive()) {
                it.remove();
                continue;
            }
            VillageEvent st = entry.getValue();
            if (!st.lost) {
                if (now - st.born >= GojiStats.VILLAGE_STAY_TICKS) {
                    st.lost = true;
                    st.lostAt = now;
                    g.addTag(LOST_TAG);   // he stops hunting and wanders off
                    if (g instanceof GojiEntity goji) {
                        goji.setTarget(null);
                    }
                }
            } else {
                double nearest = Double.MAX_VALUE;
                if (g.level() instanceof ServerLevel level) {
                    for (ServerPlayer p : level.players()) {
                        nearest = Math.min(nearest, hdist(p.position(), g.position()));
                    }
                }
                if (nearest >= GojiStats.VILLAGE_DESPAWN_DISTANCE || now - st.lostAt > GojiStats.VILLAGE_DESPAWN_TIMEOUT) {
                    despawn(server, g);
                    it.remove();
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // random distant roar for everyone (random_ghidorah.js)
    // ------------------------------------------------------------------------------------------

    private static void ghidorah(MinecraftServer server, long now) {
        if (nextGhidorah < 0L) {
            nextGhidorah = now + nextDelay(server);
            return;
        }
        if (now < nextGhidorah) {
            return;
        }
        SoundEvent sound = ModSounds.get("entity.gojidraw_minus_zero.random_ghidorah");
        if (sound != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.playNotifySound(sound, SoundSource.AMBIENT, 1.0F, 1.0F);
            }
        }
        nextGhidorah = now + nextDelay(server);
    }

    private static long nextDelay(MinecraftServer server) {
        double seconds = GojiStats.GHIDORAH_MIN_SECONDS
                + server.overworld().random.nextDouble() * (GojiStats.GHIDORAH_MAX_SECONDS - GojiStats.GHIDORAH_MIN_SECONDS);
        return Math.round(seconds * 20.0D);
    }
}

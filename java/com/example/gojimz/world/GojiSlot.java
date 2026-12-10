package com.example.gojimz.world;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Only one Godzilla can exist in a world (gojira_mz_one.js). The world remembers which one it is. */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GojiSlot extends SavedData {
    private static final String NAME = "gojimz_slot";

    private UUID id;
    private String dim = "minecraft:overworld";
    private int x;
    private int y;
    private int z;

    public GojiSlot() {}

    public static GojiSlot load(CompoundTag tag) {
        GojiSlot slot = new GojiSlot();
        if (tag.hasUUID("Id")) {
            slot.id = tag.getUUID("Id");
            slot.dim = tag.getString("Dim");
            slot.x = tag.getInt("X");
            slot.y = tag.getInt("Y");
            slot.z = tag.getInt("Z");
        }
        return slot;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (this.id != null) {
            tag.putUUID("Id", this.id);
            tag.putString("Dim", this.dim);
            tag.putInt("X", this.x);
            tag.putInt("Y", this.y);
            tag.putInt("Z", this.z);
        }
        return tag;
    }

    public static GojiSlot get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GojiSlot::load, GojiSlot::new, NAME);
    }

    public void clear() {
        this.id = null;
        this.setDirty();
    }

    private void set(GojiEntity goji) {
        this.id = goji.getUUID();
        this.dim = goji.level().dimension().location().toString();
        this.x = goji.getBlockX();
        this.y = goji.getBlockY();
        this.z = goji.getBlockZ();
        this.setDirty();
    }

    /** Called now and then by the living Godzilla so the world knows where he is. */
    public static void update(GojiEntity goji) {
        if (goji.level().isClientSide || goji.getServer() == null) {
            return;
        }
        GojiSlot slot = get(goji.getServer());
        if (slot.id == null || slot.id.equals(goji.getUUID())) {
            slot.set(goji);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof GojiEntity goji)) {
            return;
        }
        MinecraftServer server = event.getLevel().getServer();
        if (server == null) {
            return;
        }
        GojiSlot slot = get(server);
        if (slot.id == null || slot.id.equals(goji.getUUID())) {
            slot.set(goji);
            return;
        }
        boolean existingAlive = false;
        for (ServerLevel level : server.getAllLevels()) {
            Entity other = level.getEntity(slot.id);
            if (other != null && other.isAlive()) {
                existingAlive = true;
                break;
            }
        }
        boolean areaLoaded = false;
        ServerLevel slotLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(slot.dim)));
        if (slotLevel != null) {
            areaLoaded = slotLevel.hasChunkAt(new BlockPos(slot.x, slot.y, slot.z));
        }
        if (!existingAlive && areaLoaded) {
            slot.set(goji);   // the registered one is really gone
            return;
        }
        event.setCanceled(true);
        Level level = event.getLevel();
        if (level instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (player.distanceToSqr(goji) < 64.0D * 64.0D) {
                    player.displayClientMessage(Component.literal("\u00a7cOnly one Godzilla can exist in this world."), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof GojiEntity goji)) {
            return;
        }
        MinecraftServer server = event.getLevel().getServer();
        Entity.RemovalReason reason = goji.getRemovalReason();
        if (server != null && reason != null && reason.shouldDestroy()) {
            GojiSlot slot = get(server);
            if (goji.getUUID().equals(slot.id)) {
                slot.clear();
            }
        }
    }
}

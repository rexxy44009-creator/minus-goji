package com.example.gojimz.world;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;

/** g_mz_loot.mcfunction and g_mz_loot2.mcfunction: rolls of entities/g_mz_loot thrown out around him. */
public final class GojiLoot {
    private static final ResourceLocation TABLE = new ResourceLocation(GojiMZMod.MODID, "entities/g_mz_loot");

    private GojiLoot() {}

    /** Burning the body: 6 rolls at ^+-1 ^3-4 ^18. */
    public static void dropCorpseLoot(ServerLevel level, GojiEntity goji) {
        double[][] spots = {{1, 3, 18}, {-1, 3, 18}, {1, 3, 18}, {-1, 3, 18}, {1, 4, 18}, {-1, 4, 18}};
        for (double[] s : spots) {
            drop(level, goji.offset(s[0], s[1], s[2]));
        }
    }

    /** The nuke: 3 rolls at ^ ^7 ^-10 (behind him). */
    public static void dropNukeLoot(ServerLevel level, GojiEntity goji) {
        for (int i = 0; i < 3; i++) {
            drop(level, goji.offset(0.0D, 7.0D, -10.0D));
        }
    }

    private static void drop(ServerLevel level, Vec3 pos) {
        LootTable table = level.getServer().getLootData().getLootTable(TABLE);
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        for (ItemStack stack : table.getRandomItems(params)) {
            ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
            item.setDeltaMovement(level.random.nextGaussian() * 0.15D, 0.25D + level.random.nextDouble() * 0.25D,
                    level.random.nextGaussian() * 0.15D);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
    }
}

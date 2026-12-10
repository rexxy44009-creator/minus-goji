package com.example.gojimz.item;

import com.example.gojimz.GojiStats;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Eating a specimen either kills you or makes you immune to his hostility (specimen_eat.js). */
public class SpecimenItem extends GojiItem {
    public static final String SAFE_TAG = "godzilla_non_hostile";

    public SpecimenItem(Item.Properties properties, String... lines) {
        super(properties, lines);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            if (player.getTags().contains(SAFE_TAG)) {
                player.displayClientMessage(Component.literal("\u00a77You are not compatible with G cell."), true);
            } else if (level.random.nextFloat() < GojiStats.SPECIMEN_DEATH_CHANCE) {
                player.kill();
            } else {
                player.addTag(SAFE_TAG);
                player.addEffect(new MobEffectInstance(MobEffects.POISON, GojiStats.SPECIMEN_POISON_TICKS, 0));
                player.displayClientMessage(Component.literal("\u00a77You have been infected with G cell."), true);
            }
        }
        return result;
    }
}

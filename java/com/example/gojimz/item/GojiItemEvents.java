package com.example.gojimz.item;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.GojiStats;
import com.example.gojimz.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Dr. Noda's glasses (sneak to read) and the regeneration of players infected with G cell. */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GojiItemEvents {
    private static final Set<UUID> SNEAKING = new HashSet<>();

    private static final String[] NOTES = {
            "\u00a7l\u00a76The Eye of Dr. Noda",
            "\u00a7o\u00a77\"I'll leave the rest to you.\"\u00a7r  \u00a77- Dr. Kenji Noda",
            "\u00a7eThe Hibakusha",
            "\u00a7fGodzilla is hostile to anything that looks like a player, and he attacks any mob that threatens him. "
                    + "You can encounter him in the ocean. If you escape into a village he will follow, and the village will pay for it.",
            "\u00a7eHis specimen",
            "\u00a7fConsume his specimen and he will no longer be hostile to you.",
            "\u00a7eIf he falls",
            "\u00a7fHis body cannot be removed easily. Burn it with flint and steel. He drops his dorsal plate and clumps of his meat. "
                    + "The meat can be eaten, but it is very likely to kill you. It is also a way to make him stop hunting you.",
            "\u00a7eStats",
            "\u00a7cHP: \u00a7f521788 \u00a77(adaptable regeneration)   \u00a7cNormal attack: \u00a7f13950   \u00a7cStomp: \u00a7f100500",
            "\u00a7cTail swipe: \u00a7f400500   \u00a7cBite: \u00a7f33950   \u00a7cHeat ray: \u00a7f5500000"
    };

    private GojiItemEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        boolean sneaking = player.isShiftKeyDown();
        boolean wasSneaking = SNEAKING.contains(player.getUUID());
        if (sneaking && !wasSneaking) {
            SNEAKING.add(player.getUUID());
            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DR_NODA_GLASSES.get())) {
                for (String line : NOTES) {
                    player.sendSystemMessage(Component.literal(line));
                }
            }
        } else if (!sneaking && wasSneaking) {
            SNEAKING.remove(player.getUUID());
        }

        // infected players regenerate (once per second)
        if (player.tickCount % 20 == 0 && player.getTags().contains(SpecimenItem.SAFE_TAG)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, GojiStats.SPECIMEN_REGEN_AMPLIFIER, false, false));
        }
    }
}

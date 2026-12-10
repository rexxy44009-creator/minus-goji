package com.example.gojimz.item;

import com.example.gojimz.net.GojiNet;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Settings item (akiko_settings.js). Right-click switches the Godzilla themes on / off,
 * sneak + right-click switches the nuclear fog on / off.
 */
public class AkikoDrawingItem extends GojiItem {
    public static final String NO_THEME_TAG = "no_theme";
    public static final String NO_FOG_TAG = "no_nuke_fog";

    public AkikoDrawingItem(Item.Properties properties, String... lines) {
        super(properties, lines);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                toggle(serverPlayer, NO_FOG_TAG);
                if (serverPlayer.getTags().contains(NO_FOG_TAG)) {
                    GojiNet.sendTo(serverPlayer, GojiNet.fog(false));
                }
            } else {
                toggle(serverPlayer, NO_THEME_TAG);
                if (serverPlayer.getTags().contains(NO_THEME_TAG)) {
                    for (String id : new String[] {"spawn_theme", "nuke_theme"}) {
                        serverPlayer.connection.send(new ClientboundStopSoundPacket(
                                new ResourceLocation("gojidraw_mz", "entity.gojidraw_minus_zero." + id), SoundSource.HOSTILE));
                    }
                }
            }
            boolean themes = !serverPlayer.getTags().contains(NO_THEME_TAG);
            boolean fog = !serverPlayer.getTags().contains(NO_FOG_TAG);
            serverPlayer.displayClientMessage(Component.literal("\u00a76Gojira Settings  \u00a77Themes: "
                    + (themes ? "\u00a7aON" : "\u00a7cOFF") + "  \u00a77Nuclear fog: " + (fog ? "\u00a7aON" : "\u00a7cOFF")
                    + "  \u00a78(sneak + use = fog)"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void toggle(ServerPlayer player, String tag) {
        if (player.getTags().contains(tag)) {
            player.removeTag(tag);
        } else {
            player.addTag(tag);
        }
    }
}

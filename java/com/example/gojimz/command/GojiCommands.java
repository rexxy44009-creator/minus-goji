package com.example.gojimz.command;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import com.example.gojimz.registry.ModEntities;
import com.example.gojimz.world.GojiDirector;
import com.example.gojimz.world.GojiSlot;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Consumer;

/** Test commands (operators only): /gojimz heatray | corpse | ocean | omen | omen_clear | slot_clear */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GojiCommands {
    private GojiCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("gojimz")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("heatray").executes(ctx -> run(ctx, GojiEntity::debugHeatRay)))
                .then(Commands.literal("corpse").executes(ctx -> run(ctx, GojiEntity::debugCorpse)))
                .then(Commands.literal("ocean").executes(GojiCommands::ocean))
                .then(Commands.literal("omen").executes(ctx -> omen(ctx, true)))
                .then(Commands.literal("omen_clear").executes(ctx -> omen(ctx, false)))
                .then(Commands.literal("slot_clear").executes(GojiCommands::slotClear)));
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Consumer<GojiEntity> action) {
        ServerLevel level = ctx.getSource().getLevel();
        List<? extends GojiEntity> all = level.getEntities(ModEntities.GOJI.get(), e -> true);
        for (GojiEntity goji : all) {
            action.accept(goji);
        }
        int count = all.size();
        ctx.getSource().sendSuccess(() -> Component.literal("Affected " + count + " Godzilla(s)"), true);
        return count;
    }

    private static int ocean(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String result = GojiDirector.forceShore(player);
        ctx.getSource().sendSuccess(() -> Component.literal("[shore event] " + result), true);
        return 1;
    }

    private static int omen(CommandContext<CommandSourceStack> ctx, boolean give) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (give) {
            player.addTag(GojiDirector.OMEN_TAG);
        } else {
            player.removeTag(GojiDirector.OMEN_TAG);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(give ? "Godzilla's Omen applied." : "Godzilla's Omen removed."), true);
        return 1;
    }

    private static int slotClear(CommandContext<CommandSourceStack> ctx) {
        GojiSlot.get(ctx.getSource().getServer()).clear();
        ctx.getSource().sendSuccess(() -> Component.literal("Godzilla slot cleared."), true);
        return 1;
    }
}

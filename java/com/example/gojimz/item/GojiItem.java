package com.example.gojimz.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Plain item with fixed tooltip lines (the "lore" of the Bedrock items). */
public class GojiItem extends Item {
    private final List<Component> lore = new ArrayList<>();

    public GojiItem(Item.Properties properties, String... lines) {
        super(properties);
        for (String line : lines) {
            this.lore.add(Component.literal(line));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(this.lore);
    }
}

package com.example.gojimz.registry;

import com.example.gojimz.GojiMZMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GojiMZMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + GojiMZMod.MODID + ".main"))
                    .icon(() -> new ItemStack(ModItems.GOJI_SPAWN_EGG.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GOJI_SPAWN_EGG.get());
                        output.accept(ModItems.AKIKO_DRAWING.get());
                        output.accept(ModItems.DR_NODA_GLASSES.get());
                        output.accept(ModItems.GODZILLA_FLASH.get());
                        output.accept(ModItems.DORSAL_PLATE_SPECIMEN.get());
                    })
                    .build());
}

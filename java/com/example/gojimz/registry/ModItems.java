package com.example.gojimz.registry;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.item.AkikoDrawingItem;
import com.example.gojimz.item.DrNodaGlassesItem;
import com.example.gojimz.item.SpecimenItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GojiMZMod.MODID);

    private static FoodProperties specimenFood() {
        return new FoodProperties.Builder().nutrition(3).saturationMod(0.6F).alwaysEat().build();
    }

    public static final RegistryObject<Item> GOJI_SPAWN_EGG = ITEMS.register("g_minus_zero_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.GOJI, 0x1E2226, 0x3AA0FF, new Item.Properties()));

    public static final RegistryObject<Item> DORSAL_PLATE_SPECIMEN = ITEMS.register("dorsal_plate_specimen",
            () -> new SpecimenItem(new Item.Properties().stacksTo(1).food(specimenFood()),
                    "\u00a77(a non-living gojira specimen can be consumed)",
                    "\u00a75@Godzilla Minus Zero \u00a76Addon"));

    public static final RegistryObject<Item> GODZILLA_FLASH = ITEMS.register("godzilla_flash",
            () -> new SpecimenItem(new Item.Properties().stacksTo(16).food(specimenFood()),
                    "\u00a77(a non-living gojira specimen can be consumed)",
                    "\u00a75@Godzilla Minus Zero \u00a76Addon"));

    public static final RegistryObject<Item> AKIKO_DRAWING = ITEMS.register("akiko_drawing",
            () -> new AkikoDrawingItem(new Item.Properties().stacksTo(1),
                    "\u00a77(have a safe trip..)",
                    "\u00a77Use: themes on / off. Sneak + use: nuclear fog on / off.",
                    "\u00a75@Godzilla Minus Zero \u00a76Addon"));

    public static final RegistryObject<Item> DR_NODA_GLASSES = ITEMS.register("dr_noda_glasses",
            () -> new DrNodaGlassesItem(new Item.Properties().stacksTo(1),
                    "\u00a77Put it on and sneak or crouch to use it",
                    "\u00a75@Godzilla Minus Zero \u00a76Addon"));
}

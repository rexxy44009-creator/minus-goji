package com.example.gojimz.registry;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GojiMZMod.MODID);

    // Bedrock: collision_box 5 x 40
    public static final RegistryObject<EntityType<GojiEntity>> GOJI = ENTITIES.register("g_minus_zero",
            () -> EntityType.Builder.of(GojiEntity::new, MobCategory.MONSTER)
                    .sized(5.0F, 40.0F)
                    .fireImmune()
                    .clientTrackingRange(24)
                    .updateInterval(3)
                    .build(new ResourceLocation(GojiMZMod.MODID, "g_minus_zero").toString()));
}

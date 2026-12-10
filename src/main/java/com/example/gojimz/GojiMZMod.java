package com.example.gojimz;

import com.example.gojimz.entity.GojiEntity;
import com.example.gojimz.net.GojiNet;
import com.example.gojimz.registry.ModCreativeTabs;
import com.example.gojimz.registry.ModEntities;
import com.example.gojimz.registry.ModItems;
import com.example.gojimz.registry.ModSounds;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GojiMZMod.MODID)
public class GojiMZMod {
    public static final String MODID = "gojidraw_mz";

    public GojiMZMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        GojiNet.register();
        ModSounds.SOUNDS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::onAttributes);
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.GOJI.get(), GojiEntity.createAttributes().build());
    }
}

package com.example.gojimz.registry;

import com.example.gojimz.GojiMZMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/**
 * One SoundEvent per Bedrock sound definition. The ids match the keys in
 * assets/gojidraw_mz/sounds.json (converted from sound_definitions.json).
 */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, GojiMZMod.MODID);

    private static final Map<String, RegistryObject<SoundEvent>> EVENTS = new HashMap<>();

    private static final String[] IDS = {
            "entity.gojidraw_minus_zero.dorsal_charge",
            "entity.gojidraw_minus_zero.hurt",
            "entity.gojidraw_minus_zero.pass_out",
            "entity.gojidraw_minus_zero.awaken",
            "entity.gojidraw_minus_zero.bite",
            "entity.gojidraw_minus_zero.ambient",
            "entity.gojidraw_minus_zero.spawn_theme",
            "entity.gojidraw_minus_zero.nuke_theme",
            "entity.gojidraw_minus_zero.tail_swipe",
            "entity.gojidraw_minus_zero.air_raid_siren",
            "entity.gojidraw_minus_zero.swimming",
            "entity.gojidraw_minus_zero.random_ghidorah",
            "entity.gojidraw_minus_zero.spawning",
            "entity.gojidraw_minus_zero.attack",
            "entity.gojidraw_minus_zero.black_rain",
            "entity.gojidraw_minus_zero.stomp",
            "entity.gojidraw_minus_zero.powering_up",
            "entity.gojidraw_minus_zero.step",
            "entity.gojidraw_minus_zero.charging_up",
            "entity.gojidraw_minus_zero.roar1",
            "entity.gojidraw_minus_zero.roar2",
            "entity.gojidraw_minus_zero.roar3",
            "entity.gojidraw_minus_zero.dorsal_in",
            "entity.gojidraw_minus_zero.atomic_breath",
            "entity.gojidraw_minus_zero.nuke_explosion",
            "entity.gojidraw_minus_zero.regeneration"
    };

    static {
        for (String id : IDS) {
            EVENTS.put(id, SOUNDS.register(id,
                    () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(GojiMZMod.MODID, id))));
        }
    }

    /** Sound keys used inside the Bedrock animation files -> sound definition id. */
    private static final Map<String, String> ANIM_KEYS = new HashMap<>();
    static {
        String p = "entity.gojidraw_minus_zero.";
        for (String k : new String[] {"ambient", "atomic_breath", "attack", "awaken", "bite", "charging_up",
                "dorsal_charge", "dorsal_in", "pass_out", "powering_up", "regeneration", "roar1", "roar2",
                "roar3", "spawning", "step", "stomp", "swimming", "tail_swipe"}) {
            ANIM_KEYS.put(k, p + k);
        }
        ANIM_KEYS.put("nuke", p + "nuke_explosion");
    }

    /** By sound definition id, or null if there is no such event. */
    public static SoundEvent get(String id) {
        RegistryObject<SoundEvent> ro = EVENTS.get(id);
        return ro == null ? null : ro.get();
    }

    /** By the short key an animation keyframe uses (e.g. "stomp"), or null. */
    public static SoundEvent byAnimKey(String key) {
        String id = ANIM_KEYS.get(key);
        return id == null ? null : get(id);
    }
}

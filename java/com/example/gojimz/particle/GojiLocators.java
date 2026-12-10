package com.example.gojimz.particle;

import java.util.HashMap;
import java.util.Map;

/** Generated from the Bedrock client entity: locator points on the model and animation particle names. */
public final class GojiLocators {
    /** Offset in model pixels (1/16 block) and rotation in degrees, relative to the model origin. */
    public record Locator(double x, double y, double z, double rotX, double rotY, double rotZ) {}

    public static final Map<String, Locator> LOCATORS = new HashMap<>();
    /** Short names used inside the animation files -> particle definition names. */
    public static final Map<String, String> EFFECTS = new HashMap<>();

    private static void put(String name, double x, double y, double z, double rx, double ry, double rz) {
        LOCATORS.put(name, new Locator(x, y, z, rx, ry, rz));
    }

    static {
        put("ab", 0.0000, 0.0000, -870.0000, 0.0000, 0.0000, 0.0000);
        put("attack", 0.0000, 222.0000, -80.0000, -165.0000, 0.0000, 0.0000);
        put("attack_effect", 0.0000, 165.7760, -218.1045, 12.5000, 0.0000, 0.0000);
        put("brun", 0.0000, 222.0000, -80.0000, -165.0000, 0.0000, 0.0000);
        put("brun2", -15.0000, 326.0000, -132.0000, 21.3817, 6.7177, -18.8817);
        put("brun3", 15.0000, 326.0000, -132.0000, 21.3817, -6.7177, 18.8817);
        put("brun4", 20.0000, 340.0000, -124.0000, 21.3817, -6.7177, 18.8817);
        put("brun5", -20.0000, 340.0000, -124.0000, 21.3817, 6.7177, -18.8817);
        put("glow1", 0.0000, -415.0000, -1.0000, 0.0000, 0.0000, 0.0000);
        put("glow10", 0.0000, -114.0000, 30.0000, 0.0000, 0.0000, 0.0000);
        put("glow11", 0.0000, -78.0000, 43.0000, 0.0000, 0.0000, 0.0000);
        put("glow12", 0.0000, -45.0000, 52.0000, 0.0000, 0.0000, 0.0000);
        put("glow13", 0.0000, -7.0000, 66.0000, 0.0000, 0.0000, 0.0000);
        put("glow14", 0.0000, 29.0000, 85.0000, 0.0000, 0.0000, 0.0000);
        put("glow15", 0.0000, 159.0000, 71.0000, 0.0000, 0.0000, 0.0000);
        put("glow16", 0.0000, 237.0000, 51.0000, 0.0000, 0.0000, 0.0000);
        put("glow17", 0.0000, 257.0000, 26.0000, 0.0000, 0.0000, 0.0000);
        put("glow18", 0.0000, 307.0000, 17.0000, 0.0000, 0.0000, 0.0000);
        put("glow19", 0.0000, 347.0000, -31.0000, 0.0000, 0.0000, 0.0000);
        put("glow2", 0.0000, -395.0000, 17.0000, 0.0000, 0.0000, 0.0000);
        put("glow20", 0.0000, 352.0000, -83.0000, 0.0000, 0.0000, 0.0000);
        put("glow3", 0.0000, -377.0000, 21.0000, 0.0000, 0.0000, 0.0000);
        put("glow4", 0.0000, -352.0000, 20.0000, 0.0000, 0.0000, 0.0000);
        put("glow5", 0.0000, -313.0000, 23.0000, 0.0000, 0.0000, 0.0000);
        put("glow6", 0.0000, -284.0000, 27.0000, 0.0000, 0.0000, 0.0000);
        put("glow7", 0.0000, -227.0000, 29.0000, 0.0000, 0.0000, 0.0000);
        put("glow8", 0.0000, -192.0000, 33.0000, 0.0000, 0.0000, 0.0000);
        put("glow9", 0.0000, -153.0000, 38.0000, 0.0000, 0.0000, 0.0000);
        put("heat_ray", 0.0000, 326.8999, -133.0337, 30.0000, 0.0000, 0.0000);
        put("roar", 0.0000, 326.8999, -133.0337, 102.5000, 0.0000, 0.0000);
        put("step1", -82.0000, 4.0000, -88.0000, 0.0000, 0.0000, 0.0000);
        put("step2", 82.0000, 4.0000, -88.0000, 0.0000, 0.0000, 0.0000);
        put("stomp1", -82.0000, 4.0000, -132.0000, 0.0000, 0.0000, 0.0000);
        put("stomp2", 82.0000, 4.0000, -132.0000, 0.0000, 0.0000, 0.0000);
        put("tail_swipe", 0.0000, 132.0000, 0.0000, 0.0000, 0.0000, 0.0000);
        put("water", 0.0000, 0.0000, -197.0000, 180.0000, 0.0000, 0.0000);
        EFFECTS.put("tail_swipe", "tail_swipe");
        EFFECTS.put("heal", "heal");
        EFFECTS.put("godzilla_water_spray_particle", "water_spray");
        EFFECTS.put("attack_effect", "attack_effect");
        EFFECTS.put("tail_attack2", "tail_attack2");
        EFFECTS.put("tail_attack", "tail_attack");
        EFFECTS.put("slash_smear_flat_right", "slash_smear_flat_right");
        EFFECTS.put("slash_smear_flat_left", "slash_smear_flat_left");
        EFFECTS.put("brun_spark", "brun_spark");
        EFFECTS.put("brun_smoke", "brun_smoke");
        EFFECTS.put("brun_mouth", "brun_mouth");
        EFFECTS.put("atomic_up", "atomic_up");
        EFFECTS.put("atomic_glow3", "atomic_glow3");
        EFFECTS.put("atomic_glow2", "atomic_glow2");
        EFFECTS.put("atomic_glow1", "atomic_glow1");
        EFFECTS.put("power_atomic_glow", "power_atomic_glow");
        EFFECTS.put("power_atomic_glow2", "power_atomic_glow2");
        EFFECTS.put("power_atomic_glow3", "power_atomic_glow3");
        EFFECTS.put("mz_in_ab_fireball", "mz_in_ab_fireball");
        EFFECTS.put("mz_ab_fireball", "mz_ab_fireball");
        EFFECTS.put("mz_step", "mz_step");
        EFFECTS.put("mz_stomp1", "mz_stomp1");
        EFFECTS.put("mz_stomp2", "mz_stomp2");
        EFFECTS.put("mz_stomp3", "mz_stomp3");
        EFFECTS.put("mz_stomp4", "mz_stomp4");
        EFFECTS.put("mz_stomp5", "mz_stomp5");
        EFFECTS.put("mz_stomp6", "mz_stomp6");
        EFFECTS.put("mz_stomp7", "mz_stomp7");
        EFFECTS.put("breath_suck_haze", "breath_suck_haze");
        EFFECTS.put("atomic_breath", "atomic_breath");
        EFFECTS.put("mz_roar_smoke", "mz_roar_smoke");
        EFFECTS.put("mz_roar_spit", "mz_roar_spit");
        EFFECTS.put("breath_core", "breath_core");
        EFFECTS.put("breath_glow", "breath_glow");
    }

    private GojiLocators() {}
}

package com.example.gojimz.entity;

import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * The Bedrock "mark_variant" state machine. Durations are the timers of the original component groups.
 * duration -1 means "until something else changes it".
 */
public enum GojiState {
    SPAWNING(200, "spawn_st1", false, false, false),
    IDLE(-1, null, false, true, false),
    ATTACK1(40, "attack1", false, true, false),
    ATTACK2(40, "attack2", false, true, false),
    BITE(38, "bite", false, true, false),
    STOMP(83, "stomp", false, false, false),
    STOMP2(83, "stomp2", false, false, false),
    TAIL(110, "tail_swinng", false, false, false),
    ROAR(200, "roar2", false, false, false),
    ROAR2(200, "roar3", false, false, false),
    ROAR3(170, "roar4", false, false, false),
    HEAT_RAY(545, "heat_ray", false, false, false),
    BREATHING(320, "breathing", true, false, false),
    DEAD1(70, "death", false, false, true),
    DEAD2(1000, "death_still", true, false, true),
    DEAD3(175, "awaken", false, false, true),
    SPAWN_WATER(80, "spawn_in_water", false, false, false);

    private static final String PREFIX = "animation.gojidraw_g_minus_zero.";

    public final int duration;
    public final RawAnimation animation;
    public final boolean canMove;
    public final boolean corpse;

    GojiState(int duration, String animation, boolean loop, boolean canMove, boolean corpse) {
        this.duration = duration;
        this.canMove = canMove;
        this.corpse = corpse;
        if (animation == null) {
            this.animation = null;
        } else if (loop) {
            this.animation = RawAnimation.begin().thenLoop(PREFIX + animation);
        } else {
            this.animation = RawAnimation.begin().thenPlay(PREFIX + animation);
        }
    }

    public static GojiState byId(int id) {
        GojiState[] all = values();
        return id >= 0 && id < all.length ? all[id] : IDLE;
    }
}

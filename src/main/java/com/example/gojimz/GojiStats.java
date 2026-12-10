package com.example.gojimz;

/**
 * Every tunable number from the Bedrock add-on in one place.
 * Values are copied from the original scripts / behaviour JSON.
 */
public final class GojiStats {
    private GojiStats() {}

    /** Damage, damage radius, knockback radius, knockback force, knockback upward push. */
    public record AttackSpec(float damage, double damageRadius, double knockbackRadius,
                             double knockbackForce, double knockbackUp) {}

    // ---- health & regeneration (minus_zero_regeneration.js) ----
    public static final float MAX_HEALTH = 521_788F;
    public static final float MAX_HIT = 30_500F;          // every hit is capped to this
    public static final float BIG_HIT = 13_750F;          // a hit this big triggers regeneration
    public static final float LOW_HEALTH = 221_788F;      // at or below this he is "low"
    public static final float DEATH_CHANCE = 1.0F;        // chance he "dies" when hit while low
    public static final float PARTIAL_CHANCE = 0.20F;     // chance regeneration only heals partly
    public static final float PARTIAL_MIN = 0.4F;
    public static final float PARTIAL_MAX = 0.5F;
    public static final int REGEN_TICKS = 60;
    public static final int REGEN_STEP_TICKS = 4;

    // ---- movement ----
    public static final double MOVE_SPEED = 0.33D;
    public static final float MAX_TURN_DEGREES = 3.0F;    // movement.basic max_turn
    public static final double CHASE_STOP_DISTANCE = 14.0D;
    public static final int WANDER_RADIUS = 35;

    // ---- hitbox (Bedrock collision is 5 wide, its custom hit test is 30 wide) ----
    public static final float LAND_WIDTH = 12.0F;         // set to 5.0F for the exact Bedrock collision
    public static final float LAND_HEIGHT = 36.0F;
    public static final float WATER_WIDTH = 5.5F;
    public static final float WATER_HEIGHT = 4.7F;
    public static final float CORPSE_WIDTH = 5.0F;
    public static final float CORPSE_HEIGHT = 16.0F;

    // ---- attacks (animation timeline + mcfunction damage) ----
    public static final int ATTACK_TRIGGER_RANGE = 20;    // target_nearby_sensor inside_range
    public static final AttackSpec CLAW = new AttackSpec(13_950F, 20, 30, 2.1, 0.5);
    public static final AttackSpec BITE = new AttackSpec(33_950F, 25, 30, 2.1, 0.5);
    public static final AttackSpec STOMP = new AttackSpec(100_500F, 28, 35, 2.1, 0.9);
    public static final AttackSpec TAIL = new AttackSpec(400_500F, 50, 75, 3.0, 0.5);
    public static final float STEP_DAMAGE = 5.0F;
    public static final double STEP_RADIUS = 15.0D;
    public static final int STEP_INTERVAL_TICKS = 50;

    // ---- terrain destruction (goji_stomp_tail.js) ----
    public static final boolean TERRAIN_DAMAGE = true;     // still respects the mobGriefing gamerule
    public static final int CRATER_RADIUS_SQ = 36;
    public static final int CRATER_HALF_HEIGHT = 3;
    public static final int TAIL_RADIUS = 45;
    public static final int TAIL_UP = 10;
    public static final int TAIL_SWEEP_TICKS = 30;
    public static final int COLUMNS_PER_TICK = 450;

    // ---- heat ray (stage 3) ----
    public static final boolean HEAT_RAY_ENABLED = true;
    public static final int HEAT_RAY_COOLDOWN_TICKS = 2000; // brun animation is 100 s long
    public static final float HEAT_RAY_CHANCE = 0.15F;

    // ---- breath split (breath_split.js) ----
    public static final int BREATH_FORWARD = 85;
    public static final int BREATH_START_AT = 6;
    public static final double BREATH_WIDTH_NEAR = 8;
    public static final double BREATH_WIDTH_FAR = 24;
    public static final int BREATH_HEIGHT = 60;
    public static final int BREATH_DEPTH = 3;
    public static final double BREATH_FRONT_SPEED = 5;
    public static final int BREATH_DURATION_TICKS = 60;
    public static final float BREATH_DAMAGE = 5_500_000F;
    public static final double BREATH_PUSH_SIDE = 2.2;
    public static final double BREATH_PUSH_UP = 0.7;
    public static final int BREATH_DAMAGE_EVERY = 10;

    // ---- nuke (minus_z_nuke.js + gojidraw_mz_nuke.mcfunction) ----
    public static final float NUKE_DAMAGE = 5_500_000F;
    public static final double NUKE_DAMAGE_RADIUS = 180;
    public static final double NUKE_DAMAGE_UP = 15;
    public static final int NUKE_FORWARD = 85;
    public static final int NUKE_HOLE_RADIUS = 32;
    public static final int NUKE_SHELL = 18;
    public static final int NUKE_WATER_RADIUS = 80;
    public static final double NUKE_EDGE_WOBBLE = 0.13;
    public static final int NUKE_FLOOR_JITTER = 2;
    public static final double NUKE_ZONE_BLUR = 7;
    public static final int NUKE_COLUMNS_PER_TICK = 50;
    public static final int NUKE_FIRE_COUNT = 180;
    public static final int LEAF_RADIUS = 100;
    public static final int LEAF_Y_DOWN = 60;
    public static final int LEAF_Y_UP = 100;
    public static final int LEAF_PER_TICK = 150;
    public static final float SELF_INFLICT = 151_788F;       // health he loses by firing the nuke
    public static final boolean KILLS_ENDER_DRAGONS = true;  // the nuke kills Ender Dragons within 300 blocks
    public static final int POISON_TICKS = 230 * 20;
    public static final int POISON_AMPLIFIER = 3;
    public static final int EFFECT_RADIUS = 500;

    // ---- fallout (nuke_fallout.js) ----
    public static final int FALLOUT_RADIUS = 500;
    public static final int FALLOUT_DURATION_TICKS = 20 * 90;
    public static final int FALLOUT_REFRESH_TICKS = 40;
    public static final float FALLOUT_FOG_END = 80.0F;

    // ---- walking path (goji_path.js): he flattens everything in front of him ----
    public static final boolean PATH_ENABLED = true;
    public static final int PATH_RADIUS = 13;
    public static final int PATH_HEIGHT = 34;
    public static final double PATH_MIN_SPEED = 0.03D;
    public static final int PATH_CLIMB_STEP = 2;

    // ---- shore event: stay near the ocean as a survival player and he rises out of it ----
    public static final boolean SHORE_ENABLED = true;
    public static final int SHORE_RANGE = 24;                       // deep water this close counts as "near the shore"
    public static final int SHORE_STAY_TICKS = 20 * 45;             // time you have to stay there
    public static final int SHORE_WARNING_TICKS = 20 * 8;           // smoke rises from the water before he appears
    public static final int SHORE_COOLDOWN_TICKS = 20 * 60 * 5;
    public static final boolean RANDOM_OCEAN_ENABLED = false;       // the original rolled 50% every minute anywhere

    // ---- ocean event lifecycle (minus_zero_attack.js) ----
    public static final int OCEAN_MIN_DIST = 40;
    public static final int OCEAN_MAX_DIST = 64;
    public static final int OCEAN_TRIES = 30;
    public static final int OCEAN_DEPTH = 8;
    public static final int CHASE_RANGE = 70;
    public static final int ESCAPE_RANGE = 60;
    public static final int OMEN_AREA = 200;
    public static final int OCEAN_IDLE_LIMIT = 20 * 60 * 6;
    public static final int OCEAN_BREAK_RADIUS = 30;
    public static final int OCEAN_BREAK_HEIGHT = 30;
    public static final int DESPAWN_GRACE = 100;

    // ---- omen / village event ----
    public static final int VILLAGE_SCAN_EVERY = 40;
    public static final int VILLAGE_SCAN_RANGE = 64;
    public static final int BELL_RANGE = 48;
    public static final int MIN_VILLAGERS = 2;
    public static final int SAME_VILLAGE = 64;
    public static final int VILLAGE_SPAWN_DISTANCE = 56;
    public static final int VILLAGE_STAY_TICKS = 20 * 60;
    public static final int VILLAGE_DESPAWN_DISTANCE = 150;
    public static final int VILLAGE_DESPAWN_TIMEOUT = 20 * 60 * 5;
    public static final boolean CONSUME_OMEN = false;

    // ---- items ----
    public static final float SPECIMEN_DEATH_CHANCE = 0.5F;
    public static final int SPECIMEN_REGEN_AMPLIFIER = 2;
    public static final int SPECIMEN_POISON_TICKS = 200;

    // ---- random distant roar (random_ghidorah.js), heard by everyone ----
    public static final int GHIDORAH_MIN_SECONDS = 150;
    public static final int GHIDORAH_MAX_SECONDS = 210;

    // ---- rendering ----
    public static final float MODEL_SCALE = 1.5F;                  // the Bedrock client entity scales the model by 1.5
    public static final boolean VILLAGE_EVENT_ENABLED = false;     // the water is the only natural way he appears
    public static final double PARTICLE_RANGE = 300.0D;
}

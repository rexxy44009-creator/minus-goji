# Godzilla -0.0 - Forge 1.20.1 port

Port of `Gojidraw_Godzillaminuszero010.mcaddon` (Bedrock) to Forge 1.20.1 using GeckoLib 4.4.9.

## Stage 1 (done): model, animations, sounds, spawn egg
## Stage 2 (this build): combat and health
- Full state machine from the Bedrock mark_variant groups: spawning, idle, claw x2, bite, stomp x2, tail swing,
  3 roars, breathing, corpse phases. Timers and attack weights are copied from the behaviour JSON.
- Attacks use the exact timings, offsets, radii, damage and knockback from the animation timeline / mcfunctions.
- Stomp, claw and bite make a crater; the tail swing sweeps the terrain (respects the mobGriefing gamerule).
- Health pool of 521,788 (vanilla caps at 1,024), hit cap 30,500, regeneration on big hits and when low,
  boss bar (range 64), 5-damage footsteps every 2.5 s of walking.
- "Death": he drops, heals for 50 s and wakes up again. Flint and steel on the body burns it for good;
  any other right-click wakes him early. /kill removes him for real.
- Targets everything except passive animals, fish, bats, allays, armor stands and tagged entities.
- Hitbox is 12 wide instead of Bedrock's 5 so he can actually be hit (GojiStats.LAND_WIDTH).

All numbers live in `GojiStats.java`.

## Stage 3a (this build): heat ray
- Heat ray (15% chance every 2 s when the target is farther than 20 blocks, then a 100 s cooldown):
  20 dorsal plates light up in sequence (second render pass with the glow texture), breath split at 22.25 s,
  nuke at 26 s, then he breathes and roars. Brun texture while he cools down.
- Breath split: a corridor 85 blocks long (8 to 24 wide, 60 tall) is cleared and everything in it takes 5,500,000.
- Nuke: 5,500,000 damage within 180 blocks, crater 85 blocks ahead (water removed, blackstone / basalt / tuff lining,
  fires and magma), leaves wiped within 100 blocks, poison for everything within 500, he loses 151,788 health,
  Ender Dragons within 300 die (`GojiStats.KILLS_ENDER_DRAGONS`).
- Fallout: 90 s of poison / nausea / weakness / slowness plus brown fog within 500 blocks (survival players).
- Camera shake and white flash (network packet), shakes for stomps, claws, bite, tail, steps, roars and spawning.
- Test commands (operators): `/gojimz heatray` starts the heat ray now, `/gojimz corpse` makes him collapse.
- Nuke and breath visuals use vanilla particles for now; the real Bedrock particles come in stage 3b.

## Stage 4 (this build): world events, items, loot
- **Shore event (survival only):** stay near deep ocean water for about 45 seconds and smoke, bubbles and
  rising steam appear on the sea 40 to 64 blocks away. After 8 seconds he rises out of the water, roars, and hunts.
  Five-minute cooldown, only one Godzilla at a time. Tune it in `GojiStats` (`SHORE_*`).
- **Escape and omen:** walk 60 blocks away from him and he leaves; you get "Godzilla's Omen". With the omen, a village
  with 2+ villagers near you draws him in (he arrives roaring from 56 blocks away, stays 1 minute, then loses interest).
- **One Godzilla per world**, remembered in the world save. `/gojimz slot_clear` resets it.
- **Walking path:** he flattens everything in a 13-block wide, 34-tall pentagon in front of him and cuts ramps into hills.
- **Items:** Godzilla Dorsal Plate and Clumps of Meat (eating one: 50% death, otherwise you are immune to his hostility
  and regenerate), Akiko Drawing (use = themes on/off, sneak + use = nuclear fog on/off), Dr. Noda's Glasses
  (wear them, sneak to read his notes).
- **Loot:** burning the body with flint and steel and the nuke itself drop plates and meat.
- **Random distant roar** for every player every 2.5 to 3.5 minutes.
- Test commands: `/gojimz ocean` (start the shore event right now), `/gojimz omen`, `/gojimz omen_clear`, `/gojimz slot_clear`.

## Stage 3b (this build): particles and effects
- A Bedrock particle engine reads the original particle JSON directly (57 effects + 2 new ones): Molang expressions,
  emitter shapes (point, sphere, disc, box), dynamic and parametric motion, collisions, kill planes, colour gradients,
  curves, flipbooks and the additive / blended / alpha materials. Definitions live in `assets/gojidraw_mz/bedrock_particles/`.
- Animation particle cues (stomps, claws, bite, roar smoke, heat ray, regeneration, swimming spray ...) play at the model's
  locator points. Dorsal glow sparks and the "brun" smoke play while those states are active.
- Server effects: the full nuke (13 effects), breath split debris and dust along the corridor, death smoke when the body burns.
- Giant smoke when he appears (water, normal spawn): two new effects, `spawn_smoke` and `spawn_column`.
- Tail swipe: the original plays a second animation (`tail_swing_g`) that carries the 360 degree spin. It is now played.
- The model is rendered at 1.5x like the Bedrock client entity does (`GojiStats.MODEL_SCALE`, set 1.0 for the old size).
- Natural spawning: the only natural way he appears is out of the water (shore event). The village event is switched off
  (`GojiStats.VILLAGE_EVENT_ENABLED`), the random ocean roll stays off.

## Not done yet
- Larp mode (riding him) with its move items, and the Smol Gojidraw plushie block.
- Effects follow the model's rest pose, not the animated bones (the mouth smoke stays where the mouth is at rest).
- The air-raid siren when he enters a village is off (the original script pointed at a sound that does not exist).

## Build
1. JDK 17. Copy `gradlew`, `gradlew.bat` and `gradle/` from the Forge 1.20.1 MDK into this folder.
2. `./gradlew build` -> jar in `build/libs/` (the one without `-sources`).
3. Put it and GeckoLib 4.4.9 (Forge 1.20.1) in your `mods` folder.
4. `/summon gojidraw_mz:g_minus_zero` or use the spawn egg.

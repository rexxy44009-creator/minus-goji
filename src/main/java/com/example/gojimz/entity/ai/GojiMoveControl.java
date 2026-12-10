package com.example.gojimz.entity.ai;

import com.example.gojimz.GojiStats;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;

/** Vanilla move control, but it can only turn a few degrees per tick (Bedrock: max_turn 3). */
public class GojiMoveControl extends MoveControl {
    public GojiMoveControl(Mob mob) {
        super(mob);
    }

    @Override
    protected float rotlerp(float current, float target, float maxDelta) {
        return super.rotlerp(current, target, Math.min(maxDelta, GojiStats.MAX_TURN_DEGREES));
    }
}

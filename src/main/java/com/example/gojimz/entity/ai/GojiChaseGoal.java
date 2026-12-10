package com.example.gojimz.entity.ai;

import com.example.gojimz.GojiStats;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Walks straight at the target. Pathfinding for a 36-block-tall mob is far too heavy, so it steers directly. */
public class GojiChaseGoal extends Goal {
    private final GojiEntity goji;

    public GojiChaseGoal(GojiEntity goji) {
        this.goji = goji;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = goji.getTarget();
        return target != null && target.isAlive() && goji.getState().canMove;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        LivingEntity target = goji.getTarget();
        if (target == null) {
            return;
        }
        double dx = target.getX() - goji.getX();
        double dz = target.getZ() - goji.getZ();
        if (Math.sqrt(dx * dx + dz * dz) > GojiStats.CHASE_STOP_DISTANCE) {
            goji.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.1D);
        }
    }
}

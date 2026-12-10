package com.example.gojimz.entity.ai;

import com.example.gojimz.GojiStats;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;

/** Random stroll (Bedrock: random_stroll, xz_dist 35). */
public class GojiWanderGoal extends Goal {
    private final GojiEntity goji;
    private double tx;
    private double ty;
    private double tz;
    private int timeout;

    public GojiWanderGoal(GojiEntity goji) {
        this.goji = goji;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (goji.getTarget() != null || !goji.getState().canMove || goji.getRandom().nextInt(40) != 0) {
            return false;
        }
        int r = goji.isLeaving() ? 300 : GojiStats.WANDER_RADIUS;
        tx = goji.getX() + (goji.getRandom().nextDouble() * 2.0D - 1.0D) * r;
        tz = goji.getZ() + (goji.getRandom().nextDouble() * 2.0D - 1.0D) * r;
        ty = goji.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(tx), (int) Math.floor(tz));
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return timeout > 0 && goji.getTarget() == null && goji.getState().canMove
                && goji.distanceToSqr(tx, ty, tz) > 25.0D;
    }

    @Override
    public void start() {
        timeout = 400;
    }

    @Override
    public void tick() {
        timeout--;
        goji.getMoveControl().setWantedPosition(tx, ty, tz, 1.0D);
    }
}

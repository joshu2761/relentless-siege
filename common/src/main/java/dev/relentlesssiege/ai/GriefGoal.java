package dev.relentlesssiege.ai;

import dev.relentlesssiege.SiegeTags;
import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** An idle mob wanders to a nearby light, window or door and breaks it. */
public class GriefGoal extends Goal {
    private static final double REACH = 2.0;

    private final Mob mob;
    private final BlockBreaking breaking;
    private BlockPos goal;
    private int timeout;

    public GriefGoal(Mob mob) {
        this.mob = mob;
        this.breaking = new BlockBreaking(mob);
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        SiegeConfig config = SiegeConfig.get();
        if (!config.griefingEnabled || this.mob.getTarget() != null
            || this.mob.getRandom().nextDouble() >= config.griefChancePerTick) {
            return false;
        }
        ServerLevel level = getServerLevel(this.mob);
        if (!BlockBreaking.griefingAllowed(level)) {
            return false;
        }
        this.goal = findGriefable(level, config.griefSearchRadius);
        return this.goal != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.goal != null && this.timeout > 0 && this.mob.getTarget() == null
            && getServerLevel(this.mob).getBlockState(this.goal).is(SiegeTags.GRIEFABLE);
    }

    @Override
    public void start() {
        this.timeout = 400;
        this.mob.getNavigation().moveTo(this.goal.getX() + 0.5, this.goal.getY(), this.goal.getZ() + 0.5, 1.0);
    }

    @Override
    public void stop() {
        this.breaking.reset();
        this.goal = null;
        this.mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.timeout--;
        ServerLevel level = getServerLevel(this.mob);
        if (this.mob.distanceToSqr(Vec3.atCenterOf(this.goal)) > REACH * REACH) {
            if (this.mob.getNavigation().isDone()) {
                this.mob.getNavigation().moveTo(this.goal.getX() + 0.5, this.goal.getY(), this.goal.getZ() + 0.5, 1.0);
            }
            return;
        }
        this.mob.getNavigation().stop();
        if (this.breaking.pos() == null) {
            this.breaking.start(this.goal);
        }
        if (this.breaking.tick(level)) {
            this.goal = null;
        }
    }

    private BlockPos findGriefable(ServerLevel level, int radius) {
        BlockPos origin = this.mob.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        // Sample rather than scan the whole cube to keep the cost per mob small.
        for (int i = 0; i < 64; i++) {
            BlockPos pos = origin.offset(
                this.mob.getRandom().nextInt(radius * 2 + 1) - radius,
                this.mob.getRandom().nextInt(7) - 3,
                this.mob.getRandom().nextInt(radius * 2 + 1) - radius);
            BlockState state = level.getBlockState(pos);
            if (state.is(SiegeTags.GRIEFABLE) && BlockBreaking.canBreak(this.mob, level, pos, state)) {
                double dist = pos.distSqr(origin);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }
}

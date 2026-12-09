package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** When a mob cannot path to its target, it breaks the blocks in the way. */
public class DigGoal extends Goal {
    private static final double REACH = 2.5;

    private final Mob mob;
    private final BlockBreaking breaking;
    private final boolean canPillar;
    private int checkCooldown;
    private int giveUpTicks;

    public DigGoal(Mob mob, boolean canPillar) {
        this.mob = mob;
        this.canPillar = canPillar;
        this.breaking = new BlockBreaking(mob);
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!SiegeConfig.get().diggingEnabled || --this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = reducedTickDelay(20);
        ServerLevel level = getServerLevel(this.mob);
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive() || !BlockBreaking.griefingAllowed(level)) {
            return false;
        }
        double range = SiegeConfig.get().diggingTargetRange;
        if (this.mob.distanceToSqr(target) > range * range || canReach(target)) {
            return false;
        }
        BlockPos block = findObstruction(level, target);
        if (block == null) {
            return false;
        }
        this.breaking.start(block);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        BlockPos pos = this.breaking.pos();
        return pos != null && target != null && target.isAlive() && this.giveUpTicks > 0
            && this.mob.distanceToSqr(Vec3.atCenterOf(pos)) <= (REACH + 1.0) * (REACH + 1.0);
    }

    @Override
    public void start() {
        this.giveUpTicks = 600;
        this.mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        this.breaking.reset();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.giveUpTicks--;
        ServerLevel level = getServerLevel(this.mob);
        if (this.breaking.tick(level)) {
            // Keep going straight to the next block in the way without waiting for the cooldown.
            LivingEntity target = this.mob.getTarget();
            BlockPos next = target == null ? null : findObstruction(level, target);
            if (next != null) {
                this.breaking.start(next);
            }
        }
    }

    private boolean canReach(LivingEntity target) {
        Path path = this.mob.getNavigation().createPath(target, 0);
        return path != null && path.canReach();
    }

    /** Finds the first breakable block between the mob and its target, within reach. */
    private BlockPos findObstruction(ServerLevel level, LivingEntity target) {
        Vec3 eyes = this.mob.getEyePosition();
        Vec3 toTarget = target.getEyePosition().subtract(eyes);
        if (toTarget.lengthSqr() < 1.0E-4) {
            return null;
        }
        Vec3 dir = toTarget.normalize();

        // Target close by but high up: climbing (PillarGoal) beats tunnelling into whatever it stands on.
        double horizontalSqr = toTarget.x * toTarget.x + toTarget.z * toTarget.z;
        if (this.canPillar && target.getY() - this.mob.getY() > 1.5 && horizontalSqr < 16.0) {
            return null;
        }

        // 1. Straight line of sight from the eyes.
        BlockHitResult hit = level.clip(new ClipContext(eyes, eyes.add(dir.scale(REACH)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.mob));
        if (hit.getType() == HitResult.Type.BLOCK && breakable(level, hit.getBlockPos())) {
            return hit.getBlockPos();
        }

        BlockPos feet = this.mob.blockPosition();
        int headOffset = Math.max(1, Mth.ceil(this.mob.getBbHeight()) - 1);

        // 2. Target well above: dig upward. Target well below: dig downward.
        double dy = target.getY() - this.mob.getY();
        if (dy > 1.5) {
            BlockPos above = feet.above(headOffset + 1);
            if (breakable(level, above)) {
                return above;
            }
        } else if (dy < -1.5) {
            BlockPos below = feet.below();
            if (breakable(level, below)) {
                return below;
            }
        }

        // 3. Wall straight ahead, at head height first so the mob is not left walking into a half-dug wall.
        int stepX = Math.abs(dir.x) >= Math.abs(dir.z) ? (int) Math.signum(dir.x) : 0;
        int stepZ = stepX == 0 ? (int) Math.signum(dir.z) : 0;
        BlockPos ahead = feet.offset(stepX, 0, stepZ);
        for (int y = headOffset; y >= 0; y--) {
            BlockPos candidate = ahead.above(y);
            if (breakable(level, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean breakable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.getCollisionShape(level, pos).isEmpty() && BlockBreaking.canBreak(this.mob, level, pos, state);
    }
}

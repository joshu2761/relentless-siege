package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** A creeper that is walled off from a nearby target walks up to the wall and blows it open. */
public class CreeperBreachGoal extends Goal {
    private final Creeper creeper;
    private int checkCooldown;

    public CreeperBreachGoal(Creeper creeper) {
        this.creeper = creeper;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        SiegeConfig config = SiegeConfig.get();
        if (!config.creeperBreachingEnabled || this.creeper.isIgnited() || --this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = reducedTickDelay(20);
        LivingEntity target = this.creeper.getTarget();
        ServerLevel level = getServerLevel(this.creeper);
        if (target == null || !target.isAlive() || !BlockBreaking.griefingAllowed(level)) {
            return false;
        }
        double range = config.creeperBreachRange;
        if (this.creeper.distanceToSqr(target) > range * range || this.creeper.getSensing().hasLineOfSight(target)) {
            return false;
        }
        Path path = this.creeper.getNavigation().createPath(target, 0);
        if (path != null && path.canReach()) {
            return false;
        }
        return wallInFront(level, target);
    }

    @Override
    public void start() {
        this.creeper.getNavigation().stop();
        this.creeper.ignite();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    private boolean wallInFront(ServerLevel level, LivingEntity target) {
        Vec3 eyes = this.creeper.getEyePosition();
        Vec3 dir = target.getEyePosition().subtract(eyes).normalize();
        Vec3 feet = this.creeper.position().add(0.0, 0.5, 0.0);
        for (Vec3 from : new Vec3[]{eyes, feet}) {
            BlockHitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(2.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.creeper));
            if (hit.getType() == HitResult.Type.BLOCK) {
                return true;
            }
        }
        return false;
    }
}

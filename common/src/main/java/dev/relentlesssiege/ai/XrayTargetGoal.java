package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Lets a mob notice a nearby player through walls, then keep chasing without needing sight. */
public class XrayTargetGoal extends TargetGoal {
    private Player candidate;

    public XrayTargetGoal(Mob mob) {
        super(mob, false);
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        double range = SiegeConfig.get().xrayRange;
        if (range <= 0.0 || this.mob.getTarget() != null || this.mob.getRandom().nextInt(10) != 0) {
            return false;
        }
        ServerLevel level = getServerLevel(this.mob);
        TargetingConditions conditions = TargetingConditions.forCombat().range(range).ignoreLineOfSight();
        this.candidate = level.getNearestPlayer(conditions, this.mob, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ());
        return this.candidate != null;
    }

    @Override
    public void start() {
        this.mob.setTarget(this.candidate);
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        this.candidate = null;
    }
}

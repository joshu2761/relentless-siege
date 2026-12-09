package dev.relentlesssiege.ai;

import dev.relentlesssiege.SiegeCore;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;

import java.util.EnumSet;

/**
 * Takes no control of the creeper. It watches the fuse and, for napalm creepers,
 * queues fire to spread just after the explosion.
 */
public class CreeperWatchGoal extends Goal {
    private final Creeper creeper;
    private boolean queued;

    public CreeperWatchGoal(Creeper creeper) {
        this.creeper = creeper;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // The creeper explodes in the tick after its swell reaches maxSwell - 1.
        if (!this.queued && this.creeper.swell >= this.creeper.maxSwell - 1) {
            this.queued = true;
            float radius = this.creeper.explosionRadius * (this.creeper.isPowered() ? 2.0F : 1.0F);
            SiegeCore.queueNapalm(getServerLevel(this.creeper), this.creeper, radius);
        } else if (this.creeper.swell < this.creeper.maxSwell - 1) {
            this.queued = false;
        }
    }
}

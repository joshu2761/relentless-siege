package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Each time an enderman lands a hit on a player, it may throw the player to a random spot nearby. */
public class EndermanTeleportGoal extends Goal {
    private final Mob enderman;
    private int lastSeenHit;

    public EndermanTeleportGoal(Mob enderman) {
        this.enderman = enderman;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean canUse() {
        int hitTime = this.enderman.getLastHurtMobTimestamp();
        if (hitTime == this.lastSeenHit) {
            return false;
        }
        this.lastSeenHit = hitTime;
        LivingEntity victim = this.enderman.getLastHurtMob();
        return victim instanceof Player && victim.isAlive()
            && this.enderman.tickCount - hitTime < 5
            && this.enderman.getRandom().nextDouble() < SiegeConfig.get().endermanTeleportChance;
    }

    @Override
    public void start() {
        LivingEntity victim = this.enderman.getLastHurtMob();
        if (victim == null) {
            return;
        }
        double oldX = victim.getX();
        double oldY = victim.getY();
        double oldZ = victim.getZ();
        for (int i = 0; i < 16; i++) {
            double x = oldX + (this.enderman.getRandom().nextDouble() - 0.5) * 16.0;
            double y = oldY + (this.enderman.getRandom().nextInt(16) - 8);
            double z = oldZ + (this.enderman.getRandom().nextDouble() - 0.5) * 16.0;
            if (victim.randomTeleport(x, y, z, true, BlockTags.ENDERMAN_DOES_NOT_TELEPORT_TO)) {
                victim.level().playSound(null, oldX, oldY, oldZ, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
                break;
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}

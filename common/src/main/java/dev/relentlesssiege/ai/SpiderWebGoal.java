package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.EnumSet;

/** A spider with a visible target a few blocks away now and then traps it in a cobweb. */
public class SpiderWebGoal extends Goal {
    private final Mob spider;
    private int cooldown;

    public SpiderWebGoal(Mob spider) {
        this.spider = spider;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean canUse() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        LivingEntity target = this.spider.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        double distSqr = this.spider.distanceToSqr(target);
        return distSqr > 4.0 && distSqr < 144.0 && this.spider.getSensing().hasLineOfSight(target);
    }

    @Override
    public void start() {
        SiegeConfig config = SiegeConfig.get();
        this.cooldown = config.spiderWebCooldownTicks;
        if (this.spider.getRandom().nextDouble() >= config.spiderWebChance) {
            return;
        }
        ServerLevel level = getServerLevel(this.spider);
        LivingEntity target = this.spider.getTarget();
        if (target == null || !BlockBreaking.griefingAllowed(level)) {
            return;
        }
        BlockPos pos = target.blockPosition();
        if (level.getBlockState(pos).canBeReplaced() && level.getBlockState(pos).getFluidState().isEmpty()) {
            level.setBlock(pos, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1.0F, 1.5F);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}

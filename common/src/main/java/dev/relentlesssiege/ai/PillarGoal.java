package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

import java.util.EnumSet;

/** A mob whose target is out of reach above it jumps and places blocks under itself. */
public class PillarGoal extends Goal {
    private final Mob mob;
    private int checkCooldown;
    private int placed;
    private int jumpTicks;
    private BlockPos placeAt;

    public PillarGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!SiegeConfig.get().pillaringEnabled || --this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = reducedTickDelay(20);
        ServerLevel level = getServerLevel(this.mob);
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive() || !this.mob.onGround() || !BlockBreaking.griefingAllowed(level)) {
            return false;
        }
        if (!wantsToClimb(target) || !hasHeadroom(level)) {
            return false;
        }
        Path path = this.mob.getNavigation().createPath(target, 0);
        if (path != null && path.canReach()) {
            return false;
        }
        this.placed = 0;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        return target != null && target.isAlive() && this.placed < SiegeConfig.get().pillarMaxHeight
            && wantsToClimb(target) && hasHeadroom(getServerLevel(this.mob));
    }

    @Override
    public void start() {
        this.mob.getNavigation().stop();
        this.placeAt = null;
        this.jumpTicks = 0;
    }

    @Override
    public void stop() {
        this.placeAt = null;
        this.checkCooldown = reducedTickDelay(40);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ServerLevel level = getServerLevel(this.mob);
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        // Stay centred on the block so the pillar goes straight up.
        this.mob.getNavigation().stop();

        if (this.placeAt == null) {
            if (this.mob.onGround()) {
                this.placeAt = this.mob.blockPosition();
                this.mob.getJumpControl().jump();
                this.jumpTicks = 0;
            }
            return;
        }

        this.jumpTicks++;
        if (this.mob.getY() >= this.placeAt.getY() + 1.0 || this.jumpTicks > 10) {
            BlockState current = level.getBlockState(this.placeAt);
            if (current.canBeReplaced() && current.getFluidState().isEmpty()) {
                if (this.mob.getY() < this.placeAt.getY() + 1.0) {
                    // The jump fell short (slow mob, low ceiling): lift it onto the new block.
                    this.mob.setPos(this.mob.getX(), this.placeAt.getY() + 1.0, this.mob.getZ());
                }
                BlockState block = pillarBlock();
                level.setBlock(this.placeAt, block, Block.UPDATE_ALL);
                level.playSound(null, this.placeAt, block.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
                this.mob.swingForAttack(InteractionHand.MAIN_HAND);
                this.placed++;
            }
            this.placeAt = null;
        }
    }

    private boolean wantsToClimb(LivingEntity target) {
        // Measure from the block the mob stands on, not its current height, so a jump does not cancel the goal.
        int base = this.placeAt != null ? this.placeAt.getY() : this.mob.blockPosition().getY();
        double dy = target.getY() - base;
        double dx = target.getX() - this.mob.getX();
        double dz = target.getZ() - this.mob.getZ();
        return dy > 1.5 && dx * dx + dz * dz < 16.0;
    }

    private boolean hasHeadroom(ServerLevel level) {
        int height = Mth.ceil(this.mob.getBbHeight());
        BlockPos feet = this.mob.blockPosition();
        for (int y = 1; y <= height + 1; y++) {
            BlockPos pos = feet.above(y);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static BlockState pillarBlock() {
        Identifier id = Identifier.tryParse(SiegeConfig.get().pillarBlock);
        Block block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block == null || block == Blocks.AIR) {
            block = Blocks.COBBLESTONE;
        }
        return block.defaultBlockState();
    }
}

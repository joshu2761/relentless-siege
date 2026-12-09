package dev.relentlesssiege.ai;

import dev.relentlesssiege.SiegeTags;
import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/** Shared rules for mobs breaking blocks over time, with crack animation. */
public final class BlockBreaking {
    private final Mob mob;
    private BlockPos pos;
    private float progress;
    private int lastStage = -1;

    public BlockBreaking(Mob mob) {
        this.mob = mob;
    }

    public static boolean griefingAllowed(ServerLevel level) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    /** Whether this mob may break the block at all, ignoring distance. */
    public static boolean canBreak(Mob mob, ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.is(SiegeTags.DIG_BLACKLIST)) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F || hardness > SiegeConfig.get().diggingMaxHardness) {
            return false;
        }
        if (SiegeConfig.get().diggingRequiresTool && state.requiresCorrectToolForDrops()) {
            return mob.getMainHandItem().isCorrectToolForDrops(state);
        }
        return true;
    }

    public BlockPos pos() {
        return pos;
    }

    public void start(BlockPos newPos) {
        reset();
        this.pos = newPos.immutable();
    }

    /**
     * Advances breaking by one tick.
     * @return true once the block is gone (broken by this mob or by something else)
     */
    public boolean tick(ServerLevel level) {
        if (pos == null) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            reset();
            return true;
        }
        mob.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (mob.tickCount % 6 == 0) {
            mob.swingForAttack(InteractionHand.MAIN_HAND);
        }

        progress += progressPerTick(level, state);
        int stage = (int) (progress * 10.0F);
        if (stage != lastStage) {
            level.destroyBlockProgress(mob.getId(), pos, Math.min(stage, 9));
            lastStage = stage;
        }
        if (progress >= 1.0F) {
            level.destroyBlock(pos, SiegeConfig.get().diggingDropsItems, mob);
            reset();
            return true;
        }
        return false;
    }

    /** Same shape as the player's formula: tool speed over hardness, slower without the right tool. */
    private float progressPerTick(ServerLevel level, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness <= 0.0F) {
            return 1.0F;
        }
        ItemStack held = mob.getMainHandItem();
        float speed = Math.max(1.0F, held.getDestroySpeed(state));
        boolean correctTool = !state.requiresCorrectToolForDrops() || held.isCorrectToolForDrops(state);
        float perTick = speed / hardness / (correctTool ? 30.0F : 100.0F);
        return perTick * (float) SiegeConfig.get().diggingSpeedMultiplier;
    }

    /** Clears the crack overlay and forgets the current block. */
    public void reset() {
        if (pos != null && lastStage >= 0 && mob.level() instanceof ServerLevel level) {
            level.destroyBlockProgress(mob.getId(), pos, -1);
        }
        pos = null;
        progress = 0.0F;
        lastStage = -1;
    }
}

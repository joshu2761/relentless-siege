package dev.relentlesssiege.ai;

import dev.relentlesssiege.config.SiegeConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumSet;

/** A mob carrying TNT lights it and drops it at its feet when it gets close to its target. */
public class DemolitionGoal extends Goal {
    private final Mob mob;

    public DemolitionGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        return target != null && target.isAlive()
            && this.mob.getMainHandItem().is(Items.TNT)
            && this.mob.distanceToSqr(target) < 9.0;
    }

    @Override
    public void start() {
        ServerLevel level = getServerLevel(this.mob);
        PrimedTnt tnt = new PrimedTnt(level, this.mob.getX(), this.mob.getY(), this.mob.getZ(), this.mob);
        tnt.setFuse(SiegeConfig.get().demolitionFuseTicks);
        level.addFreshEntity(tnt);
        level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.0F, 1.0F);
        ItemStack held = this.mob.getMainHandItem();
        held.shrink(1);
        if (held.isEmpty()) {
            this.mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}

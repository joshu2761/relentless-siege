package dev.relentlesssiege;

import dev.relentlesssiege.ai.CreeperBreachGoal;
import dev.relentlesssiege.ai.CreeperWatchGoal;
import dev.relentlesssiege.ai.DemolitionGoal;
import dev.relentlesssiege.ai.DigGoal;
import dev.relentlesssiege.ai.EndermanTeleportGoal;
import dev.relentlesssiege.ai.GriefGoal;
import dev.relentlesssiege.ai.PillarGoal;
import dev.relentlesssiege.ai.SpiderWebGoal;
import dev.relentlesssiege.ai.XrayTargetGoal;
import dev.relentlesssiege.config.SiegeConfig;
import dev.relentlesssiege.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/** Loader-independent entry points. Each loader calls these from its own events. */
public final class SiegeCore {
    /** Scoreboard tag marking mobs whose one-time spawn rolls (equipment, charged creeper) are done. */
    private static final String ROLLED_TAG = Constants.MOD_ID + ".rolled";
    /** Scoreboard tag for creepers whose explosion spreads fire. */
    private static final String NAPALM_TAG = Constants.MOD_ID + ".napalm";
    private static final int VANILLA_CREEPER_FUSE = 30;
    private static final Identifier FOLLOW_RANGE_ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "follow_range");

    /** Mobs that already have our goals, so a second join event on the same object adds nothing. */
    private static final Set<Mob> EQUIPPED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<PendingFire> PENDING_FIRES = new ArrayList<>();

    private SiegeCore() {
    }

    public static void init() {
        SiegeConfig.load(Services.PLATFORM.getConfigDir());
        Constants.LOG.info("{} loaded on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
    }

    /** Call when any entity is added to a server level, both on spawn and on chunk load. */
    public static void onEntityJoin(Entity entity, ServerLevel level) {
        if (entity instanceof AbstractArrow arrow) {
            onArrowJoin(arrow);
            return;
        }
        if (!(entity instanceof Mob mob) || !EQUIPPED.add(mob)) {
            return;
        }
        SiegeConfig config = SiegeConfig.get();
        // Spawn-time rolls happen once per mob, not on every chunk load. Only mobs that roll get the marker tag.
        boolean rolls = mob.is(SiegeTags.DIGGERS) || mob.is(SiegeTags.DEMOLITIONISTS) || mob instanceof Creeper;
        boolean firstJoin = rolls && mob.addTag(ROLLED_TAG);
        RandomSource random = mob.getRandom();

        if (mob.is(SiegeTags.AWARE) && mob instanceof Enemy && !(mob instanceof NeutralMob)) {
            AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null && config.followRange > followRange.getBaseValue()) {
                followRange.addOrUpdateTransientModifier(new AttributeModifier(FOLLOW_RANGE_ID,
                    config.followRange - followRange.getBaseValue(), AttributeModifier.Operation.ADD_VALUE));
            }
            mob.targetSelector.addGoal(1, new XrayTargetGoal(mob));
        }
        if (mob.is(SiegeTags.DIGGERS)) {
            boolean canPillar = config.pillaringEnabled && mob.is(SiegeTags.PILLARERS);
            mob.goalSelector.addGoal(1, new DigGoal(mob, canPillar));
            if (firstJoin && mob.getMainHandItem().isEmpty() && random.nextDouble() < config.diggingPickaxeChance) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(random.nextInt(4) == 0 ? Items.IRON_PICKAXE : Items.STONE_PICKAXE));
            }
        }
        if (mob.is(SiegeTags.PILLARERS)) {
            mob.goalSelector.addGoal(1, new PillarGoal(mob));
        }
        if (mob.is(SiegeTags.GRIEFERS)) {
            mob.goalSelector.addGoal(6, new GriefGoal(mob));
        }
        if (mob.is(SiegeTags.DEMOLITIONISTS)) {
            mob.goalSelector.addGoal(1, new DemolitionGoal(mob));
            if (firstJoin && mob.getMainHandItem().isEmpty() && random.nextDouble() < config.demolitionChance) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TNT));
            }
        }

        if (mob instanceof Creeper creeper) {
            // Only replace the vanilla default, so fuses set by commands, spawners or other mods are kept.
            if (creeper.maxSwell == VANILLA_CREEPER_FUSE) {
                creeper.maxSwell = config.creeperFuseTicks;
            }
            creeper.goalSelector.addGoal(1, new CreeperBreachGoal(creeper));
            creeper.goalSelector.addGoal(0, new CreeperWatchGoal(creeper));
            if (firstJoin) {
                if (random.nextDouble() < config.creeperPoweredChance) {
                    creeper.getEntityData().set(Creeper.DATA_IS_POWERED, true);
                }
                if (random.nextDouble() < config.creeperNapalmChance) {
                    creeper.addTag(NAPALM_TAG);
                }
            }
        } else if (mob instanceof Spider spider) {
            spider.goalSelector.addGoal(2, new SpiderWebGoal(spider));
        } else if (mob instanceof Enderman enderman) {
            enderman.goalSelector.addGoal(1, new EndermanTeleportGoal(enderman));
        }
    }

    private static void onArrowJoin(AbstractArrow arrow) {
        // The marker tag makes this a once-per-arrow roll, so arrows reloaded from disk are left alone.
        if (arrow.getOwner() instanceof AbstractSkeleton skeleton && arrow.addTag(ROLLED_TAG)
            && skeleton.getRandom().nextDouble() < SiegeConfig.get().skeletonFireArrowChance) {
            arrow.igniteForSeconds(100.0F);
        }
    }

    /** Called by CreeperWatchGoal the tick before a creeper explodes. */
    public static void queueNapalm(ServerLevel level, Creeper creeper, float radius) {
        if (creeper.entityTags().contains(NAPALM_TAG)) {
            PENDING_FIRES.add(new PendingFire(level, creeper, creeper.blockPosition(), radius, 2));
        }
    }

    /** Call once at the end of every server tick. */
    public static void onServerTick(MinecraftServer server) {
        if (PENDING_FIRES.isEmpty()) {
            return;
        }
        Iterator<PendingFire> it = PENDING_FIRES.iterator();
        while (it.hasNext()) {
            PendingFire fire = it.next();
            if (--fire.delay > 0) {
                continue;
            }
            it.remove();
            // A creeper that is still alive was defused (it walked away from its target); no fire.
            if (fire.creeper.isRemoved()) {
                spreadFire(fire.level, fire.center, fire.radius);
            }
        }
    }

    private static void spreadFire(ServerLevel level, BlockPos center, float radius) {
        RandomSource random = level.getRandom();
        int r = Math.max(1, (int) Math.ceil(radius));
        for (int i = 0; i < 24 * r; i++) {
            BlockPos pos = center.offset(random.nextInt(r * 2 + 1) - r, random.nextInt(5) - 2, random.nextInt(r * 2 + 1) - r);
            if (level.getBlockState(pos).isAir() && BaseFireBlock.canBePlacedAt(level, pos, net.minecraft.core.Direction.UP)) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    private static final class PendingFire {
        final ServerLevel level;
        final Creeper creeper;
        final BlockPos center;
        final float radius;
        int delay;

        PendingFire(ServerLevel level, Creeper creeper, BlockPos center, float radius, int delay) {
            this.level = level;
            this.creeper = creeper;
            this.center = center;
            this.radius = radius;
            this.delay = delay;
        }
    }
}

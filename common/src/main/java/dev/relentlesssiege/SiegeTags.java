package dev.relentlesssiege;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

/** Data-pack tags that decide which mobs get which behaviour and which blocks they may touch. */
public final class SiegeTags {
    /** Mobs with long follow range that sense players through walls. */
    public static final TagKey<EntityType<?>> AWARE = entity("aware");
    /** Mobs that dig through blocks to reach their target. */
    public static final TagKey<EntityType<?>> DIGGERS = entity("diggers");
    /** Mobs that stack blocks under themselves to reach a target above them. */
    public static final TagKey<EntityType<?>> PILLARERS = entity("pillarers");
    /** Mobs that break blocks in the griefable tag while idle. */
    public static final TagKey<EntityType<?>> GRIEFERS = entity("griefers");
    /** Mobs that may spawn carrying lit TNT. */
    public static final TagKey<EntityType<?>> DEMOLITIONISTS = entity("demolitionists");

    /** Blocks that mobs never dig through. */
    public static final TagKey<Block> DIG_BLACKLIST = block("dig_blacklist");
    /** Blocks that idle griefers seek out and break. */
    public static final TagKey<Block> GRIEFABLE = block("griefable");

    private SiegeTags() {
    }

    private static TagKey<EntityType<?>> entity(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
    }
}

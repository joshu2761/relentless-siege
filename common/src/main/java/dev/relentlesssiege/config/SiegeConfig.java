package dev.relentlesssiege.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.relentlesssiege.Constants;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * All tunable settings. Stored as JSON in config/relentlesssiege.json.
 * Missing keys keep their defaults, and the file is rewritten on load so new keys appear.
 * Which mobs get which behaviour is set with entity type tags (see the README).
 */
public final class SiegeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = Constants.MOD_ID + ".json";

    private static SiegeConfig instance = new SiegeConfig();

    // --- Awareness ---------------------------------------------------------------------------
    /** Follow range given to hostile mobs in the "aware" tag. Vanilla is 16 to 35. */
    public double followRange = 64.0;
    /** Mobs in the "aware" tag notice players within this many blocks even through walls. 0 turns it off. */
    public double xrayRange = 12.0;

    // --- Digging -----------------------------------------------------------------------------
    public boolean diggingEnabled = true;
    /** Mobs only dig when they have a target this close. */
    public double diggingTargetRange = 48.0;
    /** Blocks harder than this are never dug (obsidian is 50, stone 1.5, dirt 0.5). */
    public double diggingMaxHardness = 20.0;
    /** If true, mobs cannot dig blocks that need a tool unless they hold the right one. */
    public boolean diggingRequiresTool = false;
    /** Multiplies how fast mobs break blocks. 1.0 is roughly as fast as a player with the same item. */
    public double diggingSpeedMultiplier = 1.0;
    /** Whether blocks dug by mobs drop as items. */
    public boolean diggingDropsItems = true;
    /** Chance that a digging mob spawns with a pickaxe if its hand is empty. */
    public double diggingPickaxeChance = 0.15;

    // --- Pillaring ---------------------------------------------------------------------------
    public boolean pillaringEnabled = true;
    /** Block placed by pillaring mobs. */
    public String pillarBlock = "minecraft:cobblestone";
    /** Maximum number of blocks one mob will stack in a single pillar. */
    public int pillarMaxHeight = 16;

    // --- Griefing ----------------------------------------------------------------------------
    public boolean griefingEnabled = true;
    /** Radius in which idle griefers look for blocks in the "griefable" tag. */
    public int griefSearchRadius = 10;
    /** Chance per tick that an idle griefer starts looking for something to break. */
    public double griefChancePerTick = 0.01;

    // --- Creepers ----------------------------------------------------------------------------
    public boolean creeperBreachingEnabled = true;
    /** Creepers blocked by a wall breach it if their target is within this range. */
    public double creeperBreachRange = 16.0;
    /** Fuse length in ticks. Vanilla is 30. */
    public int creeperFuseTicks = 30;
    /** Chance that a creeper spawns charged. */
    public double creeperPoweredChance = 0.05;
    /** Chance that a creeper's explosion leaves fire behind. */
    public double creeperNapalmChance = 0.10;

    // --- Other mobs --------------------------------------------------------------------------
    /** Chance that an arrow shot by a skeleton is on fire. */
    public double skeletonFireArrowChance = 0.25;
    /** Chance per attack window that a spider shoots a web at its target. */
    public double spiderWebChance = 0.15;
    /** Ticks between web shots for one spider. */
    public int spiderWebCooldownTicks = 200;
    /** Chance that an enderman's hit teleports the player a short distance. */
    public double endermanTeleportChance = 0.3;
    /** Chance that a zombie spawns carrying TNT, which it lights when close to its target. */
    public double demolitionChance = 0.05;
    /** Fuse of TNT placed by demolition zombies, in ticks. */
    public int demolitionFuseTicks = 40;

    public static SiegeConfig get() {
        return instance;
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve(FILE_NAME);
        SiegeConfig loaded = new SiegeConfig();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                SiegeConfig fromFile = GSON.fromJson(reader, SiegeConfig.class);
                if (fromFile != null) {
                    loaded = fromFile;
                }
            } catch (IOException | JsonParseException e) {
                Constants.LOG.error("Could not read {}, using defaults", file, e);
            }
        }
        loaded.clamp();
        instance = loaded;
        try {
            Files.createDirectories(configDir);
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(loaded, writer);
            }
        } catch (IOException e) {
            Constants.LOG.error("Could not write {}", file, e);
        }
    }

    private void clamp() {
        followRange = Math.clamp(followRange, 0.0, 2048.0);
        xrayRange = Math.max(0.0, xrayRange);
        diggingSpeedMultiplier = Math.max(0.0, diggingSpeedMultiplier);
        pillarMaxHeight = Math.max(0, pillarMaxHeight);
        griefSearchRadius = Math.clamp(griefSearchRadius, 1, 32);
        creeperFuseTicks = Math.max(1, creeperFuseTicks);
        spiderWebCooldownTicks = Math.max(1, spiderWebCooldownTicks);
        demolitionFuseTicks = Math.max(1, demolitionFuseTicks);
        if (pillarBlock == null) {
            pillarBlock = "minecraft:cobblestone";
        }
    }
}

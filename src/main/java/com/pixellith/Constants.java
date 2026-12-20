package com.pixellith;

import java.util.List;

/**
 * Core constants, material definitions, ball definitions, global upgrades, and achievements.
 * 1:1 port of src/constants.js.
 */
public final class Constants {
    private Constants() {}

    // Core world dimensions: 3200 x 3200 = 10,240,000 individual mineable pixel blocks!
    public static final int WORLD_W = 3200;
    public static final int WORLD_H = 3200;
    public static final int TOTAL_PIXELS = WORLD_W * WORLD_H; // 10,240,000

    public static final int CHUNK_SIZE = 128;
    public static final int CHUNKS_X = WORLD_W / CHUNK_SIZE; // 25
    public static final int CHUNKS_Y = WORLD_H / CHUNK_SIZE; // 25
    public static final int TOTAL_CHUNKS = CHUNKS_X * CHUNKS_Y; // 625

    public static final int FOG_CELL = 16;
    public static final int FOG_W = WORLD_W / FOG_CELL; // 200
    public static final int FOG_H = WORLD_H / FOG_CELL; // 200

    public static final int MAX_BALLS = 5000;
    public static final int GRID_CELL = 32;
    public static final int GRID_W = WORLD_W / GRID_CELL; // 100
    public static final int GRID_H = WORLD_H / GRID_CELL; // 100

    // Colour-coded block materials — every block's colour directly communicates its hits-to-break HP!
    public static final class MAT {
        private MAT() {}
        public static final int AIR = 0;
        public static final int TIER_1 = 1;
        public static final int TIER_2 = 2;
        public static final int TIER_3 = 3;
        public static final int TIER_4 = 4;
        public static final int TIER_5 = 5;
        public static final int TIER_6 = 6;
        public static final int TIER_7 = 7;
        public static final int TIER_8 = 8;
        public static final int TIER_9 = 9;
        public static final int TIER_10 = 10;
        public static final int TIER_11 = 11;
        public static final int UPGRADE = 12;
        public static final int RELIC = 13;
        public static final int BORDER = 14;
        public static final int GOLDEN = 15;
        public static final int SILVER = 16;

        // Backwards-compatible aliases
        public static final int LOAM = TIER_1;
        public static final int SANDSTONE = TIER_2;
        public static final int MOSS = TIER_5;
        public static final int COBALT = TIER_6;
        public static final int BASALT = TIER_4;
        public static final int AMETHYST = TIER_8;
        public static final int OBSIDIAN = TIER_9;
        public static final int REINFORCED = TIER_11;
        public static final int RARE_CRYSTAL = TIER_7;
        public static final int AMBER_VEIN = TIER_10;
    }

    public static final class MaterialMeta {
        public final int hp;
        public final int value;
        public final int xp;
        public final boolean mineable;
        public final String name;

        public MaterialMeta(int hp, int value, int xp, boolean mineable, String name) {
            this.hp = hp;
            this.value = value;
            this.xp = xp;
            this.mineable = mineable;
            this.name = name;
        }
    }

    public static final MaterialMeta[] MATERIAL_META = new MaterialMeta[] {
        new MaterialMeta(0,     0,       0,     false, "Empty"),
        new MaterialMeta(1,     1,       1,     true,  "1-Hit Block"),
        new MaterialMeta(2,     2,       2,     true,  "2-Hit Block"),
        new MaterialMeta(3,     4,       3,     true,  "3-Hit Block"),
        new MaterialMeta(5,     7,       5,     true,  "5-Hit Block"),
        new MaterialMeta(8,     12,      8,     true,  "8-Hit Block"),
        new MaterialMeta(14,    20,      14,    true,  "14-Hit Block"),
        new MaterialMeta(22,    34,      22,    true,  "22-Hit Block"),
        new MaterialMeta(36,    55,      36,    true,  "36-Hit Block"),
        new MaterialMeta(55,    90,      55,    true,  "55-Hit Block"),
        new MaterialMeta(85,    145,     85,    true,  "85-Hit Block"),
        new MaterialMeta(140,   240,     140,   true,  "140-Hit Block"),
        new MaterialMeta(6,     180,     120,   true,  "Shard Block"),
        new MaterialMeta(10,    60,      40,    true,  "Relic Block"),
        new MaterialMeta(65535, 0,       0,     false, "Frame"),
        new MaterialMeta(10,    1000000, 50000, true,  "Golden Pixel"),
        new MaterialMeta(65535, 0,       0,     false, "Silver Monolith"),
    };

    public static final int[][] MAT_COLORS = new int[][] {
        {3, 10, 12},
        {30, 168, 66},
        {16, 166, 192},
        {196, 172, 24},
        {202, 100, 22},
        {194, 34, 50},
        {42, 86, 202},
        {136, 46, 202},
        {196, 36, 156},
        {200, 72, 118},
        {140, 192, 42},
        {196, 206, 216},
        {188, 56, 224},
        {206, 186, 132},
        {16, 20, 26},
        {236, 198, 38},
        {172, 180, 192},
    };

    // Flags byte layout
    public static final int FLAG_POISONED = 1 << 0;
    public static final int FLAG_DAMAGED = 1 << 1;
    public static final int FLAG_SPECIAL_COLOR = 1 << 2;
    public static final int FLAG_REVEALED_EDGE = 1 << 3;

    public static final int[][] RELIC_PALETTE = new int[][] {
        {244, 232, 193}, {201, 180, 134}, {138, 118, 82},  {245, 194, 66},
        {196, 138, 34},  {76, 218, 235},  {44, 134, 178},  {235, 94, 126},
        {124, 224, 146}, {186, 128, 245}, {248, 250, 252}, {78, 88, 108},
        {154, 166, 184}, {255, 136, 56},  {54, 60, 76},    {255, 234, 122},
    };

    public static final class BALL_TYPE {
        private BALL_TYPE() {}
        public static final int STANDARD = 0;
        public static final int DIRECTIONAL = 1;
        public static final int SMASH = 2;
        public static final int POISON = 3;
        public static final int BOMB = 4;
        public static final int LASER = 5;
        public static final int MAGNET = 6;
        public static final int GUIDING = 7;
    }

    public static final class BallUpgradeDef {
        public final String id;
        public final String name;
        public final String desc;
        public final int max;
        public final double baseCost;
        public final double scale;

        public BallUpgradeDef(String id, String name, String desc, int max, double baseCost, double scale) {
            this.id = id;
            this.name = name;
            this.desc = desc;
            this.max = max;
            this.baseCost = baseCost;
            this.scale = scale;
        }
    }

    public static final class BallDef {
        public final int id;
        public final String key;
        public final String name;
        public final String shortName;
        public final int[] color;
        public final String hex;
        public final int rgbInt;
        public final double radius;
        public final double mass;
        public final double baseSpeed;
        public final double baseDamage;
        public final double baseCost;
        public final double costScale;
        public final double unlockCost;
        public final String desc;
        public final List<BallUpgradeDef> upgrades;

        public BallDef(int id, String key, String name, String shortName, int[] color, String hex,
                       double radius, double mass, double baseSpeed, double baseDamage,
                       double baseCost, double costScale, double unlockCost, String desc,
                       List<BallUpgradeDef> upgrades) {
            this.id = id;
            this.key = key;
            this.name = name;
            this.shortName = shortName;
            this.color = color;
            this.hex = hex;
            this.rgbInt = Integer.parseInt(hex.substring(1), 16);
            this.radius = radius;
            this.mass = mass;
            this.baseSpeed = baseSpeed;
            this.baseDamage = baseDamage;
            this.baseCost = baseCost;
            this.costScale = costScale;
            this.unlockCost = unlockCost;
            this.desc = desc;
            this.upgrades = upgrades;
        }
    }

    public static final BallDef[] BALL_DEFS = new BallDef[] {
        new BallDef(
            BALL_TYPE.STANDARD, "striker", "Striker", "Striker",
            new int[] {228, 234, 242}, "#d8dee8",
            0.27, 1.0, 54, 1.5, 15, 1.18, 0,
            "Predictable bouncing miner.",
            List.of(
                new BallUpgradeDef("damage", "Impact", "+Hit power", 30, 25, 1.48),
                new BallUpgradeDef("speed", "Velocity", "+Speed", 20, 30, 1.52),
                new BallUpgradeDef("crit", "Critical", "Chance for 3x hit", 15, 60, 1.65),
                new BallUpgradeDef("value", "Yield", "+Block payout", 20, 50, 1.60)
            )
        ),
        new BallDef(
            BALL_TYPE.DIRECTIONAL, "borer", "Borer", "Borer",
            new int[] {0, 214, 255}, "#00d6ff",
            0.28, 1.4, 76, 3.2, 120, 1.23, 0,
            "Drills straight horizontal or vertical shafts.",
            List.of(
                new BallUpgradeDef("damage", "Edge", "+Line damage", 30, 120, 1.52),
                new BallUpgradeDef("speed", "Rail", "+Linear speed", 20, 150, 1.58),
                new BallUpgradeDef("pierce", "Width", "+Shaft width", 10, 260, 1.85),
                new BallUpgradeDef("value", "Yield", "+Block payout", 20, 180, 1.62)
            )
        ),
        new BallDef(
            BALL_TYPE.SMASH, "crusher", "Crusher", "Crusher",
            new int[] {255, 130, 20}, "#ff8214",
            0.31, 3.4, 50, 4.5, 74, 1.24, 0,
            "Heavy shockwave impact across nearby blocks.",
            List.of(
                new BallUpgradeDef("damage", "Seismic", "+AoE damage", 30, 110, 1.55),
                new BallUpgradeDef("radius", "Radius", "+Shockwave size", 14, 180, 1.75),
                new BallUpgradeDef("speed", "Momentum", "+Speed", 18, 140, 1.58),
                new BallUpgradeDef("value", "Yield", "+Block payout", 20, 160, 1.62)
            )
        ),
        new BallDef(
            BALL_TYPE.POISON, "blight", "Blight", "Blight",
            new int[] {32, 238, 60}, "#20ee3c",
            0.285, 1.1, 52, 2.2, 160, 1.26, 0,
            "Spreads corrosive erosion across touching blocks.",
            List.of(
                new BallUpgradeDef("damage", "Potency", "+Erosion DPS", 30, 220, 1.55),
                new BallUpgradeDef("spread", "Reach", "+Spread distance", 14, 340, 1.75),
                new BallUpgradeDef("duration", "Linger", "+Duration & cap", 16, 300, 1.68),
                new BallUpgradeDef("value", "Yield", "+Block payout", 20, 360, 1.65)
            )
        ),
        new BallDef(
            BALL_TYPE.BOMB, "nova", "Nova", "Nova",
            new int[] {240, 40, 52}, "#f02834",
            0.30, 2.3, 56, 12.0, 2700, 1.30, 5200,
            "Detonates in chain-reaction blasts after bounces.",
            List.of(
                new BallUpgradeDef("damage", "Charge", "+Blast damage", 30, 3000, 1.60),
                new BallUpgradeDef("radius", "Blast", "+Blast radius", 12, 3600, 1.82),
                new BallUpgradeDef("fuse", "Trigger", "Faster detonation", 10, 3200, 1.78),
                new BallUpgradeDef("chain", "Chain", "+Chain spark", 15, 3800, 1.72)
            )
        ),
        new BallDef(
            BALL_TYPE.LASER, "beam", "Beam", "Beam",
            new int[] {248, 232, 24}, "#f8e818",
            0.285, 0.9, 62, 8.0, 1450, 1.30, 2600,
            "Fires piercing energy rays across distant blocks.",
            List.of(
                new BallUpgradeDef("damage", "Output", "+Beam damage", 30, 1800, 1.60),
                new BallUpgradeDef("length", "Range", "+Beam length", 16, 2200, 1.72),
                new BallUpgradeDef("rate", "Cadence", "+Fire rate", 15, 2400, 1.74),
                new BallUpgradeDef("rays", "Split", "+Extra rays", 4, 9000, 3.1)
            )
        ),
        new BallDef(
            BALL_TYPE.MAGNET, "vortex", "Vortex", "Vortex",
            new int[] {224, 38, 255}, "#e026ff",
            0.29, 1.5, 60, 5.0, 390, 1.28, 900,
            "Gravitational pulse, loot multiplier & rare seeker.",
            List.of(
                new BallUpgradeDef("damage", "Flux", "+Field damage", 28, 500, 1.58),
                new BallUpgradeDef("field", "Reach", "+Field radius", 14, 650, 1.74),
                new BallUpgradeDef("mult", "Siphon", "+Loot multiplier", 20, 700, 1.68),
                new BallUpgradeDef("seek", "Attune", "+Rare seeking", 12, 850, 1.70)
            )
        ),
        new BallDef(
            BALL_TYPE.GUIDING, "seeker", "Compass", "Compass",
            new int[] {216, 236, 248}, "#d8ecf8",
            0.285, 1.0, 72, 0, 0, 1.0, 0,
            "Guides toward Golden & White pixels. Earned from purple blocks.",
            List.of()
        ),
    };

    public static final int[] DOCK_ORDER = new int[] {
        BALL_TYPE.SMASH,
        BALL_TYPE.DIRECTIONAL,
        BALL_TYPE.POISON,
        BALL_TYPE.STANDARD,
        BALL_TYPE.MAGNET,
        BALL_TYPE.LASER,
        BALL_TYPE.BOMB,
    };

    public static final List<BallUpgradeDef> GLOBAL_UPGRADES = List.of(
        new BallUpgradeDef("valueMult", "Alchemy", "+25% value for destroyed blocks", 40, 120, 1.62),
        new BallUpgradeDef("ballCap", "Capacity", "+150 max active balls", 30, 300, 1.72),
        new BallUpgradeDef("clickPower", "Pulse", "Stronger click break power", 20, 40, 1.50),
        new BallUpgradeDef("globalSpeed", "Velocity", "+10% speed for all balls", 20, 650, 1.68),
        new BallUpgradeDef("globalDamage", "Overdrive", "+20% damage for all balls", 30, 800, 1.66),
        new BallUpgradeDef("poisonCap", "Contagion", "+2500 max poisoned blocks", 12, 1200, 1.78),
        new BallUpgradeDef("sonar", "Resonance", "Subtle warm/cold signal toward the Golden Pixel", 5, 15000, 2.8)
    );

    public static final class AchievementDef {
        public final String id;
        public final String name;
        public final String desc;
        public final double target;
        public final String stat;

        public AchievementDef(String id, String name, String desc, double target, String stat) {
            this.id = id;
            this.name = name;
            this.desc = desc;
            this.target = target;
            this.stat = stat;
        }
    }

    public static final List<AchievementDef> ACHIEVEMENTS = List.of(
        new AchievementDef("first_blood", "First Chip", "Break 100 blocks.", 100, "destroyed"),
        new AchievementDef("miner_10k", "Shaft Maker", "Break 10,000 blocks.", 10000, "destroyed"),
        new AchievementDef("miner_100k", "Excavator", "Break 100,000 blocks.", 100000, "destroyed"),
        new AchievementDef("miner_1m", "Millionth Block", "Break 1,000,000 blocks.", 1000000, "destroyed"),
        new AchievementDef("swarm_50", "Momentum", "Control 50 active balls.", 50, "balls"),
        new AchievementDef("swarm_250", "Cascade", "Control 250 active balls.", 250, "balls"),
        new AchievementDef("swarm_1000", "Swarm", "Control 1,000 active balls.", 1000, "balls"),
        new AchievementDef("upgrade_1", "First Shard", "Find 1 Upgrade Block.", 1, "upgradesFound"),
        new AchievementDef("upgrade_15", "Shard Seeker", "Find 15 Upgrade Blocks.", 15, "upgradesFound"),
        new AchievementDef("relic_1", "Ancient Trace", "Uncover 1 Relic.", 1, "relicsFound"),
        new AchievementDef("relic_10", "Archivist", "Uncover 10 Relics.", 10, "relicsFound"),
        new AchievementDef("relic_all", "Complete Archive", "Uncover all 28 Relics.", 28, "relicsFound"),
        new AchievementDef("all_balls", "Full Roster", "Unlock all 7 ball types.", 7, "unlockedTypes"),
        new AchievementDef("explore_25", "Surveyor", "Explore 25% of the world.", 25, "explorePct"),
        new AchievementDef("explore_75", "Voyager", "Explore 75% of the world.", 75, "explorePct"),
        new AchievementDef("golden_pixel", "The Golden Pixel", "Discover the one hidden Golden Pixel.", 1, "goldenFound")
    );
}

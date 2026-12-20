package com.pixellith;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Grid-Aligned Cluster Skill Tree — 60 nodes, 10 hubs, 8 branches.
 * 1:1 port of src/skillTree.js.
 */
public final class SkillTree {
    private SkillTree() {}

    public static final int GRID_STEP = 62;

    public static final class BranchInfo {
        public final String id;
        public final String label;
        public final String hex;
        public final Color color;

        public BranchInfo(String id, String label, String hex) {
            this.id = id;
            this.label = label;
            this.hex = hex;
            this.color = Color.decode(hex);
        }
    }

    public static final Map<String, BranchInfo> SKILL_BRANCHES = Map.of(
        "crusher",   new BranchInfo("crusher",   "Crusher", "#ff8214"),
        "striker",   new BranchInfo("striker",   "Striker", "#c8d2de"),
        "borer",     new BranchInfo("borer",     "Borer",   "#00d6ff"),
        "blight",    new BranchInfo("blight",    "Blight",  "#20ee3c"),
        "vortex",    new BranchInfo("vortex",    "Vortex",  "#e026ff"),
        "beam",      new BranchInfo("beam",      "Beam",    "#f8e818"),
        "nova",      new BranchInfo("nova",      "Nova",    "#f02834"),
        "discovery", new BranchInfo("discovery", "Mastery", "#a855f7")
    );

    public static final class SkillHub {
        public final int x;
        public final int y;
        public final String branch;

        public SkillHub(int x, int y, String branch) {
            this.x = x;
            this.y = y;
            this.branch = branch;
        }
    }

    public static final List<SkillHub> SKILL_HUBS = List.of(
        new SkillHub(-6,  1, "blight"),
        new SkillHub(-5,  0, "borer"),
        new SkillHub( 1,  0, "borer"),
        new SkillHub(-5, -3, "crusher"),
        new SkillHub(-2, -4, "striker"),
        new SkillHub( 0, -3, "nova"),
        new SkillHub( 5, -1, "beam"),
        new SkillHub( 1,  1, "vortex"),
        new SkillHub(-2,  3, "borer"),
        new SkillHub(-5,  2, "blight")
    );

    public static final class SkillStat {
        public double globalVal;
        public double xpMult;
        public int ballCap;
        public double relicMult;
        public int sonar;
        public double crit;
        public double smashRad;
        public int dirWidth;
        public int poisonSpread;
        public double poisonDur;
        public int poisonCap;
        public double bombRad;
        public double chainBonus;
        public int fuseCut;
        public double laserRate;
        public double laserLen;
        public int laserRays;
        public int unlockBall = -1;
        public int ballDmgType = -1;
        public double ballDmgVal;
        public int ballSpdType = -1;
        public double ballSpdVal;
        public int ballValType = -1;
        public double ballValVal;

        public static SkillStat globalVal(double v) { SkillStat s = new SkillStat(); s.globalVal = v; return s; }
        public static SkillStat xpMult(double v) { SkillStat s = new SkillStat(); s.xpMult = v; return s; }
        public static SkillStat ballCap(int v) { SkillStat s = new SkillStat(); s.ballCap = v; return s; }
        public static SkillStat relicMult(double v) { SkillStat s = new SkillStat(); s.relicMult = v; return s; }
        public static SkillStat sonar(int v) { SkillStat s = new SkillStat(); s.sonar = v; return s; }
        public static SkillStat crit(double v) { SkillStat s = new SkillStat(); s.crit = v; return s; }
        public static SkillStat smashRad(double v) { SkillStat s = new SkillStat(); s.smashRad = v; return s; }
        public static SkillStat dirWidth(int v) { SkillStat s = new SkillStat(); s.dirWidth = v; return s; }
        public static SkillStat poisonSpread(int v) { SkillStat s = new SkillStat(); s.poisonSpread = v; return s; }
        public static SkillStat poisonDur(double v) { SkillStat s = new SkillStat(); s.poisonDur = v; return s; }
        public static SkillStat poisonCap(int v) { SkillStat s = new SkillStat(); s.poisonCap = v; return s; }
        public static SkillStat bombRad(double v) { SkillStat s = new SkillStat(); s.bombRad = v; return s; }
        public static SkillStat chainBonus(double v) { SkillStat s = new SkillStat(); s.chainBonus = v; return s; }
        public static SkillStat fuseCut(int v) { SkillStat s = new SkillStat(); s.fuseCut = v; return s; }
        public static SkillStat laserRate(double v) { SkillStat s = new SkillStat(); s.laserRate = v; return s; }
        public static SkillStat laserLen(double v) { SkillStat s = new SkillStat(); s.laserLen = v; return s; }
        public static SkillStat laserRays(int v) { SkillStat s = new SkillStat(); s.laserRays = v; return s; }
        public static SkillStat unlockBall(int tid) { SkillStat s = new SkillStat(); s.unlockBall = tid; return s; }
        public static SkillStat ballDmg(int tid, double v) { SkillStat s = new SkillStat(); s.ballDmgType = tid; s.ballDmgVal = v; return s; }
        public static SkillStat ballSpd(int tid, double v) { SkillStat s = new SkillStat(); s.ballSpdType = tid; s.ballSpdVal = v; return s; }
        public static SkillStat ballVal(int tid, double v) { SkillStat s = new SkillStat(); s.ballValType = tid; s.ballValVal = v; return s; }
    }

    public static final class SkillNode {
        public final String id;
        public final String name;
        public final String branch;
        public final String shape; // "square" or "circle"
        public final String icon;
        public final int gx;
        public final int gy;
        public final List<String> prereqs;
        public final int max;
        public final int cost;
        public final String desc;
        public final SkillStat stat;

        public SkillNode(String id, String name, String branch, String shape, String icon,
                         int gx, int gy, List<String> prereqs, int max, int cost,
                         String desc, SkillStat stat) {
            this.id = id;
            this.name = name;
            this.branch = branch;
            this.shape = shape;
            this.icon = icon;
            this.gx = gx;
            this.gy = gy;
            this.prereqs = prereqs;
            this.max = max;
            this.cost = cost;
            this.desc = desc;
            this.stat = stat;
        }
    }

    public static final List<SkillNode> SKILL_NODES = List.of(
        // ═══ PURPLE CLUSTER — MASTERY & DISCOVERY (Top-Left) ═══
        new SkillNode("m_value_1", "Block Yield I", "discovery", "square", "up", -3, -4, List.of("s_dmg_1"), 1, 1, "+30% currency from every block", SkillStat.globalVal(0.30)),
        new SkillNode("m_value_2", "Block Yield II", "discovery", "square", "up", -3, -5, List.of("m_value_1"), 1, 2, "+45% currency from every block", SkillStat.globalVal(0.45)),
        new SkillNode("m_xp", "Insight Flow", "discovery", "circle", "speed", -4, -5, List.of("m_value_2"), 1, 2, "+40% Level XP gained per break", SkillStat.xpMult(0.40)),
        new SkillNode("m_cap_1", "Swarm Slot", "discovery", "circle", "repeat", -2, -4, List.of("m_value_1"), 1, 2, "+200 max active balls", SkillStat.ballCap(200)),
        new SkillNode("m_relic", "Archive Sense", "discovery", "square", "plus", -3, -3, List.of("s_dmg_1"), 1, 1, "+50% Relic & Shard payouts", SkillStat.relicMult(0.50)),
        new SkillNode("m_sonar", "Resonance", "discovery", "circle", "radar", -2, -5, List.of("m_cap_1"), 1, 3, "Warm/cold Golden Pixel signal", SkillStat.sonar(1)),

        // ═══ GREY/WHITE CLUSTER — STRIKER (Center-Left) ═══
        new SkillNode("s_dmg_1", "Striker Power I", "striker", "square", "sword", -1, -3, List.of(), 1, 1, "+35% Striker damage", SkillStat.ballDmg(0, 0.35)),
        new SkillNode("s_dmg_2", "Striker Power II", "striker", "square", "sword", -1, -2, List.of("s_dmg_1"), 1, 1, "+45% Striker damage", SkillStat.ballDmg(0, 0.45)),
        new SkillNode("s_dmg_3", "Striker Edge", "striker", "square", "sword", -1, -1, List.of("s_dmg_2"), 1, 2, "+65% Striker damage", SkillStat.ballDmg(0, 0.65)),
        new SkillNode("s_spd_1", "Striker Pace", "striker", "circle", "speed", -2, -2, List.of("s_dmg_2"), 1, 1, "+18% Striker speed", SkillStat.ballSpd(0, 0.18)),
        new SkillNode("s_spd_2", "Striker Burst", "striker", "circle", "speed", -1, -4, List.of("s_dmg_1"), 1, 2, "+22% Striker speed", SkillStat.ballSpd(0, 0.22)),
        new SkillNode("s_plus", "Striker Spawn", "striker", "square", "plus", -2, -1, List.of("s_spd_1"), 1, 2, "+20% Striker value yield", SkillStat.ballVal(0, 0.20)),
        new SkillNode("s_crit", "Striker Cycle", "striker", "circle", "repeat", 0, -1, List.of("s_dmg_3"), 1, 2, "+15% global crit chance", SkillStat.crit(0.15)),

        // ═══ ORANGE CLUSTER — CRUSHER (Middle Left) ═══
        new SkillNode("c_dmg_1", "Crusher Impact I", "crusher", "square", "sword", -3, -2, List.of(), 1, 1, "+40% Crusher damage", SkillStat.ballDmg(2, 0.40)),
        new SkillNode("c_dmg_2", "Crusher Impact II", "crusher", "square", "sword", -4, -2, List.of("c_dmg_1"), 1, 1, "+50% Crusher damage", SkillStat.ballDmg(2, 0.50)),
        new SkillNode("c_dmg_3", "Crusher Core", "crusher", "circle", "sword", -4, -3, List.of("c_dmg_2"), 1, 2, "+60% Crusher damage", SkillStat.ballDmg(2, 0.60)),
        new SkillNode("c_rad_1", "Crusher Area I", "crusher", "square", "sword", -3, -1, List.of("c_dmg_1"), 1, 1, "+25% Crusher smash radius", SkillStat.smashRad(0.25)),
        new SkillNode("c_rad_2", "Crusher Area II", "crusher", "circle", "repeat", -4, -1, List.of("c_rad_1"), 1, 2, "+30% Crusher smash radius", SkillStat.smashRad(0.30)),
        new SkillNode("c_spd", "Crusher Drive", "crusher", "circle", "speed", -3, -3, List.of("c_dmg_1"), 1, 2, "+20% Crusher speed", SkillStat.ballSpd(2, 0.20)),

        // ═══ CYAN CLUSTER — BORER (Horizontal Spine Across Center!) ═══
        new SkillNode("b_dmg_1", "Borer Edge I", "borer", "circle", "sword", -4, 0, List.of(), 1, 1, "+40% Borer damage", SkillStat.ballDmg(1, 0.40)),
        new SkillNode("b_dmg_2", "Borer Edge II", "borer", "square", "sword", -3, 0, List.of("b_dmg_1"), 1, 1, "+50% Borer damage", SkillStat.ballDmg(1, 0.50)),
        new SkillNode("b_plus", "Borer Shaft", "borer", "square", "plus", -2, 0, List.of("b_dmg_2"), 1, 2, "+1 Borer shaft width", SkillStat.dirWidth(1)),
        new SkillNode("b_spd_1", "Borer Rail I", "borer", "square", "speed", -1, 0, List.of("b_plus"), 1, 1, "+16% Borer speed", SkillStat.ballSpd(1, 0.16)),
        new SkillNode("b_spd_2", "Borer Rail II", "borer", "square", "speed", 0, 0, List.of("b_spd_1"), 1, 2, "+20% Borer speed", SkillStat.ballSpd(1, 0.20)),
        new SkillNode("b_spd_3", "Borer Overclock", "borer", "circle", "speed", 1, 0, List.of("b_spd_2"), 1, 2, "+25% Borer speed", SkillStat.ballSpd(1, 0.25)),
        new SkillNode("b_val_1", "Borer Yield", "borer", "circle", "repeat", -2, 1, List.of("b_plus"), 1, 2, "+35% Borer block payout", SkillStat.ballVal(1, 0.35)),
        new SkillNode("b_cap", "Borer Reserve", "borer", "square", "count", -2, 2, List.of("b_val_1"), 1, 2, "+200 max active balls", SkillStat.ballCap(200)),
        new SkillNode("b_timer", "Borer Echo", "borer", "square", "timer", -1, 1, List.of("b_spd_1"), 1, 2, "+45% Borer damage", SkillStat.ballDmg(1, 0.45)),

        // ═══ GREEN CLUSTER — BLIGHT (Lower Left) ═══
        new SkillNode("p_root", "Blight Spore", "blight", "circle", "blast", -5, 1, List.of(), 1, 1, "+40% Blight erosion DPS", SkillStat.ballDmg(3, 0.40)),
        new SkillNode("p_tox_1", "Toxin Edge", "blight", "square", "skull", -4, 1, List.of("p_root"), 1, 1, "+50% Blight DPS", SkillStat.ballDmg(3, 0.50)),
        new SkillNode("p_tox_2", "Deep Acid", "blight", "square", "skull", -3, 1, List.of("p_tox_1"), 1, 2, "+1 spread radius", SkillStat.poisonSpread(1)),
        new SkillNode("p_dur_1", "Linger I", "blight", "circle", "skull", -4, 2, List.of("p_root"), 1, 1, "+2.5s poison duration", SkillStat.poisonDur(2.5)),
        new SkillNode("p_dur_2", "Linger II", "blight", "circle", "timer", -3, 2, List.of("p_dur_1"), 1, 2, "+6000 max poison cap", SkillStat.poisonCap(6000)),
        new SkillNode("p_spd", "Blight Flow", "blight", "circle", "speed", -3, 3, List.of("p_dur_2"), 1, 2, "+22% Blight speed", SkillStat.ballSpd(3, 0.22)),

        // ═══ MAGENTA CLUSTER — VORTEX (Lower Center) ═══
        new SkillNode("v_unlock", "Unlock Vortex", "vortex", "square", "plus", 0, 1, List.of("b_spd_2"), 1, 2, "Unlocks Vortex gravity ball +1 free", SkillStat.unlockBall(6)),
        new SkillNode("v_dmg_1", "Vortex Pulse", "vortex", "square", "sword", 1, 1, List.of("v_unlock"), 1, 2, "+50% Vortex damage", SkillStat.ballDmg(6, 0.50)),
        new SkillNode("v_dmg_2", "Vortex Core", "vortex", "circle", "sword", 2, 1, List.of("v_dmg_1"), 1, 3, "+70% Vortex damage", SkillStat.ballDmg(6, 0.70)),
        new SkillNode("v_spd", "Vortex Drift", "vortex", "circle", "speed", 0, 2, List.of("v_unlock"), 1, 2, "+24% Vortex speed", SkillStat.ballSpd(6, 0.24)),
        new SkillNode("v_rad", "Vortex Pull", "vortex", "circle", "repeat", 1, 2, List.of("v_dmg_1"), 1, 2, "+45% Vortex payout mult", SkillStat.ballVal(6, 0.45)),
        new SkillNode("v_siphon", "Vortex Halo", "vortex", "circle", "count", 2, 2, List.of("v_rad"), 1, 3, "+60% global value yield", SkillStat.globalVal(0.60)),

        // ═══ RED CLUSTER — NOVA (Upper/Middle Right) ═══
        new SkillNode("n_unlock", "Unlock Nova", "nova", "square", "plus", 1, -1, List.of("s_crit"), 1, 3, "Unlocks Nova explosive ball +1 free", SkillStat.unlockBall(4)),
        new SkillNode("n_dmg_1", "Nova Charge I", "nova", "square", "sword", 1, -2, List.of("n_unlock"), 1, 2, "+50% Nova damage", SkillStat.ballDmg(4, 0.50)),
        new SkillNode("n_dmg_2", "Nova Charge II", "nova", "square", "sword", 1, -3, List.of("n_dmg_1"), 1, 2, "+65% Nova damage", SkillStat.ballDmg(4, 0.65)),
        new SkillNode("n_dmg_3", "Nova Fury", "nova", "circle", "sword", 1, -4, List.of("n_dmg_2"), 1, 3, "+90% Nova damage", SkillStat.ballDmg(4, 0.90)),
        new SkillNode("n_rad_1", "Nova Blast I", "nova", "square", "blast", 2, -2, List.of("n_dmg_1"), 1, 2, "+25% Nova explosion radius", SkillStat.bombRad(0.25)),
        new SkillNode("n_rad_2", "Nova Blast II", "nova", "square", "blast", 2, -3, List.of("n_rad_1"), 1, 3, "+30% Nova explosion radius", SkillStat.bombRad(0.30)),
        new SkillNode("n_rad_3", "Supernova", "nova", "circle", "blast", 2, -4, List.of("n_rad_2"), 1, 4, "+40% blast radius & chain", SkillStat.bombRad(0.40)),
        new SkillNode("n_spd", "Nova Spark", "nova", "circle", "speed", 0, -3, List.of("n_dmg_2"), 1, 2, "+25% Nova speed", SkillStat.ballSpd(4, 0.25)),
        new SkillNode("n_chain", "Chain Spark", "nova", "circle", "repeat", 2, -1, List.of("n_unlock"), 1, 2, "+50% chain trigger power", SkillStat.chainBonus(0.50)),
        new SkillNode("n_fuse", "Quick Fuse", "nova", "circle", "timer", 2, 0, List.of("n_chain"), 1, 3, "-1 bounce to detonate", SkillStat.fuseCut(1)),

        // ═══ YELLOW CLUSTER — BEAM (Far Right!) ═══
        new SkillNode("l_unlock", "Unlock Beam", "beam", "square", "plus", 3, -1, List.of("n_chain"), 1, 3, "Unlocks Beam laser ball +1 free", SkillStat.unlockBall(5)),
        new SkillNode("l_rate_1", "Pulse Rate I", "beam", "square", "bolt", 4, -1, List.of("l_unlock"), 1, 2, "+25% Beam fire rate", SkillStat.laserRate(0.25)),
        new SkillNode("l_rate_2", "Pulse Rate II", "beam", "square", "bolt", 4, 0, List.of("l_rate_1"), 1, 2, "+30% Beam fire rate", SkillStat.laserRate(0.30)),
        new SkillNode("l_rate_3", "Pulse Surge", "beam", "circle", "bolt", 4, 1, List.of("l_rate_2"), 1, 3, "+35% Beam fire rate", SkillStat.laserRate(0.35)),
        new SkillNode("l_len_1", "Focal Reach I", "beam", "circle", "speed", 5, -1, List.of("l_rate_1"), 1, 2, "+40% Beam length", SkillStat.laserLen(0.40)),
        new SkillNode("l_len_2", "Focal Reach II", "beam", "circle", "speed", 5, 0, List.of("l_len_1"), 1, 3, "+50% Beam length", SkillStat.laserLen(0.50)),
        new SkillNode("l_dmg", "Prism Output", "beam", "circle", "sword", 6, -1, List.of("l_len_1"), 1, 3, "+75% Beam damage", SkillStat.ballDmg(5, 0.75)),
        new SkillNode("l_split", "Extra Ray", "beam", "square", "count", 3, -2, List.of("l_unlock"), 1, 3, "+1 simultaneous laser ray", SkillStat.laserRays(1)),
        new SkillNode("l_split_2", "Star Array", "beam", "circle", "repeat", 3, -3, List.of("l_split"), 1, 4, "+1 extra laser ray", SkillStat.laserRays(1)),
        new SkillNode("l_gold", "Golden Sight", "beam", "circle", "star", 5, 1, List.of("l_len_2"), 1, 4, "+80% global pixel yield", SkillStat.globalVal(0.80))
    );

    public static final Map<String, SkillNode> SKILL_NODE_MAP = new HashMap<>();
    static {
        for (SkillNode n : SKILL_NODES) {
            SKILL_NODE_MAP.put(n.id, n);
        }
    }
}

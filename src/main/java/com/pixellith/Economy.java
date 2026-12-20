package com.pixellith;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

import static com.pixellith.Constants.*;

/**
 * Economy, upgrade levels, skill tree purchases, and PPS tracking.
 * 1:1 port of src/economy.js.
 */
public final class Economy {

    public static final class SkillBonuses {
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
        public final double[] ballDmg = new double[7];
        public final double[] ballSpd = new double[7];
        public final double[] ballVal = new double[7];
    }

    public double pixels;
    public double totalEarned;
    public int totalBallsBought;

    public int skillPoints;
    public int totalSkillPoints;
    public int nextMilestone;
    public IntConsumer onMilestone;
    public IntConsumer onBallUnlocked;

    public final int[] owned = new int[BALL_DEFS.length];
    public int guidingBalls;
    public int maxGuidingBalls = 10;

    public final int[] unlocked = new int[BALL_DEFS.length];
    public final List<Map<String, Integer>> ballUpgrades = new ArrayList<>();
    public final Map<String, Integer> globalUpgrades = new HashMap<>();
    public final Map<String, Integer> skillNodes = new HashMap<>();

    public SkillBonuses sk = new SkillBonuses();

    public double bonusDamageMult;
    public double bonusSpeedMult;
    public double bonusValueMult;
    public int bonusBallCap;
    public int upgradesFound;
    public int relicsFound;
    public int relicStars;

    private final double[] ppsBuckets = new double[10];
    private int ppsIdx;
    private double ppsTimer;
    public double pps;
    public final List<Double> ppsHistory = new ArrayList<>();
    private double currentEarnedWindow;

    public Economy() {
        reset();
    }

    public static int getXPForLevel(int level) {
        if (level <= 1) return 200;
        if (level == 2) return 1500;
        if (level == 3) return 10000;
        if (level == 4) return 28000;
        if (level == 5) return 65000;
        return (int) Math.round(10000.0 * Math.pow(1.9, level - 3));
    }

    public void reset() {
        pixels = 80;
        totalEarned = 80;
        totalBallsBought = 0;

        skillPoints = 2;
        totalSkillPoints = 2;
        nextMilestone = 60;
        onMilestone = null;
        onBallUnlocked = null;

        java.util.Arrays.fill(owned, 0);
        guidingBalls = 0;
        maxGuidingBalls = 10;

        java.util.Arrays.fill(unlocked, 0);
        unlocked[BALL_TYPE.STANDARD] = 1;
        unlocked[BALL_TYPE.SMASH] = 1;
        unlocked[BALL_TYPE.DIRECTIONAL] = 1;
        unlocked[BALL_TYPE.POISON] = 1;

        ballUpgrades.clear();
        for (BallDef def : BALL_DEFS) {
            Map<String, Integer> map = new HashMap<>();
            for (BallUpgradeDef u : def.upgrades) {
                map.put(u.id, 0);
            }
            ballUpgrades.add(map);
        }

        globalUpgrades.clear();
        for (BallUpgradeDef g : GLOBAL_UPGRADES) {
            globalUpgrades.put(g.id, 0);
        }

        skillNodes.clear();
        for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) {
            skillNodes.put(n.id, 0);
        }

        recomputeSkillStats();

        bonusDamageMult = 1.0;
        bonusSpeedMult = 1.0;
        bonusValueMult = 1.0;
        bonusBallCap = 0;
        upgradesFound = 0;
        relicsFound = 0;
        relicStars = 0;

        java.util.Arrays.fill(ppsBuckets, 0);
        ppsIdx = 0;
        ppsTimer = 0;
        pps = 0;
        ppsHistory.clear();
        currentEarnedWindow = 0;
    }

    public void recomputeSkillStats() {
        SkillBonuses s = new SkillBonuses();
        for (SkillTree.SkillNode node : SkillTree.SKILL_NODES) {
            if (skillNodes.getOrDefault(node.id, 0) <= 0 || node.stat == null) continue;
            SkillTree.SkillStat st = node.stat;
            s.globalVal += st.globalVal;
            s.xpMult += st.xpMult;
            s.ballCap += st.ballCap;
            s.relicMult += st.relicMult;
            s.sonar += st.sonar;
            s.crit += st.crit;
            s.smashRad += st.smashRad;
            s.dirWidth += st.dirWidth;
            s.poisonSpread += st.poisonSpread;
            s.poisonDur += st.poisonDur;
            s.poisonCap += st.poisonCap;
            s.bombRad += st.bombRad;
            s.chainBonus += st.chainBonus;
            s.fuseCut += st.fuseCut;
            s.laserRate += st.laserRate;
            s.laserLen += st.laserLen;
            s.laserRays += st.laserRays;
            if (st.ballDmgType >= 0) s.ballDmg[st.ballDmgType] += st.ballDmgVal;
            if (st.ballSpdType >= 0) s.ballSpd[st.ballSpdType] += st.ballSpdVal;
            if (st.ballValType >= 0) s.ballVal[st.ballValType] += st.ballValVal;
        }
        this.sk = s;
    }

    public double getSkillBonus(String key) {
        if (sk == null) return 0;
        return switch (key) {
            case "globalVal" -> sk.globalVal;
            case "xpMult" -> sk.xpMult;
            case "ballCap" -> sk.ballCap;
            case "relicMult" -> sk.relicMult;
            case "sonar" -> sk.sonar;
            case "crit" -> sk.crit;
            case "smashRad" -> sk.smashRad;
            case "dirWidth" -> sk.dirWidth;
            case "poisonSpread" -> sk.poisonSpread;
            case "poisonDur" -> sk.poisonDur;
            case "poisonCap" -> sk.poisonCap;
            case "bombRad" -> sk.bombRad;
            case "chainBonus" -> sk.chainBonus;
            case "fuseCut" -> sk.fuseCut;
            case "laserRate" -> sk.laserRate;
            case "laserLen" -> sk.laserLen;
            case "laserRays" -> sk.laserRays;
            default -> 0;
        };
    }

    public void addPixels(double amount) {
        if (amount <= 0) return;
        double finalAmt = amount * getGlobalValueMult();
        pixels += finalAmt;
        totalEarned += finalAmt;
        currentEarnedWindow += finalAmt;
    }

    public void checkMilestone(int destroyedCount) {
        while (destroyedCount >= nextMilestone) {
            int pts = 2;
            skillPoints += pts;
            totalSkillPoints += pts;
            nextMilestone = (int) Math.round(nextMilestone * 2.15 + 80);
            if (onMilestone != null) onMilestone.accept(pts);
        }
    }

    public void addRawBonus(double amount) {
        if (amount <= 0) return;
        pixels += amount;
        totalEarned += amount;
        currentEarnedWindow += amount;
    }

    public void tickPPS(double dt) {
        ppsTimer += dt;
        if (ppsTimer >= 0.5) {
            ppsBuckets[ppsIdx] = currentEarnedWindow / ppsTimer;
            ppsIdx = (ppsIdx + 1) % ppsBuckets.length;
            currentEarnedWindow = 0;
            ppsTimer = 0;
            double sum = 0;
            for (double b : ppsBuckets) sum += b;
            pps = sum / ppsBuckets.length;
            ppsHistory.add(pps);
            if (ppsHistory.size() > 40) ppsHistory.remove(0);
        }
    }

    // ── Skill Tree API ──
    public int getSkillLevel(String id) {
        return skillNodes.getOrDefault(id, 0);
    }

    public boolean isSkillUnlocked(String id) {
        SkillTree.SkillNode node = SkillTree.SKILL_NODE_MAP.get(id);
        if (node == null) return false;
        if (node.prereqs == null || node.prereqs.isEmpty()) return true;
        for (String p : node.prereqs) {
            if (skillNodes.getOrDefault(p, 0) >= 1) return true;
        }
        return false;
    }

    public double getSkillCost(String id) {
        SkillTree.SkillNode node = SkillTree.SKILL_NODE_MAP.get(id);
        if (node == null) return Double.POSITIVE_INFINITY;
        int lvl = getSkillLevel(id);
        if (lvl >= node.max) return Double.POSITIVE_INFINITY;
        return node.cost > 0 ? node.cost : 1;
    }

    public String getSkillState(String id) {
        SkillTree.SkillNode node = SkillTree.SKILL_NODE_MAP.get(id);
        if (node == null) return "locked";
        int lvl = getSkillLevel(id);
        if (lvl >= node.max) return "maxed";
        if (!isSkillUnlocked(id)) return "locked";
        return "available";
    }

    public boolean buySkillNode(String id) {
        SkillTree.SkillNode node = SkillTree.SKILL_NODE_MAP.get(id);
        if (node == null) return false;
        if (!isSkillUnlocked(id)) return false;
        int lvl = getSkillLevel(id);
        if (lvl >= node.max) return false;
        double cost = getSkillCost(id);
        if (skillPoints < cost) return false;

        skillPoints -= (int) cost;
        skillNodes.put(id, lvl + 1);
        recomputeSkillStats();

        if (node.stat != null && node.stat.unlockBall >= 0) {
            int tid = node.stat.unlockBall;
            if (unlocked[tid] == 0) {
                unlocked[tid] = 1;
                owned[tid] += 1;
                totalBallsBought += 1;
                if (onBallUnlocked != null) onBallUnlocked.accept(tid);
            }
        }
        return true;
    }

    public int[] getSkillCompletion() {
        int cur = 0;
        int max = 0;
        for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) {
            cur += getSkillLevel(n.id);
            max += n.max;
        }
        return new int[] {cur, max};
    }

    public int getTotalOwned() {
        int s = 0;
        for (int v : owned) s += v;
        return s;
    }

    public int getUnlockedCount() {
        int s = 0;
        for (int v : unlocked) if (v != 0) s++;
        return s;
    }

    public double getMaxBalls() {
        return Double.POSITIVE_INFINITY;
    }

    public int getGlobalUpgrade(String id) {
        if ("sonar".equals(id)) return Math.max(globalUpgrades.getOrDefault("sonar", 0), (int) getSkillBonus("sonar"));
        return globalUpgrades.getOrDefault(id, 0);
    }

    public int getBallUpgrade(int typeId, String id) {
        if (typeId < 0 || typeId >= ballUpgrades.size()) return 0;
        return ballUpgrades.get(typeId).getOrDefault(id, 0);
    }

    public double getGlobalValueMult() {
        return (1.0 + getGlobalUpgrade("valueMult") * 0.25 + getSkillBonus("globalVal")) * bonusValueMult;
    }

    public double getRareValueMult() {
        return 1.0 + getSkillBonus("relicMult") * 0.5;
    }

    public double getRelicRewardMult() {
        return 1.0 + getSkillBonus("relicMult");
    }

    public double getUpgradeBonusMult() {
        return 1.0 + getSkillBonus("relicMult") * 0.5;
    }

    public double getFogRevealMult() {
        return 1.0 + getSkillBonus("sonar") * 0.35;
    }

    public double getGlobalCritChance() {
        return Math.min(0.60, getSkillBonus("crit"));
    }

    public double getBallDamage(int typeId) {
        BallDef def = BALL_DEFS[typeId];
        int lvl = getBallUpgrade(typeId, "damage");
        double globalDmg = 1.0 + globalUpgrades.getOrDefault("globalDamage", 0) * 0.20;
        double skMult = 1.0 + (sk != null && typeId < sk.ballDmg.length ? sk.ballDmg[typeId] : 0);
        return def.baseDamage * (1.0 + lvl * 0.35 + Math.pow(lvl, 1.35) * 0.08) * globalDmg * skMult * bonusDamageMult;
    }

    public double getBallSpeed(int typeId) {
        BallDef def = BALL_DEFS[typeId];
        int lvl = getBallUpgrade(typeId, "speed");
        double globalSpd = 1.0 + globalUpgrades.getOrDefault("globalSpeed", 0) * 0.10;
        double skSpd = 1.0 + (sk != null && typeId < sk.ballSpd.length ? sk.ballSpd[typeId] : 0);
        return Math.min(360.0, def.baseSpeed * (1.0 + lvl * 0.09) * globalSpd * skSpd * bonusSpeedMult);
    }

    public double getBallValueMult(int typeId) {
        int vLvl = Math.max(getBallUpgrade(typeId, "value"), getBallUpgrade(typeId, "mult"));
        if (ballUpgrades.get(typeId).containsKey("value")) vLvl = getBallUpgrade(typeId, "value");
        else if (ballUpgrades.get(typeId).containsKey("mult")) vLvl = getBallUpgrade(typeId, "mult");
        double skVal = sk != null && typeId < sk.ballVal.length ? sk.ballVal[typeId] : 0;
        return 1.0 + vLvl * 0.22 + skVal;
    }

    public double getBallCost(int typeId, int qty) {
        BallDef def = BALL_DEFS[typeId];
        int have = owned[typeId];
        double total = 0;
        for (int i = 0; i < qty; i++) {
            total += Math.floor(def.baseCost * Math.pow(def.costScale, have + i));
        }
        return total;
    }

    public int[] getMaxAffordableBalls(int typeId) {
        BallDef def = BALL_DEFS[typeId];
        int total = 0;
        int count = 0;
        int have = owned[typeId];
        while (count < 500) {
            int next = (int) Math.floor(def.baseCost * Math.pow(def.costScale, have + count));
            if (total + next > pixels) break;
            total += next;
            count++;
        }
        return new int[] {count, total};
    }

    public double getBallUpgradeCost(int typeId, String upgId) {
        BallDef def = BALL_DEFS[typeId];
        BallUpgradeDef u = null;
        for (BallUpgradeDef cand : def.upgrades) {
            if (cand.id.equals(upgId)) { u = cand; break; }
        }
        if (u == null) return Double.POSITIVE_INFINITY;
        int lvl = getBallUpgrade(typeId, upgId);
        if (lvl >= u.max) return Double.POSITIVE_INFINITY;
        return Math.floor(u.baseCost * Math.pow(u.scale, lvl));
    }

    public double getGlobalUpgradeCost(String upgId) {
        BallUpgradeDef u = null;
        for (BallUpgradeDef cand : GLOBAL_UPGRADES) {
            if (cand.id.equals(upgId)) { u = cand; break; }
        }
        if (u == null) return Double.POSITIVE_INFINITY;
        int lvl = getGlobalUpgrade(upgId);
        if (lvl >= u.max) return Double.POSITIVE_INFINITY;
        return Math.floor(u.baseCost * Math.pow(u.scale, lvl));
    }

    public boolean unlockBall(int typeId) {
        if (typeId < 0 || typeId >= BALL_DEFS.length) return false;
        BallDef def = BALL_DEFS[typeId];
        if (unlocked[typeId] != 0) return false;
        if (pixels < def.unlockCost) return false;
        pixels -= def.unlockCost;
        unlocked[typeId] = 1;
        owned[typeId] += 1;
        totalBallsBought += 1;
        return true;
    }

    public int buyBall(int typeId, int qty) {
        if (unlocked[typeId] == 0) return 0;
        int n = qty;
        if (n <= 0) return 0;
        double cost = getBallCost(typeId, n);
        if (pixels < cost) return 0;
        pixels -= cost;
        owned[typeId] += n;
        totalBallsBought += n;
        return n;
    }

    public int buyMaxBalls(int typeId) {
        if (unlocked[typeId] == 0) return 0;
        int[] res = getMaxAffordableBalls(typeId);
        int n = res[0];
        if (n <= 0) return 0;
        double cost = getBallCost(typeId, n);
        if (pixels < cost) return 0;
        pixels -= cost;
        owned[typeId] += n;
        totalBallsBought += n;
        return n;
    }

    public boolean buyBallUpgrade(int typeId, String upgId) {
        double cost = getBallUpgradeCost(typeId, upgId);
        if (!Double.isFinite(cost) || pixels < cost) return false;
        pixels -= cost;
        ballUpgrades.get(typeId).merge(upgId, 1, Integer::sum);
        return true;
    }

    public boolean buyGlobalUpgrade(String upgId) {
        double cost = getGlobalUpgradeCost(upgId);
        if (!Double.isFinite(cost) || pixels < cost) return false;
        pixels -= cost;
        globalUpgrades.merge(upgId, 1, Integer::sum);
        return true;
    }

    public void applyUpgradePixelBonus(World.UpgradePixel up) {
        upgradesFound++;
        skillPoints += 2;
        totalSkillPoints += 2;
        if (guidingBalls < maxGuidingBalls) {
            guidingBalls++;
        }
        double mult = getUpgradeBonusMult();
        switch (up.kind) {
            case "damage" -> bonusDamageMult *= 1.0 + 0.08 * mult;
            case "speed" -> bonusSpeedMult = Math.min(2.4, bonusSpeedMult * (1.0 + 0.06 * mult));
            case "value" -> bonusValueMult *= 1.0 + 0.12 * mult;
            case "cap" -> bonusBallCap += (int) Math.round(75.0 * mult);
            default -> addRawBonus(Math.max(150, Math.round(totalEarned * 0.08 * mult)));
        }
    }

    public static String formatNum(double n) {
        if (!Double.isFinite(n)) return "MAX";
        if (n < 1000) return NumberFormat.getIntegerInstance(Locale.US).format((long) Math.floor(n));
        if (n < 1e6) return String.format(Locale.US, n < 1e4 ? "%.2fK" : "%.1fK", n / 1e3);
        if (n < 1e9) return String.format(Locale.US, "%.2fM", n / 1e6);
        return String.format(Locale.US, "%.2fB", n / 1e9);
    }
}

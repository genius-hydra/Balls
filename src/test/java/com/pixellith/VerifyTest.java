package com.pixellith;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import static com.pixellith.Constants.*;

/**
 * 1:1 port of tests/verify.mjs plus additional parity checks.
 */
public final class VerifyTest {
    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) {
            throw new AssertionError(msg + " — expected " + expected + ", got " + actual);
        }
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " — expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        System.out.println("--- PIXELLITH: 10M Java Verification Suite ---");

        // 1. World size & deterministic generation speed
        int seedA = Rng.hashSeed("ALPHA-SEED");
        long t0 = System.nanoTime();
        World worldA1 = new World(seedA);
        double genMs = (System.nanoTime() - t0) / 1_000_000.0;
        System.out.printf("✓ World generated (10,240,000 px) in %.1f ms%n", genMs);

        assertEquals(10_240_000, TOTAL_PIXELS, "TOTAL_PIXELS");
        assertEquals(TOTAL_PIXELS, worldA1.mat.length, "worldA1.mat.length");
        assertTrue(worldA1.totalMineable > 9_800_000, "Mineable pixels should be ~10M");

        World worldA2 = new World(seedA);
        assertEquals(worldA1.goldenX, worldA2.goldenX, "Deterministic goldenX");
        assertEquals(worldA1.goldenY, worldA2.goldenY, "Deterministic goldenY");
        // Verify exact match with JS ALPHA-SEED coordinates (1801,507)
        assertEquals(1801, worldA1.goldenX, "Exact JS parity goldenX for ALPHA-SEED");
        assertEquals(507, worldA1.goldenY, "Exact JS parity goldenY for ALPHA-SEED");

        byte[] slice1 = Arrays.copyOfRange(worldA1.mat, 1600 * WORLD_W, 1600 * WORLD_W + 500);
        byte[] slice2 = Arrays.copyOfRange(worldA2.mat, 1600 * WORLD_W, 1600 * WORLD_W + 500);
        assertTrue(Arrays.equals(slice1, slice2), "Row slice deterministic");

        World worldB = new World(Rng.hashSeed("BETA-SEED"));
        assertTrue(worldA1.goldenX * 10000 + worldA1.goldenY != worldB.goldenX * 10000 + worldB.goldenY, "Different seeds differ");
        assertEquals(694, worldB.goldenX, "Exact JS parity goldenX for BETA-SEED");
        assertEquals(877, worldB.goldenY, "Exact JS parity goldenY for BETA-SEED");
        System.out.printf("✓ Determinism & JS parity verified (Golden Pixel A @ %d,%d; B @ %d,%d)%n",
            worldA1.goldenX, worldA1.goldenY, worldB.goldenX, worldB.goldenY);

        // 2. Scan all 10.24M pixels: verify EXACTLY ONE Golden Pixel!
        int goldenCount = 0;
        int upgradeCount = 0;
        int relicPxCount = 0;
        for (int i = 0; i < TOTAL_PIXELS; i++) {
            int m = worldA1.mat[i] & 0xFF;
            if (m == MAT.GOLDEN) goldenCount++;
            else if (m == MAT.UPGRADE) upgradeCount++;
            else if (m == MAT.RELIC) relicPxCount++;
        }
        assertEquals(1, goldenCount, "Expected EXACTLY 1 Golden Pixel");
        assertEquals(28, worldA1.relics.size(), "Expected 28 handcrafted relics");
        assertTrue(upgradeCount >= 100, "Expected >=100 upgrade pixels");
        assertEquals(1623, relicPxCount, "Expected 1623 relic pixels matching JS");
        assertEquals(110, upgradeCount, "Expected 110 upgrade pixels matching JS");
        System.out.printf("✓ Exactly 1 Golden Pixel, %d relics (%d relic px), %d upgrade pixels%n",
            worldA1.relics.size(), relicPxCount, upgradeCount);

        // 3. Economy, starting with 0 balls, unlocking all balls, upgrades & Golden Pixel callback
        Economy econ = new Economy();
        assertEquals(0, econ.getTotalOwned(), "Must start with zero balls");
        final boolean[] flags = new boolean[3]; // [gotUpgrade, gotRelic, gotGolden]
        worldA1.onPixelDestroyed = (x, y, m, val, src, silent, xp) -> econ.addPixels(val);
        worldA1.onUpgradePixel = up -> { flags[0] = true; econ.applyUpgradePixelBonus(up); };
        worldA1.onRelicDiscovered = r -> flags[1] = true;
        worldA1.onGoldenPixel = (x, y) -> flags[2] = true;

        econ.addRawBonus(1_000_000);
        for (int t = 0; t < BALL_DEFS.length; t++) {
            if (econ.unlocked[t] == 0) {
                assertTrue(econ.unlockBall(t), "Should unlock ball type " + t);
            }
        }
        assertEquals(BALL_DEFS.length, econ.getUnlockedCount(), "All ball types unlocked");
        assertEquals(10, econ.buyBall(BALL_TYPE.STANDARD, 10), "Buy 10 standard balls");
        assertTrue(econ.buyBallUpgrade(BALL_TYPE.SMASH, "radius"), "Buy smash radius upgrade");
        assertTrue(econ.buyGlobalUpgrade("valueMult"), "Buy global valueMult upgrade");
        assertTrue(econ.buySkillNode("s_dmg_1"), "Should purchase root skill node");
        assertEquals("maxed", econ.getSkillState("s_dmg_1"), "s_dmg_1 maxed");
        assertEquals("available", econ.getSkillState("s_dmg_2"), "s_dmg_2 available");
        System.out.println("✓ All 8 ball defs unlocked, purchased, and upgraded (+ Skill Tree verified)");

        // 4. Test poison spreading
        int cx = WORLD_W >> 1;
        int cy = WORLD_H >> 1;
        worldA1.applyPoison(cx + 75, cy, 5.0);
        assertTrue(worldA1.poisonCount > 0, "Poison count > 0");
        for (int k = 0; k < 25; k++) worldA1.updatePoison(0.1, 1.0);
        assertTrue(worldA1.destroyedCount > 0, "Poison must erode and destroy pixels");
        System.out.printf("✓ Poison spread & erosion verified (%d active, %d eroded)%n",
            worldA1.poisonCount, worldA1.destroyedCount);

        // 5. Test Upgrade Pixel, Relic & Golden Pixel triggers
        World.UpgradePixel up = worldA1.upgradePixels.get(0);
        int guideBefore = econ.guidingBalls;
        worldA1.damagePixel(up.x, up.y, 999, 0, 1.0, true);
        assertTrue(flags[0], "Upgrade pixel callback triggered");
        assertEquals(guideBefore + 1, econ.guidingBalls, "Purple Shard Block grants +1 Guiding Ball");

        World.RelicInstance rel = worldA1.relics.get(0);
        worldA1.damageCircle(rel.cx, rel.cy, 8, 999, 0, 1.0, true);
        assertTrue(flags[1], "Relic discovery callback triggered");

        worldA1.damagePixel(worldA1.goldenX, worldA1.goldenY, 999, 0, 1.0, true);
        assertTrue(flags[2], "Golden pixel callback triggered");

        // Verify unbreakable Silver Mystery Statues
        assertTrue(worldA1.statues.size() >= 6, "Expected Silver Mystery Statues");
        World.StatueInstance st = worldA1.statues.get(0);
        int silverX = -1, silverY = -1;
        outer:
        for (int dy = -st.h; dy <= st.h; dy++) {
            for (int dx = -st.w; dx <= st.w; dx++) {
                int px = st.cx + dx;
                int py = st.cy + dy;
                if ((worldA1.mat[py * WORLD_W + px] & 0xFF) == MAT.SILVER) {
                    silverX = px;
                    silverY = py;
                    break outer;
                }
            }
        }
        assertTrue(silverX >= 0, "Statue must contain MAT.SILVER pixels");
        assertEquals(0, worldA1.damagePixel(silverX, silverY, 99999, 0, 1.0, true), "Silver statue pixels must be unbreakable");
        assertEquals(MAT.SILVER, worldA1.mat[silverY * WORLD_W + silverX] & 0xFF, "Silver pixel remains intact");
        System.out.printf("✓ Upgrade Pixel, Relic Discovery, Golden Pixel, and %d Unbreakable Silver Statues verified%n",
            worldA1.statues.size());

        // 6. Save/Load delta roundtrip
        List<World.ModifiedChunk> chunks = worldA1.exportModifiedChunks();
        SaveManager.SavePayload payload = new SaveManager.SavePayload();
        payload.seed = seedA;
        payload.fog = worldA1.fog;
        payload.chunks = chunks;
        payload.economy = SaveManager.serializeEconomy(econ);
        String json = SaveManager.exportSaveJSON(payload);
        SaveManager.SavePayload parsed = SaveManager.importSaveJSON(json);
        World worldRestored = new World(parsed.seed);
        worldRestored.applyModifiedChunks(parsed.chunks, parsed.fog);
        assertEquals(MAT.AIR, worldRestored.mat[worldA1.goldenY * WORLD_W + worldA1.goldenX] & 0xFF,
            "Restored world preserves destroyed Golden Pixel");
        assertEquals(worldA1.destroyedCount, worldRestored.destroyedCount, "Restored destroyed count matches");
        System.out.printf("✓ Delta save/load roundtrip verified (%d modified chunks, %.1f KB JSON)%n",
            chunks.size(), json.length() / 1024.0);

        // 7. Stress-test physics with 2,500 simultaneous balls!
        ParticlePool particles = new ParticlePool();
        PhysicsSystem physics = new PhysicsSystem(worldA1, particles, econ, null);
        physics.fxDensity = 0;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < 2500; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double r = 4.0 + rng.nextDouble() * 34.0;
            physics.spawnBall(i % 7, cx + Math.cos(ang) * r, cy + Math.sin(ang) * r);
        }
        long simStart = System.nanoTime();
        int frames = 20;
        for (int f = 0; f < frames; f++) {
            physics.update(1.0 / 60.0, cx, cy, 400, 300);
        }
        double avgFrameMs = ((System.nanoTime() - simStart) / 1_000_000.0) / frames;
        System.out.printf("✓ Physics stress test: 2,500 active balls across 7 types → %.2f ms/frame avg%n", avgFrameMs);

        // 8. Check buildChunkRGBA output
        World.ChunkRGBAOut chunkOut = worldA1.buildChunkRGBA(0);
        assertEquals(128 * 128 * 4, chunkOut.rgba.length, "Chunk RGBA length");
        System.out.println("✓ Chunk RGBA upload buffer verified");

        // 9. Verify Skill Tree graph integrity, prerequisites, purchasing, real stat effects
        assertEquals(60, SkillTree.SKILL_NODES.size(), "Expected 60 skill nodes");
        Set<String> nodeIds = new HashSet<>();
        for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) nodeIds.add(n.id);
        int circleCount = 0;
        int squareCount = 0;
        for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) {
            assertTrue(SkillTree.SKILL_BRANCHES.containsKey(n.branch), "Valid branch for " + n.id);
            if ("circle".equals(n.shape)) circleCount++;
            else if ("square".equals(n.shape)) squareCount++;
            for (String p : n.prereqs) {
                assertTrue(nodeIds.contains(p), "Missing prerequisite " + p + " for " + n.id);
            }
        }
        assertEquals(31, circleCount, "Expected 31 circles");
        assertEquals(29, squareCount, "Expected 29 squares");

        Economy skEcon = new Economy();
        skEcon.skillPoints = 20;
        assertEquals("available", skEcon.getSkillState("s_dmg_1"), "s_dmg_1 available");
        assertEquals("locked", skEcon.getSkillState("s_dmg_2"), "s_dmg_2 locked");
        double dmgBefore = skEcon.getBallDamage(BALL_TYPE.STANDARD);
        assertTrue(skEcon.buySkillNode("s_dmg_1"), "Buy root branch node");
        assertEquals("available", skEcon.getSkillState("s_dmg_2"), "Child node unlocks immediately");
        assertTrue(skEcon.getBallDamage(BALL_TYPE.STANDARD) > dmgBefore, "Skill node changes real ball damage");

        double valBefore = skEcon.getGlobalValueMult();
        assertTrue(skEcon.buySkillNode("m_value_1"), "Buy m_value_1");
        assertTrue(skEcon.getGlobalValueMult() > valBefore, "Resource node changes real value mult");

        assertTrue(Double.isInfinite(skEcon.getMaxBalls()), "Ball count is unlimited");
        assertTrue(skEcon.buySkillNode("m_cap_1"), "Buy m_cap_1");

        // Verify unlocking Vortex via Skill Tree
        assertTrue(skEcon.buySkillNode("b_dmg_1"), "Buy b_dmg_1");
        assertTrue(skEcon.buySkillNode("b_dmg_2"), "Buy b_dmg_2");
        assertTrue(skEcon.buySkillNode("b_plus"), "Buy b_plus");
        assertTrue(skEcon.buySkillNode("b_spd_1"), "Buy b_spd_1");
        assertTrue(skEcon.buySkillNode("b_spd_2"), "Buy b_spd_2");
        assertTrue(skEcon.buySkillNode("v_unlock"), "Unlock Vortex via Skill Tree");
        assertEquals(1, skEcon.unlocked[BALL_TYPE.MAGNET], "Vortex should be unlocked");
        System.out.printf("✓ Skill Tree verified (%d nodes: %d circles, %d squares) + real stat effects OK%n",
            SkillTree.SKILL_NODES.size(), circleCount, squareCount);

        // 10. Verify full Economy + SaveManager JSON roundtrip
        SaveManager.SavePayload fullP = new SaveManager.SavePayload();
        fullP.seed = seedA;
        fullP.playTime = 42.5;
        fullP.camX = 1610.25;
        fullP.camY = 1595.75;
        fullP.zoom = 14.0;
        fullP.goldenFound = true;
        fullP.economy = SaveManager.serializeEconomy(econ);
        fullP.achievements = List.of("first_blood", "golden_pixel");
        fullP.relicsDiscovered = List.of(rel.id);
        fullP.upgradesCollected = List.of(up.idx);
        fullP.fog = worldA1.fog;
        fullP.chunks = chunks;
        fullP.balls = List.of(new int[] {BALL_TYPE.STANDARD, 1600, 1600}, new int[] {BALL_TYPE.SMASH, 1605, 1598});
        String fullJson = SaveManager.exportSaveJSON(fullP);
        SaveManager.SavePayload restoredP = SaveManager.importSaveJSON(fullJson);
        Economy econRestored = new Economy();
        SaveManager.deserializeEconomy(econRestored, restoredP.economy);
        assertEquals(econ.skillPoints, econRestored.skillPoints, "Restored skillPoints");
        assertEquals(econ.owned[BALL_TYPE.STANDARD], econRestored.owned[BALL_TYPE.STANDARD], "Restored owned");
        assertEquals(1, econRestored.getSkillLevel("s_dmg_1"), "Restored skillNode s_dmg_1");
        assertEquals(1, econRestored.getBallUpgrade(BALL_TYPE.SMASH, "radius"), "Restored ballUpgrade");
        assertEquals(1, econRestored.getGlobalUpgrade("valueMult"), "Restored globalUpgrade");
        assertEquals(econ.guidingBalls, econRestored.guidingBalls, "Restored guidingBalls");
        assertEquals(2, restoredP.balls.size(), "Restored balls count");

        // 11. Verify Renderer, SkillTreePanel painting, I18n, Achievements, AudioEngine
        Renderer renderer = new Renderer(worldA1);
        java.awt.image.BufferedImage frameBuf = new java.awt.image.BufferedImage(1280, 800, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D fg = frameBuf.createGraphics();
        renderer.render(fg, 1280, 800, cx, cy, 18.0, physics, particles);
        fg.dispose();
        renderer.renderMinimap(0.3, cx, cy, 18.0, 1280, 800);

        SkillTreePanel stp = new SkillTreePanel(econRestored, null, null);
        stp.setSize(1280, 800);
        stp.fit();
        java.awt.Graphics2D sg = frameBuf.createGraphics();
        stp.paint(sg);
        sg.dispose();

        // Check deterministic FNV-1a hash of fresh ALPHA-SEED world.mat
        World worldHashCheck = new World(seedA);
        int fnv = 0x811c9dc5;
        for (int i = 0; i < TOTAL_PIXELS; i++) {
            fnv ^= (worldHashCheck.mat[i] & 0xFF);
            fnv *= 0x01000193;
        }
        System.out.printf("✓ Fresh ALPHA-SEED world.mat FNV-1a hash: %08x%n", fnv);

        assertEquals("Pixels", I18n.t("en", "pixels"), "I18n en");
        assertEquals("ゴールデンピクセル発見", I18n.t("ja", "goldenTitle"), "I18n ja");
        AchievementManager am = new AchievementManager(null);
        assertEquals(16, ACHIEVEMENTS.size(), "16 achievements");
        am.deserialize(List.of("first_blood"));
        assertTrue(am.unlocked.contains("first_blood"), "Achievement roundtrip");
        System.out.println("✓ All Java core, renderer, i18n, achievement & UI modules passed verification!");
    }
}

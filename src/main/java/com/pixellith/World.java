package com.pixellith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static com.pixellith.Constants.*;

/**
 * 3200 x 3200 (10,240,000 pixels) procedural world, poison simulation, fog of war,
 * chunk RGBA builder, and compact modified-chunk delta save/load.
 * 1:1 port of src/world.js.
 */
public final class World {

    public static final class UpgradePixel {
        public final int x;
        public final int y;
        public final int idx;
        public boolean collected;
        public final String kind;
        public final String label;

        public UpgradePixel(int x, int y, int idx, String kind, String label) {
            this.x = x;
            this.y = y;
            this.idx = idx;
            this.kind = kind;
            this.label = label;
        }
    }

    public static final class RelicInstance {
        public final String id;
        public final String name;
        public final String lore;
        public final int reward;
        public final int cx;
        public final int cy;
        public final int ox;
        public final int oy;
        public final int w;
        public final int h;
        public final int totalPixels;
        public int revealedPixels;
        public boolean discovered;

        public RelicInstance(String id, String name, String lore, int reward,
                             int cx, int cy, int ox, int oy, int w, int h, int totalPixels) {
            this.id = id;
            this.name = name;
            this.lore = lore;
            this.reward = reward;
            this.cx = cx;
            this.cy = cy;
            this.ox = ox;
            this.oy = oy;
            this.w = w;
            this.h = h;
            this.totalPixels = totalPixels;
        }
    }

    public static final class StatueInstance {
        public final String id;
        public final String name;
        public final int cx;
        public final int cy;
        public final int w;
        public final int h;

        public StatueInstance(String id, String name, int cx, int cy, int w, int h) {
            this.id = id;
            this.name = name;
            this.cx = cx;
            this.cy = cy;
            this.w = w;
            this.h = h;
        }
    }

    public static final class ModifiedChunk {
        public final int cIdx;
        public final byte[] bitset;

        public ModifiedChunk(int cIdx, byte[] bitset) {
            this.cIdx = cIdx;
            this.bitset = bitset;
        }
    }

    public static final class ChunkRGBAOut {
        public final int cx;
        public final int cy;
        public final byte[] rgba;

        public ChunkRGBAOut(int cx, int cy, byte[] rgba) {
            this.cx = cx;
            this.cy = cy;
            this.rgba = rgba;
        }
    }

    @FunctionalInterface
    public interface PixelDestroyedListener {
        void onPixelDestroyed(int x, int y, int mat, double baseVal, int sourceType, boolean silent, int baseXp);
    }

    @FunctionalInterface
    public interface UpgradePixelListener {
        void onUpgradePixel(UpgradePixel up);
    }

    @FunctionalInterface
    public interface RelicDiscoveredListener {
        void onRelicDiscovered(RelicInstance relic);
    }

    @FunctionalInterface
    public interface GoldenPixelListener {
        void onGoldenPixel(int x, int y);
    }

    public int seed;
    public final int width = WORLD_W;
    public final int height = WORLD_H;

    public final byte[] mat = new byte[TOTAL_PIXELS];
    public final short[] hp = new short[TOTAL_PIXELS];
    public final byte[] shade = new byte[TOTAL_PIXELS];
    public final byte[] flags = new byte[TOTAL_PIXELS];

    public final byte[] fog = new byte[FOG_W * FOG_H];
    public boolean fogDirty = true;
    public int exploredCells = 0;

    public final byte[] chunkDirty = new byte[TOTAL_CHUNKS];
    public final byte[] chunkModified = new byte[TOTAL_CHUNKS];
    public final List<Integer> dirtyChunkList = new ArrayList<>();

    public final byte[] chunkRGBA = new byte[CHUNK_SIZE * CHUNK_SIZE * 4];

    public int maxPoison = 12000;
    public final int[] poisonIdx = new int[60000];
    public final float[] poisonLife = new float[60000];
    public int poisonCount = 0;
    private double poisonTickAccum = 0;
    public double poisonDamage = 4.0;
    public int poisonSpreadRadius = 2;
    public double poisonDuration = 4.0;

    public int totalMineable = 0;
    public int destroyedCount = 0;
    public int goldenX = 0;
    public int goldenY = 0;
    public boolean goldenFound = false;

    public final List<UpgradePixel> upgradePixels = new ArrayList<>();
    public final List<RelicInstance> relics = new ArrayList<>();
    public final Map<Integer, Integer> relicIndexMap = new HashMap<>();
    public final List<StatueInstance> statues = new ArrayList<>();

    public PixelDestroyedListener onPixelDestroyed;
    public UpgradePixelListener onUpgradePixel;
    public RelicDiscoveredListener onRelicDiscovered;
    public GoldenPixelListener onGoldenPixel;

    public World(int seed) {
        generate(seed);
    }

    public void generate(int seed) {
        this.seed = seed;
        Rng.Mulberry32 rand = new Rng.Mulberry32(this.seed);

        Arrays.fill(mat, (byte) MAT.AIR);
        Arrays.fill(hp, (short) 0);
        Arrays.fill(shade, (byte) 128);
        Arrays.fill(flags, (byte) 0);
        Arrays.fill(fog, (byte) 0);
        exploredCells = 0;
        Arrays.fill(chunkDirty, (byte) 1);
        Arrays.fill(chunkModified, (byte) 0);
        dirtyChunkList.clear();
        for (int i = 0; i < TOTAL_CHUNKS; i++) dirtyChunkList.add(i);

        poisonCount = 0;
        destroyedCount = 0;
        goldenFound = false;
        upgradePixels.clear();
        relics.clear();
        relicIndexMap.clear();
        statues.clear();

        int cx = WORLD_W >> 1;
        int cy = WORLD_H >> 1;
        double maxDist = Math.hypot(cx, cy);

        final int N = 160;
        float[] biomeNoise = new float[(N + 1) * (N + 1)];
        float[] veinNoise = new float[(N + 1) * (N + 1)];
        float[] caveNoise = new float[(N + 1) * (N + 1)];
        for (int gy = 0; gy <= N; gy++) {
            for (int gx = 0; gx <= N; gx++) {
                int k = gy * (N + 1) + gx;
                biomeNoise[k] = (float) Rng.fbm2D(gx * 0.065, gy * 0.065, this.seed + 17, 3);
                veinNoise[k] = (float) Rng.fbm2D(gx * 0.14, gy * 0.14, this.seed + 911, 2);
                caveNoise[k] = (float) Rng.fbm2D(gx * 0.11, gy * 0.11, this.seed + 4219, 2);
            }
        }

        int borderThickness = 8;
        int startRx = 34;
        int startRy = 20;

        int mineable = 0;
        int sSeed = this.seed;

        for (int y = 0; y < WORLD_H; y++) {
            int dy = y - cy;
            int rowOffset = y * WORLD_W;
            boolean isYBorder = y < borderThickness || y >= WORLD_H - borderThickness;
            for (int x = 0; x < WORLD_W; x++) {
                int idx = rowOffset + x;
                if (isYBorder || x < borderThickness || x >= WORLD_W - borderThickness) {
                    mat[idx] = (byte) MAT.BORDER;
                    hp[idx] = (short) 65535;
                    shade[idx] = (byte) 128;
                    continue;
                }

                int dx = x - cx;
                double ang = Math.atan2(dy, dx);
                double wobble = Math.sin(ang * 4.0 + 0.6) * 5.0 + Math.cos(ang * 7.0 - 0.3) * 2.5;
                double ellip = (dx * dx) / ((startRx + wobble) * (startRx + wobble))
                             + (dy * dy) / ((startRy + wobble * 0.6) * (startRy + wobble * 0.6));
                if (ellip < 1.0) {
                    mat[idx] = (byte) MAT.AIR;
                    hp[idx] = 0;
                    continue;
                }

                double distRatio = Math.sqrt((double) dx * dx + (double) dy * dy) / maxDist;
                double bN = sampleGrid(biomeNoise, N, x, y);
                double vN = sampleGrid(veinNoise, N, x, y);
                double cN = sampleGrid(caveNoise, N, x, y);

                if (distRatio > 0.10 && cN > 0.79 && cN < 0.845) {
                    mat[idx] = (byte) MAT.AIR;
                    hp[idx] = 0;
                    continue;
                }

                int ph = x * 374761393 + y * 668265263 + sSeed;
                ph = (int) (long) ((double) (ph ^ (ph >>> 13)) * 1274126177.0);
                double r = ((ph ^ (ph >>> 16)) & 0xFFFFFFFFL) / 4294967296.0;

                double depth = distRatio * 1.15 + (bN - 0.5) * 0.42 + (vN - 0.5) * 0.34 + (r - 0.5) * 0.52;
                int m;
                if (depth < 0.04) m = MAT.TIER_1;
                else if (depth < 0.12) m = MAT.TIER_2;
                else if (depth < 0.20) m = MAT.TIER_3;
                else if (depth < 0.29) m = MAT.TIER_4;
                else if (depth < 0.39) m = MAT.TIER_5;
                else if (depth < 0.49) m = MAT.TIER_6;
                else if (depth < 0.60) m = MAT.TIER_7;
                else if (depth < 0.72) m = MAT.TIER_8;
                else if (depth < 0.84) m = MAT.TIER_9;
                else if (depth < 0.96) m = MAT.TIER_10;
                else m = MAT.TIER_11;

                int sh = (int) (118.0 + r * 36.0);

                mat[idx] = (byte) m;
                hp[idx] = (short) MATERIAL_META[m].hp;
                shade[idx] = (byte) sh;
                mineable++;
            }
        }

        // Starter accent blocks around spawn cavern
        for (int i = 0; i < 6; i++) {
            double ang = (i / 6.0) * Math.PI * 2.0 + rand.next() * 0.4;
            int px = (int) Math.round(cx + Math.cos(ang) * (startRx + 8));
            int py = (int) Math.round(cy + Math.sin(ang) * (startRy + 6));
            paintCluster(px, py, 2 + (int) (rand.next() * 2.0), i % 2 == 0 ? MAT.TIER_5 : MAT.TIER_4, rand);
        }

        // Place 28 handcrafted hidden relics deterministically
        List<Relics.RelicTemplate> templates = Relics.getRelicTemplates();
        List<int[]> placedCenters = new ArrayList<>();
        for (int i = 0; i < templates.size(); i++) {
            Relics.RelicTemplate tpl = templates.get(i);
            int rx = 0;
            int ry = 0;
            for (int attempt = 0; attempt < 40; attempt++) {
                double ang = rand.next() * Math.PI * 2.0;
                double rad = (tpl.minR + rand.next() * (tpl.maxR - tpl.minR)) * (WORLD_W * 0.46);
                rx = (int) Math.round(cx + Math.cos(ang) * rad);
                ry = (int) Math.round(cy + Math.sin(ang) * rad);
                if (rx < 40 || rx > WORLD_W - 40 || ry < 40 || ry > WORLD_H - 40) continue;
                boolean ok = true;
                for (int[] pc : placedCenters) {
                    if (Math.hypot(rx - pc[0], ry - pc[1]) < 150) {
                        ok = false;
                        break;
                    }
                }
                if (ok) break;
            }
            placedCenters.add(new int[] {rx, ry});

            Relics.SpriteData sprite = tpl.sprite;
            int ox = rx - (sprite.w >> 1);
            int oy = ry - (sprite.h >> 1);
            int relicArrIdx = relics.size();

            for (int py = oy - 2; py < oy + sprite.h + 2; py++) {
                for (int px = ox - 2; px < ox + sprite.w + 2; px++) {
                    if (px < borderThickness || py < borderThickness || px >= WORLD_W - borderThickness || py >= WORLD_H - borderThickness) continue;
                    int idx = py * WORLD_W + px;
                    if ((mat[idx] & 0xFF) == MAT.AIR) {
                        mat[idx] = (byte) MAT.OBSIDIAN;
                        hp[idx] = 10;
                        shade[idx] = (byte) 90;
                    }
                }
            }

            for (int[] p : sprite.pixels) {
                int px = ox + p[0];
                int py = oy + p[1];
                int palIdx = p[2];
                int idx = py * WORLD_W + px;
                mat[idx] = (byte) MAT.RELIC;
                hp[idx] = (short) MATERIAL_META[MAT.RELIC].hp;
                shade[idx] = (byte) palIdx;
                flags[idx] |= (byte) FLAG_SPECIAL_COLOR;
                relicIndexMap.put(idx, relicArrIdx);
            }

            relics.add(new RelicInstance(
                tpl.id, tpl.name, tpl.lore, tpl.reward,
                rx, ry, ox, oy, sprite.w, sprite.h, sprite.pixels.size()
            ));
        }

        // Place indestructible Silver Mystery Statues
        int[] silverShades = new int[] {0, 70, 115, 160, 205};
        List<Relics.SilverStatueTemplate> statueTemplates = Relics.getSilverStatues();
        for (int i = 0; i < statueTemplates.size(); i++) {
            Relics.SilverStatueTemplate tpl = statueTemplates.get(i);
            int sx = 0;
            int sy = 0;
            for (int attempt = 0; attempt < 40; attempt++) {
                double ang = rand.next() * Math.PI * 2.0;
                double rad = (tpl.minR + rand.next() * (tpl.maxR - tpl.minR)) * (WORLD_W * 0.46);
                sx = (int) Math.round(cx + Math.cos(ang) * rad);
                sy = (int) Math.round(cy + Math.sin(ang) * rad);
                if (sx < 40 || sx > WORLD_W - 40 || sy < 40 || sy > WORLD_H - 40) continue;
                boolean ok = true;
                for (int[] pc : placedCenters) {
                    if (Math.hypot(sx - pc[0], sy - pc[1]) < 90) {
                        ok = false;
                        break;
                    }
                }
                if (ok) break;
            }
            placedCenters.add(new int[] {sx, sy});

            Relics.SpriteData sprite = tpl.sprite;
            int ox = sx - (sprite.w >> 1);
            int oy = sy - (sprite.h >> 1);
            for (int[] p : sprite.pixels) {
                int px = ox + p[0];
                int py = oy + p[1];
                int palIdx = p[2];
                if (px < borderThickness || py < borderThickness || px >= WORLD_W - borderThickness || py >= WORLD_H - borderThickness) continue;
                int idx = py * WORLD_W + px;
                int curM = mat[idx] & 0xFF;
                if (curM != MAT.AIR && MATERIAL_META[curM].mineable) {
                    mineable--;
                }
                mat[idx] = (byte) MAT.SILVER;
                hp[idx] = (short) 65535;
                int sh = palIdx < silverShades.length ? silverShades[palIdx] : 0;
                shade[idx] = (byte) (sh != 0 ? sh : 132);
                flags[idx] = 0;
            }
            statues.add(new StatueInstance(tpl.id, tpl.name, sx, sy, sprite.w, sprite.h));
        }

        // Place 110 Upgrade-Pixels
        String[][] upgradeKinds = new String[][] {
            {"damage", "+10% Global Damage"},
            {"speed", "+8% Global Speed"},
            {"value", "+15% Pixel Value"},
            {"poison", "+Poison Power & Cap"},
            {"blast", "+Blast & Smash Radius"},
            {"cap", "+75 Max Ball Capacity"},
            {"bonus", "Resource Cache"},
        };

        for (int i = 0; i < 4; i++) {
            double ang = (i / 4.0) * Math.PI * 2.0 + 0.35 + rand.next() * 0.4;
            int ux = (int) Math.round(cx + Math.cos(ang) * (startRx + 24 + rand.next() * 18));
            int uy = (int) Math.round(cy + Math.sin(ang) * (startRy + 20 + rand.next() * 16));
            if (i == 0) {
                placeUpgradePixel(ux, uy, "unlock_hint", "Discovery Surge (+200 Pixels & +10% Damage)");
            } else {
                String[] k = upgradeKinds[i % upgradeKinds.length];
                placeUpgradePixel(ux, uy, k[0], k[1]);
            }
        }

        for (int i = 0; i < 106; i++) {
            double ang = rand.next() * Math.PI * 2.0;
            double radFactor = 0.08 + Math.pow(rand.next(), 0.72) * 0.84;
            int ux = (int) Math.round(cx + Math.cos(ang) * (radFactor * WORLD_W * 0.46));
            int uy = (int) Math.round(cy + Math.sin(ang) * (radFactor * WORLD_H * 0.46));
            if (ux < 24 || uy < 24 || ux >= WORLD_W - 24 || uy >= WORLD_H - 24) continue;
            if ((mat[uy * WORLD_W + ux] & 0xFF) == MAT.RELIC) continue;
            String[] k = upgradeKinds[i % upgradeKinds.length];
            placeUpgradePixel(ux, uy, k[0], k[1]);
        }

        // Place EXACTLY ONE hidden Golden Pixel
        double gAng = rand.next() * Math.PI * 2.0;
        double gRad = (0.48 + rand.next() * 0.38) * (WORLD_W * 0.46);
        this.goldenX = Math.max(40, Math.min(WORLD_W - 40, (int) Math.round(cx + Math.cos(gAng) * gRad)));
        this.goldenY = Math.max(40, Math.min(WORLD_H - 40, (int) Math.round(cy + Math.sin(gAng) * gRad)));

        for (int dy = -3; dy <= 3; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (dx == 0 && dy == 0) continue;
                int dist = Math.abs(dx) + Math.abs(dy);
                int idx = (this.goldenY + dy) * WORLD_W + (this.goldenX + dx);
                if (dist <= 3) {
                    mat[idx] = (byte) MAT.AMBER_VEIN;
                    hp[idx] = 28;
                    shade[idx] = (byte) 175;
                }
            }
        }
        int gIdx = this.goldenY * WORLD_W + this.goldenX;
        mat[gIdx] = (byte) MAT.GOLDEN;
        hp[gIdx] = (short) MATERIAL_META[MAT.GOLDEN].hp;
        shade[gIdx] = (byte) 255;
        flags[gIdx] = 0;

        this.totalMineable = mineable;

        revealCircle(cx, cy, startRx + 18);

        for (int y = cy - startRy - 14; y <= cy + startRy + 14; y++) {
            for (int x = cx - startRx - 14; x <= cx + startRx + 14; x++) {
                if ((mat[y * WORLD_W + x] & 0xFF) == MAT.AIR) {
                    markNeighborEdges(x, y);
                }
            }
        }
    }

    private static double sampleGrid(float[] grid, int n, int x, int y) {
        double fx = ((double) x / WORLD_W) * n;
        double fy = ((double) y / WORLD_H) * n;
        int ix = (int) fx;
        int iy = (int) fy;
        double tx = fx - ix;
        double ty = fy - iy;
        int k = iy * (n + 1) + ix;
        double a = grid[k];
        double b = grid[k + 1];
        double c = grid[k + (n + 1)];
        double d = grid[k + (n + 1) + 1];
        double top = a + (b - a) * tx;
        double bot = c + (d - c) * tx;
        return top + (bot - top) * ty;
    }

    private void paintCluster(int cx, int cy, int r, int material, Rng.Mulberry32 rand) {
        MaterialMeta meta = MATERIAL_META[material];
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy > r * r * (0.65 + rand.next() * 0.5)) continue;
                int x = cx + dx;
                int y = cy + dy;
                if (x < 10 || y < 10 || x >= WORLD_W - 10 || y >= WORLD_H - 10) continue;
                int idx = y * WORLD_W + x;
                int cur = mat[idx] & 0xFF;
                if (cur != MAT.AIR && cur != MAT.BORDER && cur != MAT.GOLDEN) {
                    mat[idx] = (byte) material;
                    hp[idx] = (short) meta.hp;
                    shade[idx] = (byte) (145 + (int) (rand.next() * 55.0));
                }
            }
        }
    }

    private void placeUpgradePixel(int x, int y, String kind, String label) {
        int idx = y * WORLD_W + x;
        mat[idx] = (byte) MAT.UPGRADE;
        hp[idx] = (short) MATERIAL_META[MAT.UPGRADE].hp;
        shade[idx] = (byte) 255;
        flags[idx] = 0;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int ni = (y + d[1]) * WORLD_W + (x + d[0]);
            int nm = mat[ni] & 0xFF;
            if (nm != MAT.AIR && nm != MAT.BORDER && nm != MAT.UPGRADE && nm != MAT.GOLDEN) {
                mat[ni] = (byte) MAT.RARE_CRYSTAL;
                hp[ni] = 8;
                shade[ni] = (byte) 190;
            }
        }
        upgradePixels.add(new UpgradePixel(x, y, idx, kind, label));
    }

    public void markChunkDirty(int cx, int cy) {
        if (cx < 0 || cy < 0 || cx >= CHUNKS_X || cy >= CHUNKS_Y) return;
        int cIdx = cy * CHUNKS_X + cx;
        if (chunkDirty[cIdx] == 0) {
            chunkDirty[cIdx] = 1;
            dirtyChunkList.add(cIdx);
        }
    }

    public void markPixelDirty(int x, int y) {
        markChunkDirty(x >> 7, y >> 7);
    }

    private void markNeighborEdges(int x, int y) {
        if (x > 1) {
            int i = y * WORLD_W + (x - 1);
            if ((mat[i] & 0xFF) != MAT.AIR) flags[i] |= (byte) FLAG_REVEALED_EDGE;
        }
        if (x < WORLD_W - 2) {
            int i = y * WORLD_W + (x + 1);
            if ((mat[i] & 0xFF) != MAT.AIR) flags[i] |= (byte) FLAG_REVEALED_EDGE;
        }
        if (y > 1) {
            int i = (y - 1) * WORLD_W + x;
            if ((mat[i] & 0xFF) != MAT.AIR) flags[i] |= (byte) FLAG_REVEALED_EDGE;
        }
        if (y < WORLD_H - 2) {
            int i = (y + 1) * WORLD_W + x;
            if ((mat[i] & 0xFF) != MAT.AIR) flags[i] |= (byte) FLAG_REVEALED_EDGE;
        }
    }

    public boolean isSolid(double x, double y) {
        if (x < 0 || y < 0 || x >= WORLD_W || y >= WORLD_H) return true;
        return (mat[((int) y) * WORLD_W + ((int) x)] & 0xFF) != MAT.AIR;
    }

    public void revealCircle(double wx, double wy, double radius) {
        int fx0 = Math.max(0, (int) ((wx - radius) / FOG_CELL));
        int fx1 = Math.min(FOG_W - 1, (int) ((wx + radius) / FOG_CELL));
        int fy0 = Math.max(0, (int) ((wy - radius) / FOG_CELL));
        int fy1 = Math.min(FOG_H - 1, (int) ((wy + radius) / FOG_CELL));
        double rr = radius / FOG_CELL + 0.5;
        double r2 = rr * rr;
        double fcx = wx / FOG_CELL;
        double fcy = wy / FOG_CELL;

        boolean changed = false;
        for (int fy = fy0; fy <= fy1; fy++) {
            double dy = fy - fcy;
            int row = fy * FOG_W;
            for (int fx = fx0; fx <= fx1; fx++) {
                double dx = fx - fcx;
                double d2 = dx * dx + dy * dy;
                if (d2 <= r2) {
                    int i = row + fx;
                    int prev = fog[i] & 0xFF;
                    if (prev < 255) {
                        if (prev == 0) exploredCells++;
                        int val = d2 < r2 * 0.65 ? 255 : Math.max(prev, Math.min(255, (int) ((1.0 - d2 / r2) * 520.0)));
                        if (val > prev) {
                            fog[i] = (byte) val;
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) fogDirty = true;
    }

    public int damagePixel(double x, double y, double dmg, int sourceType, double valueBonus, boolean silent) {
        int ix = (int) x;
        int iy = (int) y;
        if (ix < 0 || iy < 0 || ix >= WORLD_W || iy >= WORLD_H) return 0;

        int idx = iy * WORLD_W + ix;
        int m = mat[idx] & 0xFF;
        if (m == MAT.AIR || m == MAT.BORDER || m == MAT.SILVER) return 0;

        int curHp = hp[idx] & 0xFFFF;
        double effDmg = dmg < 1.0 ? (ThreadLocalRandom.current().nextDouble() < dmg ? 1.0 : 0.0) : dmg;
        if (effDmg == 0.0) return 1;

        if (effDmg >= curHp) {
            mat[idx] = (byte) MAT.AIR;
            hp[idx] = 0;
            flags[idx] = 0;
            destroyedCount++;

            int cx = ix >> 7;
            int cy = iy >> 7;
            int cIdx = cy * CHUNKS_X + cx;
            chunkModified[cIdx] = 1;
            markChunkDirty(cx, cy);
            markNeighborEdges(ix, iy);
            if ((ix & 127) <= 1) markChunkDirty(cx - 1, cy);
            if ((ix & 127) >= 126) markChunkDirty(cx + 1, cy);
            if ((iy & 127) <= 1) markChunkDirty(cx, cy - 1);
            if ((iy & 127) >= 126) markChunkDirty(cx, cy + 1);

            if ((destroyedCount & 3) == 0 || m >= MAT.RARE_CRYSTAL) {
                revealCircle(ix, iy, 36);
            }

            MaterialMeta meta = MATERIAL_META[m];
            double baseVal = meta.value * valueBonus;
            int baseXp = meta.xp > 0 ? meta.xp : 1;

            if (m == MAT.UPGRADE) {
                for (UpgradePixel u : upgradePixels) {
                    if (u.idx == idx && !u.collected) {
                        u.collected = true;
                        if (onUpgradePixel != null) onUpgradePixel.onUpgradePixel(u);
                        break;
                    }
                }
            } else if (m == MAT.RELIC) {
                Integer rIdx = relicIndexMap.get(idx);
                if (rIdx != null) {
                    RelicInstance relic = relics.get(rIdx);
                    if (relic != null && !relic.discovered) {
                        relic.revealedPixels++;
                        if (relic.revealedPixels >= Math.max(3, (int) Math.ceil(relic.totalPixels * 0.18))) {
                            relic.discovered = true;
                            if (onRelicDiscovered != null) onRelicDiscovered.onRelicDiscovered(relic);
                        }
                    }
                }
            } else if (m == MAT.GOLDEN && !goldenFound) {
                goldenFound = true;
                if (onGoldenPixel != null) onGoldenPixel.onGoldenPixel(ix, iy);
            }

            if (onPixelDestroyed != null) {
                onPixelDestroyed.onPixelDestroyed(ix, iy, m, baseVal, sourceType, silent, baseXp);
            }
            return 2;
        } else {
            double frac = effDmg % 1.0;
            int intDmg = (int) Math.floor(effDmg + (ThreadLocalRandom.current().nextDouble() < frac ? 1.0 : 0.0));
            if (intDmg >= curHp) {
                return damagePixel(x, y, curHp, sourceType, valueBonus, silent);
            }
            int newHp = curHp - intDmg;
            if (newHp != curHp) {
                hp[idx] = (short) newHp;
                flags[idx] |= (byte) FLAG_DAMAGED;
                markPixelDirty(ix, iy);
            }
            return 1;
        }
    }

    public int damageCircle(double cx, double cy, double radius, double dmg, int sourceType, double valueBonus, boolean silent) {
        int r = (int) Math.ceil(radius);
        double r2 = radius * radius;
        int x0 = Math.max(8, (int) (cx - r));
        int x1 = Math.min(WORLD_W - 9, (int) (cx + r));
        int y0 = Math.max(8, (int) (cy - r));
        int y1 = Math.min(WORLD_H - 9, (int) (cy + r));

        int destroyed = 0;
        for (int y = y0; y <= y1; y++) {
            double dy = y - cy;
            double dy2 = dy * dy;
            for (int x = x0; x <= x1; x++) {
                double dx = x - cx;
                double d2 = dx * dx + dy2;
                if (d2 <= r2) {
                    double falloff = 1.0 - (Math.sqrt(d2) / (radius + 0.5)) * 0.35;
                    if (damagePixel(x, y, dmg * falloff, sourceType, valueBonus, silent || destroyed > 8) == 2) {
                        destroyed++;
                    }
                }
            }
        }
        revealCircle(cx, cy, radius + 34);
        return destroyed;
    }

    public void applyPoison(double x, double y, double duration) {
        int ix = (int) x;
        int iy = (int) y;
        if (ix < 8 || iy < 8 || ix >= WORLD_W - 8 || iy >= WORLD_H - 8) return;
        if (poisonCount >= maxPoison || poisonCount >= poisonIdx.length) return;
        int idx = iy * WORLD_W + ix;
        int m = mat[idx] & 0xFF;
        if (m == MAT.AIR || m == MAT.BORDER || m == MAT.SILVER) return;
        if ((flags[idx] & FLAG_POISONED) != 0) return;

        flags[idx] |= (byte) FLAG_POISONED;
        poisonIdx[poisonCount] = idx;
        poisonLife[poisonCount] = (float) duration;
        poisonCount++;
        markPixelDirty(ix, iy);
    }

    public int updatePoison(double dt, double valueBonus) {
        if (poisonCount == 0) return 0;
        poisonTickAccum += dt;
        if (poisonTickAccum < 0.08) return 0;
        double step = poisonTickAccum;
        poisonTickAccum = 0;

        int destroyed = 0;
        double dmg = poisonDamage * step;
        int spreadRad = poisonSpreadRadius;
        int maxP = Math.min(maxPoison, poisonIdx.length);
        int budget = Math.min(poisonCount, 1200);
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        int i = 0;
        int processed = 0;
        while (i < poisonCount && processed < budget) {
            int idx = poisonIdx[i];
            int m = mat[idx] & 0xFF;
            if (m == MAT.AIR || m == MAT.BORDER || m == MAT.SILVER) {
                removePoisonAt(i);
                continue;
            }

            int x = idx % WORLD_W;
            int y = idx / WORLD_W;
            float life = (float) (poisonLife[i] - step);

            if (poisonCount < maxP && rng.nextDouble() < 0.22) {
                int dx = rng.nextInt(spreadRad * 2 + 1) - spreadRad;
                int dy = rng.nextInt(spreadRad * 2 + 1) - spreadRad;
                if (dx != 0 || dy != 0) {
                    applyPoison(x + dx, y + dy, poisonDuration * 0.85);
                }
            }

            int res = damagePixel(x, y, dmg, 3, valueBonus, true);
            if (res == 2) {
                destroyed++;
                removePoisonAt(i);
                continue;
            }

            if (life <= 0) {
                flags[idx] &= (byte) ~FLAG_POISONED;
                markPixelDirty(x, y);
                removePoisonAt(i);
                continue;
            }

            poisonLife[i] = life;
            i++;
            processed++;
        }
        return destroyed;
    }

    private void removePoisonAt(int i) {
        int last = poisonCount - 1;
        poisonIdx[i] = poisonIdx[last];
        poisonLife[i] = poisonLife[last];
        poisonCount = last;
    }

    public ChunkRGBAOut buildChunkRGBA(int cIdx) {
        int cx = cIdx % CHUNKS_X;
        int cy = cIdx / CHUNKS_X;
        int x0 = cx * CHUNK_SIZE;
        int y0 = cy * CHUNK_SIZE;

        byte[] rgba = chunkRGBA;
        int out = 0;
        for (int ly = 0; ly < CHUNK_SIZE; ly++) {
            int rowOffset = (y0 + ly) * WORLD_W + x0;
            for (int lx = 0; lx < CHUNK_SIZE; lx++) {
                int idx = rowOffset + lx;
                int m = mat[idx] & 0xFF;
                if (m == MAT.AIR) {
                    rgba[out] = 0;
                    rgba[out + 1] = 0;
                    rgba[out + 2] = 0;
                    rgba[out + 3] = 0;
                    out += 4;
                    continue;
                }

                int fl = flags[idx] & 0xFF;
                int wx = x0 + lx;
                int wy = y0 + ly;
                boolean exposed = (fl & FLAG_REVEALED_EDGE) != 0;

                if (!exposed && m != MAT.BORDER && m != MAT.UPGRADE && m != MAT.GOLDEN) {
                    boolean nearEdge =
                        (wx > 0 && (flags[idx - 1] & FLAG_REVEALED_EDGE) != 0) ||
                        (wx < WORLD_W - 1 && (flags[idx + 1] & FLAG_REVEALED_EDGE) != 0) ||
                        (wy > 0 && (flags[idx - WORLD_W] & FLAG_REVEALED_EDGE) != 0) ||
                        (wy < WORLD_H - 1 && (flags[idx + WORLD_W] & FLAG_REVEALED_EDGE) != 0);
                    if (nearEdge) {
                        rgba[out] = 14;
                        rgba[out + 1] = 22;
                        rgba[out + 2] = 25;
                        rgba[out + 3] = (byte) 255;
                    } else {
                        rgba[out] = 4;
                        rgba[out + 1] = 10;
                        rgba[out + 2] = 12;
                        rgba[out + 3] = (byte) 255;
                    }
                    out += 4;
                    continue;
                }

                int r, g, b, a = 255;

                if ((fl & FLAG_SPECIAL_COLOR) != 0) {
                    int[] pal = RELIC_PALETTE[(shade[idx] & 0xFF) & 15];
                    r = pal[0];
                    g = pal[1];
                    b = pal[2];
                } else {
                    int[] base = MAT_COLORS[m];
                    double s = (shade[idx] & 0xFF) / 128.0;
                    r = Math.min(255, (int) (base[0] * s));
                    g = Math.min(255, (int) (base[1] * s));
                    b = Math.min(255, (int) (base[2] * s));
                }

                if ((fl & FLAG_POISONED) != 0) {
                    r = (int) (r * 0.3 + 22);
                    g = Math.min(255, (int) (g * 0.38 + 185));
                    b = (int) (b * 0.3 + 42);
                    a = 240;
                } else if ((fl & FLAG_DAMAGED) != 0) {
                    int curHp = hp[idx] & 0xFFFF;
                    int maxHp = Math.max(1, MATERIAL_META[m].hp);
                    double ratio = Math.max(0.28, (double) curHp / maxHp);
                    r = (int) (r * (0.48 + ratio * 0.52));
                    g = (int) (g * (0.48 + ratio * 0.52));
                    b = (int) (b * (0.48 + ratio * 0.52));
                    a = 250;
                }

                if (m == MAT.UPGRADE) {
                    r = 188; g = 56; b = 224; a = 255;
                } else if (m == MAT.GOLDEN) {
                    r = 236; g = 198; b = 38; a = 255;
                }

                rgba[out] = (byte) r;
                rgba[out + 1] = (byte) g;
                rgba[out + 2] = (byte) b;
                rgba[out + 3] = (byte) a;
                out += 4;
            }
        }
        return new ChunkRGBAOut(cx, cy, rgba);
    }

    /** Direct ARGB int array filler for BufferedImage.TYPE_INT_ARGB rendering. */
    public void fillChunkARGB(int cIdx, int[] argb) {
        buildChunkRGBA(cIdx);
        byte[] rgba = chunkRGBA;
        int total = CHUNK_SIZE * CHUNK_SIZE;
        for (int i = 0, o = 0; i < total; i++, o += 4) {
            int r = rgba[o] & 0xFF;
            int g = rgba[o + 1] & 0xFF;
            int b = rgba[o + 2] & 0xFF;
            int a = rgba[o + 3] & 0xFF;
            argb[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
    }

    public double getExplorePercent() {
        return (exploredCells / (double) (FOG_W * FOG_H)) * 100.0;
    }

    public double getDestroyedPercent() {
        return totalMineable > 0 ? (destroyedCount / (double) totalMineable) * 100.0 : 0.0;
    }

    public List<ModifiedChunk> exportModifiedChunks() {
        List<ModifiedChunk> chunks = new ArrayList<>();
        for (int cIdx = 0; cIdx < TOTAL_CHUNKS; cIdx++) {
            if (chunkModified[cIdx] == 0) continue;
            int cx = cIdx % CHUNKS_X;
            int cy = cIdx / CHUNKS_X;
            int x0 = cx * CHUNK_SIZE;
            int y0 = cy * CHUNK_SIZE;
            byte[] bitset = new byte[(CHUNK_SIZE * CHUNK_SIZE) >> 3]; // 2048 bytes
            int bit = 0;
            for (int ly = 0; ly < CHUNK_SIZE; ly++) {
                int row = (y0 + ly) * WORLD_W + x0;
                for (int lx = 0; lx < CHUNK_SIZE; lx++) {
                    if ((mat[row + lx] & 0xFF) == MAT.AIR) {
                        bitset[bit >> 3] |= (byte) (1 << (bit & 7));
                    }
                    bit++;
                }
            }
            chunks.add(new ModifiedChunk(cIdx, bitset));
        }
        return chunks;
    }

    public void applyModifiedChunks(List<ModifiedChunk> chunks, byte[] fogData) {
        if (chunks != null) {
            int restoredDestroyed = 0;
            for (ModifiedChunk mc : chunks) {
                int cIdx = mc.cIdx;
                byte[] bitset = mc.bitset;
                int cx = cIdx % CHUNKS_X;
                int cy = cIdx / CHUNKS_X;
                int x0 = cx * CHUNK_SIZE;
                int y0 = cy * CHUNK_SIZE;
                int bit = 0;
                for (int ly = 0; ly < CHUNK_SIZE; ly++) {
                    int row = (y0 + ly) * WORLD_W + x0;
                    for (int lx = 0; lx < CHUNK_SIZE; lx++) {
                        int isAir = ((bitset[bit >> 3] & 0xFF) >> (bit & 7)) & 1;
                        if (isAir != 0) {
                            int idx = row + lx;
                            int m = mat[idx] & 0xFF;
                            if (m != MAT.AIR && m != MAT.BORDER) {
                                mat[idx] = (byte) MAT.AIR;
                                hp[idx] = 0;
                                flags[idx] = 0;
                                restoredDestroyed++;
                            }
                        }
                        bit++;
                    }
                }
                chunkModified[cIdx] = 1;
                markChunkDirty(cx, cy);
            }
            this.destroyedCount = restoredDestroyed;
        }

        if (fogData != null && fogData.length == this.fog.length) {
            System.arraycopy(fogData, 0, this.fog, 0, fogData.length);
            int exp = 0;
            for (byte b : this.fog) {
                if ((b & 0xFF) > 0) exp++;
            }
            this.exploredCells = exp;
            this.fogDirty = true;
        }
    }
}

package com.pixellith;

import java.util.ArrayList;
import java.util.List;

/**
 * 28 handcrafted pixel-art relics + 8 high-definition silver mystery statues.
 * 1:1 port of src/relics.js.
 */
public final class Relics {
    private Relics() {}

    public static final class SpriteData {
        public final int w;
        public final int h;
        public final List<int[]> pixels; // [x, y, val]

        public SpriteData(int w, int h, List<int[]> pixels) {
            this.w = w;
            this.h = h;
            this.pixels = pixels;
        }
    }

    public static final class RelicTemplate {
        public final String id;
        public final String name;
        public final String lore;
        public final int reward;
        public final double minR;
        public final double maxR;
        public final SpriteData sprite;

        public RelicTemplate(String id, String name, String lore, int reward, double minR, double maxR, SpriteData sprite) {
            this.id = id;
            this.name = name;
            this.lore = lore;
            this.reward = reward;
            this.minR = minR;
            this.maxR = maxR;
            this.sprite = sprite;
        }
    }

    public static final class SilverStatueTemplate {
        public final String id;
        public final String name;
        public final double minR;
        public final double maxR;
        public final SpriteData sprite;

        public SilverStatueTemplate(String id, String name, double minR, double maxR, SpriteData sprite) {
            this.id = id;
            this.name = name;
            this.minR = minR;
            this.maxR = maxR;
            this.sprite = sprite;
        }
    }

    private static int charToPal(char ch) {
        if (ch >= '0' && ch <= '9') return ch - '0';
        if (ch >= 'a' && ch <= 'f') return 10 + (ch - 'a');
        return 0;
    }

    private static SpriteData makeSprite(String... rows) {
        int h = rows.length;
        int w = rows[0].length();
        List<int[]> pixels = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            String row = rows[y];
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                if (ch != '.' && ch != ' ') {
                    pixels.add(new int[] {x, y, charToPal(ch)});
                }
            }
        }
        return new SpriteData(w, h, pixels);
    }

    private static final List<RelicTemplate> TEMPLATES = List.of(
        new RelicTemplate(
            "compass", "Ancient Compass Rose",
            "Its iron needle still trembles toward something buried deep.",
            250, 0.08, 0.35,
            makeSprite(
                ".....5.....",
                "....5a5....",
                "...e111e...",
                "..e13331e..",
                ".513f5f315.",
                "5a135a531a5",
                ".513f5f315.",
                "..e13331e..",
                "...e111e...",
                "....5a5....",
                ".....5....."
            )
        ),
        new RelicTemplate(
            "ammonite", "Fossilized Ammonite",
            "A spiraled ocean shell sealed inside stone millennia ago.",
            300, 0.08, 0.38,
            makeSprite(
                "...01110...",
                "..0122210..",
                ".012011210.",
                "01202221210",
                "01202011210",
                "01202021210",
                "01202222210",
                ".012000120.",
                "..0122210..",
                "...01110..."
            )
        ),
        new RelicTemplate(
            "crown", "Sunken Crown",
            "Forged for a sovereign who ruled before the great burying.",
            600, 0.14, 0.45,
            makeSprite(
                "3...3f3...3",
                "33..3a3..33",
                "343.373.343",
                "34333433343",
                "35443f34453",
                "34444444443",
                "43f33733f34",
                "44444444444"
            )
        ),
        new RelicTemplate(
            "key", "Cryptic Key",
            "No lock remains, yet the teeth still catch the light.",
            420, 0.10, 0.42,
            makeSprite(
                "..333..",
                ".3f.f3.",
                ".3.5.3.",
                ".3f.f3.",
                "..343..",
                "...4...",
                "...433.",
                "...4...",
                "...4333",
                "...4...",
                "...43.."
            )
        ),
        new RelicTemplate(
            "crystal_heart", "Crystal Heart",
            "It hums softly when struck by wandering spheres.",
            750, 0.16, 0.50,
            makeSprite(
                "..77...77..",
                ".7aa7.7777.",
                "7a777777777",
                "77777777777",
                "77777777777",
                ".777777777.",
                "..7777777..",
                "...77777...",
                "....777....",
                ".....7....."
            )
        ),
        new RelicTemplate(
            "gear", "Clockwork Gear",
            "Part of a colossal subterranean engine lost to time.",
            500, 0.12, 0.46,
            makeSprite(
                "....ccc....",
                ".cc.cbc.cc.",
                ".ccccbcccc.",
                "..ccbbbcc..",
                "ccbbeeebbcc",
                "ccbbeaeebcc",
                "ccbbeeebbcc",
                "..ccbbbcc..",
                ".ccccbcccc.",
                ".cc.cbc.cc.",
                "....ccc...."
            )
        ),
        new RelicTemplate(
            "helmet", "Lost Explorer Helm",
            "The visor reflects an unbroken horizon of stone.",
            900, 0.22, 0.58,
            makeSprite(
                "..0000000..",
                ".0aaaaaa00.",
                "0a666665aa0",
                "06655a56660",
                "06656666660",
                "06666666660",
                "00666666600",
                ".0ccbbbbc0.",
                ".0c33333c0.",
                "..0ccccc0.."
            )
        ),
        new RelicTemplate(
            "chalice", "Gilded Chalice (Decoy)",
            "Bright gold, yes—but not the singular pixel you seek.",
            1100, 0.25, 0.65,
            makeSprite(
                "3f333333f3",
                "34f3333f43",
                ".34333343.",
                "..343343..",
                "...3443...",
                "....44....",
                "....44....",
                "...3443...",
                "..3f44f3..",
                ".44444444."
            )
        ),
        new RelicTemplate(
            "monolith", "Runic Monolith",
            "Seven glowing glyphs carved along a basalt pillar.",
            850, 0.20, 0.60,
            makeSprite(
                "..eee..",
                ".e555e.",
                ".e5e5e.",
                ".eeeee.",
                ".e8e8e.",
                ".e888e.",
                ".eeeee.",
                ".e9e9e.",
                ".e999e.",
                ".eeeee.",
                "eecccee"
            )
        ),
        new RelicTemplate(
            "anchor", "Iron Anchor",
            "How did a ship’s anchor sink into solid bedrock?",
            580, 0.14, 0.50,
            makeSprite(
                "....ccc....",
                "....c.c....",
                "...ccccc...",
                "....cbc....",
                ".cc.cbc.cc.",
                "....cbc....",
                "c...cbc...c",
                "cc..cbc..cc",
                ".cc.cbc.cc.",
                "..ccccccc..",
                "...bbbbb..."
            )
        ),
        new RelicTemplate(
            "beetle", "Emerald Scarab",
            "Carved from translucent jade with golden wing seams.",
            950, 0.26, 0.66,
            makeSprite(
                "..3...3..",
                "...888...",
                ".838a838.",
                "888383888",
                ".8838388.",
                "888383888",
                ".8838388.",
                "..83f38..",
                "...3.3..."
            )
        ),
        new RelicTemplate(
            "eye", "Forgotten Eye",
            "A stone iris that seems to watch your progress.",
            1300, 0.30, 0.72,
            makeSprite(
                "...eeeee...",
                ".ee00000ee.",
                "e000666000e",
                "e0065a5600e",
                "e0065e5600e",
                "e000666000e",
                ".ee00000ee.",
                "...eeeee..."
            )
        ),
        new RelicTemplate(
            "pyramid", "Sun Pyramid",
            "A tiny monument crowned with an eternal capstone.",
            1400, 0.30, 0.75,
            makeSprite(
                ".....f.....",
                "....3f3....",
                "...11111...",
                "..1221221..",
                ".121222121.",
                "12221112221",
                "11222222211",
                "22222222222"
            )
        ),
        new RelicTemplate(
            "meteor", "Starlight Meteor",
            "Fell into the world before the outer obsidian hardened.",
            1800, 0.40, 0.84,
            makeSprite(
                "....d..a..",
                "...dd55...",
                "..d559a5..",
                ".e59aa95e.",
                "e595aa955e",
                "ee599995ee",
                ".ee5555ee.",
                "..eeeeee.."
            )
        ),
        new RelicTemplate(
            "hourglass", "Eternal Hourglass",
            "The sand inside stopped moving ages ago.",
            1200, 0.28, 0.70,
            makeSprite(
                "333333333",
                ".4ccccc4.",
                ".4a111a4.",
                "..4a1a4..",
                "...434...",
                "...434...",
                "..4c3c4..",
                ".4c333c4.",
                ".4333334.",
                "333333333"
            )
        ),
        new RelicTemplate(
            "lantern", "Subterranean Lantern",
            "Still warm to the touch after countless silent years.",
            700, 0.16, 0.54,
            makeSprite(
                "...bbb...",
                "..b...b..",
                ".ccccccc.",
                "..cfffc..",
                ".cfaafc..",
                ".cfaa3c..",
                ".cf333c..",
                "..ccccc..",
                ".bbbbbbb."
            )
        ),
        new RelicTemplate(
            "feather", "Phoenix Feather",
            "Crystallized flame suspended inside cool mineral strata.",
            1500, 0.34, 0.76,
            makeSprite(
                "......dd.",
                ".....dffd",
                "....d7afd",
                "...d7fa7.",
                "..d77f7..",
                "..d7f7...",
                ".d7f7....",
                ".df7.....",
                "3f.......",
                "3........"
            )
        ),
        new RelicTemplate(
            "ring", "Orbiting Signet",
            "A band of star-steel inlaid with amethyst.",
            1050, 0.25, 0.68,
            makeSprite(
                "...999...",
                "..9aaa9..",
                "..99999..",
                ".cc3f3cc.",
                "cc.....cc",
                "c.......c",
                "cc.....cc",
                ".ccccccc.",
                "..bbbbb.."
            )
        ),
        new RelicTemplate(
            "cube", "Hyper Cube",
            "Its inner angles fold cleanly into another dimension.",
            2200, 0.45, 0.88,
            makeSprite(
                ".555555555.",
                "5e...5...e5",
                "5.e.5a5.e.5",
                "5..e5a5e..5",
                "5555aaa5555",
                "5..e5a5e..5",
                "5.e.5a5.e.5",
                "5e...5...e5",
                ".555555555."
            )
        ),
        new RelicTemplate(
            "spiral", "Astral Spiral",
            "Marks the confluence of ancient mining ley-lines.",
            1650, 0.38, 0.80,
            makeSprite(
                "..999999..",
                ".9......9.",
                "9..5555..9",
                "9.5....5.9",
                "9.5.aa.5.9",
                "9.5.a..5.9",
                "9.555555.9",
                ".99999999."
            )
        ),
        new RelicTemplate(
            "sword", "Shattered Blade",
            "Only the hilt and half the steel survived the ages.",
            1250, 0.28, 0.72,
            makeSprite(
                "....a....",
                "...aca...",
                "...aca...",
                "...aca...",
                "...cbc...",
                ".3334333.",
                "...434...",
                "....4....",
                "...3f3..."
            )
        ),
        new RelicTemplate(
            "totem", "Stone Totem",
            "Carved guardian of the deep amethyst veins.",
            1750, 0.40, 0.82,
            makeSprite(
                "..21112..",
                ".2151512.",
                ".2111112.",
                "211222112",
                ".211a112.",
                ".2122212.",
                ".2181812.",
                "..21112..",
                ".2222222."
            )
        ),
        new RelicTemplate(
            "comet", "Frozen Comet",
            "Pure ice and cobalt dust locked inside volcanic stone.",
            2000, 0.42, 0.86,
            makeSprite(
                "5......aaa",
                ".55...aa5a",
                "..55.a55aa",
                "...5555a5.",
                "..555555..",
                ".e55555...",
                "..eeee...."
            )
        ),
        new RelicTemplate(
            "tablet", "Obsidian Tablet",
            "Etched warning: \"Seek the single bright speck at the edge of patience.\"",
            2400, 0.48, 0.90,
            makeSprite(
                ".eeeeeee.",
                "e3e333e3e",
                "eeeeeeeee",
                "e55e5e55e",
                "eeeeeeeee",
                "e333e333e",
                "eeeeeeeee",
                "e9e999e9e",
                ".eeeeeee."
            )
        ),
        new RelicTemplate(
            "mushroom", "Luminous Sporecap",
            "Glows faintly without sun, air, or soil.",
            650, 0.14, 0.48,
            makeSprite(
                "..88888..",
                ".8a888a8.",
                "8888a8888",
                "88a8888a8",
                ".8888888.",
                "...000...",
                "...010...",
                "...010...",
                "..00100.."
            )
        ),
        new RelicTemplate(
            "diamond", "Imperial Prism",
            "Refracts every stray spark into seven hues.",
            2600, 0.50, 0.90,
            makeSprite(
                "....a....",
                "...5a5...",
                "..5aaa5..",
                ".5a5a5a5.",
                "5a5aaa5a5",
                ".5a5a5a5.",
                "..5aaa5..",
                "...5a5...",
                "....a...."
            )
        ),
        new RelicTemplate(
            "bell", "Resonance Bell",
            "If rung in the right cavern, echoes travel for miles.",
            1900, 0.42, 0.85,
            makeSprite(
                "....3....",
                "...3f3...",
                "..34443..",
                "..34f43..",
                ".344f443.",
                ".3444443.",
                "344444443",
                "3333f3333",
                "....4...."
            )
        ),
        new RelicTemplate(
            "seal", "Seal of Pixellith",
            "The final emblem of the ancients who hid the Golden Pixel.",
            3500, 0.58, 0.92,
            makeSprite(
                "...33333...",
                "..3fffff3..",
                ".3f55555f3.",
                "3f5e3a3e5f3",
                "3f53aaa35f3",
                "3f5e3a3e5f3",
                ".3f55555f3.",
                "..3fffff3..",
                "...33333..."
            )
        )
    );

    public static List<RelicTemplate> getRelicTemplates() {
        return TEMPLATES;
    }

    public static final int RELIC_COUNT = TEMPLATES.size(); // 28

    private interface StatuePainter {
        void paint(StatueCanvas c);
    }

    private static final class StatueCanvas {
        final int w;
        final int h;
        final int[] grid;

        StatueCanvas(int w, int h) {
            this.w = w;
            this.h = h;
            this.grid = new int[w * h];
        }

        void set(double x, double y, int v) {
            int ix = (int) Math.round(x);
            int iy = (int) Math.round(y);
            if (ix >= 0 && iy >= 0 && ix < w && iy < h) {
                int idx = iy * w + ix;
                if (v > grid[idx]) grid[idx] = v;
            }
        }

        void disc(double cx, double cy, double r, int v) {
            double r2 = r * r;
            int ceilR = (int) Math.ceil(r);
            for (int dy = -ceilR; dy <= ceilR; dy++) {
                for (int dx = -ceilR; dx <= ceilR; dx++) {
                    if (dx * dx + dy * dy <= r2) set(cx + dx, cy + dy, v);
                }
            }
        }

        void line(double x0, double y0, double x1, double y1, double r, int v) {
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 1.5));
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                disc(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, r, v);
            }
        }

        void figure(double cx, double cy, double ang, double scale) {
            double c = Math.cos(ang), s = Math.sin(ang);
            double hx = cx + (0 * c - (-6) * s) * scale;
            double hy = cy + (0 * s + (-6) * c) * scale;
            disc(hx, hy, 1.5 * scale, 4);

            double tx = cx + (0 * c - 2 * s) * scale;
            double ty = cy + (0 * s + 2 * c) * scale;
            line(hx, hy, tx, ty, 1.1 * scale, 4);

            double alx = cx + ((-5) * c - (-3) * s) * scale;
            double aly = cy + ((-5) * s + (-3) * c) * scale;
            double arx = cx + (5 * c - (-3) * s) * scale;
            double ary = cy + (5 * s + (-3) * c) * scale;
            double ax0 = cx + (0 * c - (-3) * s) * scale;
            double ay0 = cy + (0 * s + (-3) * c) * scale;
            line(ax0, ay0, alx, aly, 0.8 * scale, 4);
            line(ax0, ay0, arx, ary, 0.8 * scale, 4);

            double llx = cx + ((-4) * c - 8 * s) * scale;
            double lly = cy + ((-4) * s + 8 * c) * scale;
            double lrx = cx + (4 * c - 8 * s) * scale;
            double lry = cy + (4 * s + 8 * c) * scale;
            line(tx, ty, llx, lly, 0.9 * scale, 4);
            line(tx, ty, lrx, lry, 0.9 * scale, 4);
        }
    }

    private static SpriteData buildStatue(int w, int h, StatuePainter painter) {
        StatueCanvas c = new StatueCanvas(w, h);
        painter.paint(c);
        int[] grid = c.grid;
        int[] out = grid.clone();
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                int i = y * w + x;
                if (grid[i] == 0) continue;
                if (grid[i - 1] == 0 || grid[i + 1] == 0 || grid[i - w] == 0 || grid[i + w] == 0) {
                    out[i] = 4;
                }
            }
        }
        List<int[]> pixels = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = out[y * w + x];
                if (v > 0) pixels.add(new int[] {x, y, v});
            }
        }
        return new SpriteData(w, h, pixels);
    }

    private static final List<SilverStatueTemplate> SILVER_STATUES = List.of(
        new SilverStatueTemplate(
            "leviathan_maw", "Abyssal Maw & Falling Souls", 0.042, 0.078,
            buildStatue(96, 76, c -> {
                for (int x = 6; x < c.w - 6; x++) {
                    double nx = (x - c.w * 0.5) / (c.w * 0.42);
                    double topY = 46 + Math.pow(Math.abs(nx), 1.4) * -14 + Math.cos(nx * 2.2) * 8;
                    for (int y = (int) Math.round(topY); y < c.h - 4; y++) {
                        c.set(x, y, y > c.h - 8 ? 3 : 1);
                    }
                    if (x % 4 == 0 && Math.abs(nx) < 0.88) {
                        c.line(x, topY, x + (nx < 0 ? 1 : -1), topY - 4, 0.7, 4);
                    }
                }
                c.disc(62, 62, 6, 4);
                c.disc(62, 62, 4, 1);
                c.disc(62, 62, 1.3, 4);
                c.figure(42, 10, 0.5, 1.0);
                c.figure(48, 22, -0.4, 1.0);
                c.figure(44, 34, 0.2, 1.0);
            })
        ),
        new SilverStatueTemplate(
            "winged_seraph", "Colossal Winged Seraph", 0.11, 0.26,
            buildStatue(86, 72, c -> {
                int cx = c.w >> 1;
                c.disc(cx, 13, 8, 4);
                c.disc(cx, 13, 6, 1);
                c.disc(cx, 15, 4, 3);
                c.line(cx, 19, cx, 64, 5, 2);
                c.line(cx - 8, 65, cx + 8, 65, 2, 3);
                for (int f = 0; f < 6; f++) {
                    c.line(cx - 5, 24 + f * 3, 6 + f * 3, 10 + f * 7, 1.6, 3);
                    c.line(cx + 5, 24 + f * 3, c.w - 6 - f * 3, 10 + f * 7, 1.6, 3);
                }
            })
        ),
        new SilverStatueTemplate(
            "horned_titan", "Ancient Horned Titan", 0.17, 0.36,
            buildStatue(74, 76, c -> {
                int cx = c.w >> 1;
                c.line(cx - 10, 22, 10, 6, 2.5, 3);
                c.line(cx + 10, 22, c.w - 10, 6, 2.5, 3);
                c.disc(cx, 28, 13, 2);
                c.line(cx - 24, 58, cx + 24, 58, 9, 2);
                c.line(cx, 40, cx, 68, 12, 1);
                c.line(cx - 8, 27, cx - 3, 28, 1.2, 4);
                c.line(cx + 3, 28, cx + 8, 27, 1.2, 4);
            })
        ),
        new SilverStatueTemplate(
            "astral_arch", "Twin Astral Pillars", 0.24, 0.48,
            buildStatue(70, 78, c -> {
                c.line(16, 16, 16, c.h - 6, 4.5, 2);
                c.line(c.w - 16, 16, c.w - 16, c.h - 6, 4.5, 2);
                c.line(8, c.h - 6, c.w - 8, c.h - 6, 3, 3);
                c.disc(c.w >> 1, 20, 18, 3);
                c.disc(c.w >> 1, 24, 14, 0);
                c.disc(c.w >> 1, 14, 3, 4);
            })
        ),
        new SilverStatueTemplate(
            "dragon_skull", "Abyssal Dragon Skull", 0.33, 0.58,
            buildStatue(82, 60, c -> {
                c.disc(26, 28, 14, 2);
                c.line(26, 26, 72, 34, 6, 2);
                c.line(18, 16, 6, 6, 2.2, 3);
                c.line(22, 14, 14, 4, 1.8, 3);
                c.disc(30, 26, 4.5, 0);
                c.line(34, 42, 68, 44, 2.5, 2);
                for (int x = 40; x <= 68; x += 5) {
                    c.line(x, 38, x + 1, 42, 0.8, 4);
                }
            })
        ),
        new SilverStatueTemplate(
            "cathedral_spire", "Sunken Cathedral Spire", 0.44, 0.72,
            buildStatue(64, 84, c -> {
                int cx = c.w >> 1;
                c.line(cx, 6, cx - 20, c.h - 6, 3, 2);
                c.line(cx, 6, cx + 20, c.h - 6, 3, 2);
                c.line(cx, 6, cx, c.h - 6, 5, 1);
                c.line(10, c.h - 6, c.w - 10, c.h - 6, 3, 3);
                c.disc(cx, 44, 8, 4);
                c.disc(cx, 44, 5.5, 0);
            })
        ),
        new SilverStatueTemplate(
            "deep_oracle", "Oracle of the Deep", 0.55, 0.84,
            buildStatue(66, 74, c -> {
                int cx = c.w >> 1;
                c.disc(cx, 18, 9, 2);
                c.disc(cx, 19, 5, 0);
                c.disc(cx - 2, 18, 1, 4);
                c.disc(cx + 2, 18, 1, 4);
                c.line(cx, 28, cx - 16, c.h - 6, 5, 1);
                c.line(cx, 28, cx + 16, c.h - 6, 5, 1);
                c.line(cx, 28, cx, c.h - 6, 8, 1);
                c.disc(cx, 38, 4, 4);
            })
        ),
        new SilverStatueTemplate(
            "compass_monolith", "Celestial Compass Monolith", 0.66, 0.90,
            buildStatue(76, 76, c -> {
                int cx = c.w >> 1;
                int cy = c.h >> 1;
                c.disc(cx, cy, 22, 2);
                c.disc(cx, cy, 17, 0);
                c.disc(cx, cy, 6, 3);
                c.line(cx, 4, cx, c.h - 4, 1.5, 3);
                c.line(4, cy, c.w - 4, cy, 1.5, 3);
                c.line(12, 12, c.w - 12, c.h - 12, 1.1, 3);
                c.line(c.w - 12, 12, 12, c.h - 12, 1.1, 3);
            })
        )
    );

    public static List<SilverStatueTemplate> getSilverStatues() {
        return SILVER_STATUES;
    }
}

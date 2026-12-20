package com.pixellith;

/**
 * Deterministic seeded PRNG (Mulberry32) and fast 2D value/FBM noise.
 * 1:1 port of src/rng.js.
 */
public final class Rng {
    private Rng() {}

    public static int hashSeed(long input) {
        int v = (int) input;
        return v != 0 ? v : 133742069;
    }

    public static int hashSeed(String input) {
        if (input == null) {
            return hashSeed("PIXELLITH");
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            trimmed = "PIXELLITH";
        }
        // Check if numeric string passed (matching main.js when seedInput has numbers or text)
        int h = (int) 2166136261L;
        for (int i = 0; i < trimmed.length(); i++) {
            h ^= trimmed.charAt(i);
            h *= 16777619;
        }
        return h != 0 ? h : 133742069;
    }

    public static final class Mulberry32 {
        private int a;

        public Mulberry32(int seed) {
            this.a = seed;
        }

        public double next() {
            a = a + 0x6d2b79f5;
            int t = (a ^ (a >>> 15)) * (1 | a);
            t = (t + ((t ^ (t >>> 7)) * (61 | t))) ^ t;
            return ((t ^ (t >>> 14)) & 0xFFFFFFFFL) / 4294967296.0;
        }
    }

    public static double hash2D(int ix, int iy, int seed) {
        int h = ix * 374761393 + iy * 668265263 + seed * 1442695041;
        h = h ^ (h >>> 13);
        h = h * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFFFFL) / 4294967296.0;
    }

    public static double valueNoise2D(double x, double y, int seed) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        double fx = x - ix;
        double fy = y - iy;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uy = fy * fy * (3.0 - 2.0 * fy);

        double a = hash2D(ix, iy, seed);
        double b = hash2D(ix + 1, iy, seed);
        double c = hash2D(ix, iy + 1, seed);
        double d = hash2D(ix + 1, iy + 1, seed);

        return a + (b - a) * ux + (c - a) * uy + (a - b - c + d) * ux * uy;
    }

    public static double fbm2D(double x, double y, int seed, int octaves) {
        double value = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            value += amp * valueNoise2D(x * freq, y * freq, seed + i * 1013);
            norm += amp;
            amp *= 0.5;
            freq *= 2.02;
        }
        return value / norm;
    }

    public static String formatSeed(int seed) {
        String s = Long.toString(Integer.toUnsignedLong(seed), 36).toUpperCase();
        if (s.length() >= 7) return s;
        return "0".repeat(7 - s.length()) + s;
    }
}

package com.pixellith;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Zero-GC pooled particle, shockwave ring, and laser beam systems.
 * 1:1 port of src/particles.js.
 */
public final class ParticlePool {
    public final int maxParticles;
    public final float[] px;
    public final float[] py;
    public final float[] pvx;
    public final float[] pvy;
    public final float[] plife;
    public final float[] pmax;
    public final float[] psize;
    public final byte[] pr;
    public final byte[] pg;
    public final byte[] pb;
    public int pCount = 0;

    public final int maxRings;
    public final float[] rx;
    public final float[] ry;
    public final float[] rr;
    public final float[] rmaxR;
    public final float[] rlife;
    public final float[] rmaxL;
    public final byte[] rcr;
    public final byte[] rcg;
    public final byte[] rcb;
    public int rCount = 0;

    public final int maxBeams;
    public final float[] bx0;
    public final float[] by0;
    public final float[] bx1;
    public final float[] by1;
    public final float[] bw;
    public final float[] blife;
    public final float[] bmaxL;
    public final byte[] bcr;
    public final byte[] bcg;
    public final byte[] bcb;
    public int bCount = 0;

    public double shake = 0;

    public ParticlePool() {
        this(4096, 256, 256);
    }

    public ParticlePool(int maxParticles, int maxRings, int maxBeams) {
        this.maxParticles = maxParticles;
        this.px = new float[maxParticles];
        this.py = new float[maxParticles];
        this.pvx = new float[maxParticles];
        this.pvy = new float[maxParticles];
        this.plife = new float[maxParticles];
        this.pmax = new float[maxParticles];
        this.psize = new float[maxParticles];
        this.pr = new byte[maxParticles];
        this.pg = new byte[maxParticles];
        this.pb = new byte[maxParticles];

        this.maxRings = maxRings;
        this.rx = new float[maxRings];
        this.ry = new float[maxRings];
        this.rr = new float[maxRings];
        this.rmaxR = new float[maxRings];
        this.rlife = new float[maxRings];
        this.rmaxL = new float[maxRings];
        this.rcr = new byte[maxRings];
        this.rcg = new byte[maxRings];
        this.rcb = new byte[maxRings];

        this.maxBeams = maxBeams;
        this.bx0 = new float[maxBeams];
        this.by0 = new float[maxBeams];
        this.bx1 = new float[maxBeams];
        this.by1 = new float[maxBeams];
        this.bw = new float[maxBeams];
        this.blife = new float[maxBeams];
        this.bmaxL = new float[maxBeams];
        this.bcr = new byte[maxBeams];
        this.bcg = new byte[maxBeams];
        this.bcb = new byte[maxBeams];
    }

    public void addShake(double amount) {
        shake = Math.min(10.0, shake + amount);
    }

    public void spawnParticle(double x, double y, double vx, double vy, double size, double life, int r, int g, int b) {
        int i = pCount;
        if (i >= maxParticles) {
            i = ThreadLocalRandom.current().nextInt(maxParticles);
        } else {
            pCount++;
        }
        px[i] = (float) x;
        py[i] = (float) y;
        pvx[i] = (float) vx;
        pvy[i] = (float) vy;
        psize[i] = (float) size;
        plife[i] = (float) life;
        pmax[i] = (float) life;
        pr[i] = (byte) r;
        pg[i] = (byte) g;
        pb[i] = (byte) b;
    }

    public void spawnBurst(double x, double y, int count, double speed, int r, int g, int b, double size, double life) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double a = rng.nextDouble() * Math.PI * 2.0;
            double sp = speed * (0.35 + rng.nextDouble() * 0.9);
            spawnParticle(
                x, y,
                Math.cos(a) * sp,
                Math.sin(a) * sp,
                size * (0.7 + rng.nextDouble() * 0.7),
                life * (0.6 + rng.nextDouble() * 0.6),
                r, g, b
            );
        }
    }

    public void spawnRing(double x, double y, double maxR, double life, int r, int g, int b) {
        int i = rCount;
        if (i >= maxRings) {
            i = ThreadLocalRandom.current().nextInt(maxRings);
        } else {
            rCount++;
        }
        rx[i] = (float) x;
        ry[i] = (float) y;
        rr[i] = 1f;
        rmaxR[i] = (float) maxR;
        rlife[i] = (float) life;
        rmaxL[i] = (float) life;
        rcr[i] = (byte) r;
        rcg[i] = (byte) g;
        rcb[i] = (byte) b;
    }

    public void spawnBeam(double x0, double y0, double x1, double y1, double width, double life, int r, int g, int b) {
        int i = bCount;
        if (i >= maxBeams) {
            i = ThreadLocalRandom.current().nextInt(maxBeams);
        } else {
            bCount++;
        }
        bx0[i] = (float) x0;
        by0[i] = (float) y0;
        bx1[i] = (float) x1;
        by1[i] = (float) y1;
        bw[i] = (float) width;
        blife[i] = (float) life;
        bmaxL[i] = (float) life;
        bcr[i] = (byte) r;
        bcg[i] = (byte) g;
        bcb[i] = (byte) b;
    }

    public void update(double dt) {
        shake = Math.max(0.0, shake - dt * 18.0);

        float drag = (float) Math.pow(0.08, dt);
        float fdt = (float) dt;
        int i = 0;
        while (i < pCount) {
            float life = plife[i] - fdt;
            if (life <= 0f) {
                int last = pCount - 1;
                px[i] = px[last];
                py[i] = py[last];
                pvx[i] = pvx[last];
                pvy[i] = pvy[last];
                psize[i] = psize[last];
                plife[i] = plife[last];
                pmax[i] = pmax[last];
                pr[i] = pr[last];
                pg[i] = pg[last];
                pb[i] = pb[last];
                pCount = last;
                continue;
            }
            plife[i] = life;
            px[i] += pvx[i] * fdt;
            py[i] += pvy[i] * fdt;
            pvx[i] *= drag;
            pvy[i] *= drag;
            i++;
        }

        i = 0;
        while (i < rCount) {
            float life = rlife[i] - fdt;
            if (life <= 0f) {
                int last = rCount - 1;
                rx[i] = rx[last];
                ry[i] = ry[last];
                rr[i] = rr[last];
                rmaxR[i] = rmaxR[last];
                rlife[i] = rlife[last];
                rmaxL[i] = rmaxL[last];
                rcr[i] = rcr[last];
                rcg[i] = rcg[last];
                rcb[i] = rcb[last];
                rCount = last;
                continue;
            }
            rlife[i] = life;
            double p = 1.0 - life / rmaxL[i];
            rr[i] = (float) (rmaxR[i] * (1.0 - Math.pow(1.0 - p, 2.5)));
            i++;
        }

        i = 0;
        while (i < bCount) {
            float life = blife[i] - fdt;
            if (life <= 0f) {
                int last = bCount - 1;
                bx0[i] = bx0[last];
                by0[i] = by0[last];
                bx1[i] = bx1[last];
                by1[i] = by1[last];
                bw[i] = bw[last];
                blife[i] = blife[last];
                bmaxL[i] = bmaxL[last];
                bcr[i] = bcr[last];
                bcg[i] = bcg[last];
                bcb[i] = bcb[last];
                bCount = last;
                continue;
            }
            blife[i] = life;
            i++;
        }
    }
}

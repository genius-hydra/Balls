package com.pixellith;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.concurrent.ThreadLocalRandom;

import static com.pixellith.Constants.*;

/**
 * Chunked pixel world renderer + particles + shockwave rings + beams + balls + minimap.
 * 1:1 port of src/renderer.js using Java2D.
 */
public final class Renderer {
    private World world;
    private final BufferedImage[] chunkImages = new BufferedImage[TOTAL_CHUNKS];
    private final int[][] chunkBuffers = new int[TOTAL_CHUNKS][];
    private final BufferedImage[] ballSprites = new BufferedImage[BALL_DEFS.length];

    public final BufferedImage minimapImage = new BufferedImage(180, 180, BufferedImage.TYPE_INT_ARGB);
    private final int[] minimapBuffer = ((DataBufferInt) minimapImage.getRaster().getDataBuffer()).getData();
    private double minimapTimer = 0;

    private static final Color VOID_BG = new Color(0x03, 0x0a, 0x0c);
    private static final Color CORE_COLOR = new Color(0xd8, 0xe2, 0xec);

    public Renderer(World world) {
        this.world = world;
        initBallSprites();
        syncAllChunks();
    }

    private void initBallSprites() {
        int size = 32;
        float cx = size * 0.5f;
        float r = size * 0.46f;
        for (int t = 0; t < BALL_DEFS.length; t++) {
            BallDef def = BALL_DEFS[t];
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float cr = def.color[0] / 255f;
            float cg = def.color[1] / 255f;
            float cb = def.color[2] / 255f;
            Color c0 = new Color(
                Math.min(1f, cr * (218f / 255f)),
                Math.min(1f, cg * (218f / 255f)),
                Math.min(1f, cb * (218f / 255f)),
                1f
            );
            Color c1 = new Color(
                Math.min(1f, cr * (202f / 255f)),
                Math.min(1f, cg * (202f / 255f)),
                Math.min(1f, cb * (202f / 255f)),
                1f
            );
            Color c2 = new Color(
                Math.min(1f, cr * (148f / 255f)),
                Math.min(1f, cg * (148f / 255f)),
                Math.min(1f, cb * (148f / 255f)),
                1f
            );

            RadialGradientPaint paint = new RadialGradientPaint(
                cx, cx, r,
                new float[] {0.25f, 0.75f, 1.0f},
                new Color[] {c0, c1, c2},
                MultipleGradientPaint.CycleMethod.NO_CYCLE
            );
            g.setPaint(paint);
            g.fill(new Ellipse2D.Double(cx - r, cx - r, r * 2.0, r * 2.0));
            g.dispose();
            ballSprites[t] = img;
        }
    }

    public void setWorld(World world) {
        this.world = world;
        syncAllChunks();
    }

    public void syncAllChunks() {
        world.dirtyChunkList.clear();
        for (int i = 0; i < TOTAL_CHUNKS; i++) {
            world.chunkDirty[i] = 1;
            world.dirtyChunkList.add(i);
        }
    }

    private BufferedImage ensureChunk(int cIdx) {
        BufferedImage img = chunkImages[cIdx];
        if (img != null) return img;
        img = new BufferedImage(CHUNK_SIZE, CHUNK_SIZE, BufferedImage.TYPE_INT_ARGB);
        chunkImages[cIdx] = img;
        chunkBuffers[cIdx] = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        return img;
    }

    private void flushDirtyChunks() {
        if (world.dirtyChunkList.isEmpty()) return;
        for (int i = 0; i < world.dirtyChunkList.size(); i++) {
            int cIdx = world.dirtyChunkList.get(i);
            ensureChunk(cIdx);
            world.fillChunkARGB(cIdx, chunkBuffers[cIdx]);
            world.chunkDirty[cIdx] = 0;
        }
        world.dirtyChunkList.clear();
    }

    public void render(Graphics2D g, int viewW, int viewH, double camX, double camY, double zoom,
                       PhysicsSystem physics, ParticlePool particles) {
        flushDirtyChunks();

        g.setColor(VOID_BG);
        g.fillRect(0, 0, viewW, viewH);

        double cx = camX;
        double cy = camY;
        if (particles != null && particles.shake > 0.01) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            cx += (rng.nextDouble() - 0.5) * particles.shake * 0.7;
            cy += (rng.nextDouble() - 0.5) * particles.shake * 0.7;
        }

        AffineTransform savedTx = g.getTransform();
        g.translate(viewW * 0.5, viewH * 0.5);
        g.scale(zoom, zoom);
        g.translate(-cx, -cy);

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        double halfW = viewW / (2.0 * zoom) + 4.0;
        double halfH = viewH / (2.0 * zoom) + 4.0;
        int minCX = Math.max(0, (int) ((cx - halfW) / CHUNK_SIZE));
        int maxCX = Math.min(CHUNKS_X - 1, (int) ((cx + halfW) / CHUNK_SIZE));
        int minCY = Math.max(0, (int) ((cy - halfH) / CHUNK_SIZE));
        int maxCY = Math.min(CHUNKS_Y - 1, (int) ((cy + halfH) / CHUNK_SIZE));

        for (int gy = minCY; gy <= maxCY; gy++) {
            for (int gx = minCX; gx <= maxCX; gx++) {
                int cIdx = gy * CHUNKS_X + gx;
                BufferedImage chunkImg = chunkImages[cIdx];
                if (chunkImg != null) {
                    g.drawImage(chunkImg, gx * CHUNK_SIZE, gy * CHUNK_SIZE, null);
                }
            }
        }

        // Subtle white square spawn core at world center
        g.setColor(CORE_COLOR);
        g.fill(new Rectangle2D.Double(WORLD_W * 0.5 - 0.9, WORLD_H * 0.5 - 0.9, 1.8, 1.8));

        // Rings & Laser Beams
        if (particles != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float ringStrokeW = (float) Math.max(0.25, 1.5 / zoom);
            for (int i = 0; i < particles.rCount; i++) {
                float lifeRatio = particles.rlife[i] / particles.rmaxL[i];
                double rad = particles.rmaxR[i] * (1.0 - lifeRatio * 0.85);
                int alpha = Math.max(0, Math.min(255, (int) (lifeRatio * 0.75 * 255)));
                g.setColor(new Color(particles.rcr[i] & 0xFF, particles.rcg[i] & 0xFF, particles.rcb[i] & 0xFF, alpha));
                g.setStroke(new BasicStroke(ringStrokeW));
                g.draw(new Ellipse2D.Double(particles.rx[i] - rad, particles.ry[i] - rad, rad * 2.0, rad * 2.0));
            }
            for (int i = 0; i < particles.bCount; i++) {
                float lifeRatio = particles.blife[i] / particles.bmaxL[i];
                int alpha = Math.max(0, Math.min(255, (int) (lifeRatio * 0.9 * 255)));
                g.setColor(new Color(particles.bcr[i] & 0xFF, particles.bcg[i] & 0xFF, particles.bcb[i] & 0xFF, alpha));
                g.setStroke(new BasicStroke((float) Math.max(0.25, particles.bw[i] * 0.35)));
                g.draw(new Line2D.Double(particles.bx0[i], particles.by0[i], particles.bx1[i], particles.by1[i]));
            }
        }

        // Balls
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double minDrawRad = 1.5 / Math.max(0.18, zoom);
        int n = physics.count;
        for (int i = 0; i < n; i++) {
            float bx = physics.x[i];
            float by = physics.y[i];
            if (Math.abs(bx - cx) > halfW + 12 || Math.abs(by - cy) > halfH + 12) continue;

            double r = Math.max(physics.radius[i], minDrawRad);
            double d = r * 2.0;
            int t = physics.type[i] & 0xFF;
            BufferedImage sp = ballSprites[t < ballSprites.length ? t : 0];
            AffineTransform bt = AffineTransform.getTranslateInstance(bx - r, by - r);
            bt.scale(d / sp.getWidth(), d / sp.getHeight());
            g.drawImage(sp, bt, null);
        }

        // Pixel destruction particles
        if (particles != null && particles.pCount > 0) {
            double minSz = 1.0 / Math.max(0.25, zoom);
            for (int i = 0; i < particles.pCount; i++) {
                double sz = Math.max(particles.psize[i] * 0.35, minSz);
                float alphaF = Math.max(0f, Math.min(1f, particles.plife[i] / particles.pmax[i]));
                int alpha = (int) (alphaF * 255);
                g.setColor(new Color(particles.pr[i] & 0xFF, particles.pg[i] & 0xFF, particles.pb[i] & 0xFF, alpha));
                g.fill(new Rectangle2D.Double(particles.px[i] - sz * 0.5, particles.py[i] - sz * 0.5, sz, sz));
            }
        }

        g.setTransform(savedTx);
    }

    public void renderMinimap(double dt, double camX, double camY, double zoom, int viewW, int viewH) {
        minimapTimer += dt;
        if (minimapTimer < 0.25) return;
        minimapTimer = 0;

        int mw = minimapImage.getWidth();
        int mh = minimapImage.getHeight();
        int o = 0;
        for (int my = 0; my < mh; my++) {
            int wy = (my * WORLD_H) / mh;
            int fy = (wy / 16) * FOG_W;
            int wRow = wy * WORLD_W;
            for (int mx = 0; mx < mw; mx++) {
                int wx = (mx * WORLD_W) / mw;
                int fog = world.fog[fy + (wx / 16)] & 0xFF;
                if (fog == 0) {
                    minimapBuffer[o] = 0xFF0A0D16;
                } else {
                    int m = world.mat[wRow + wx] & 0xFF;
                    if (m == MAT.AIR) {
                        minimapBuffer[o] = 0xFF182030;
                    } else {
                        int[] c = MAT_COLORS[m];
                        double f = 0.35 + (fog / 255.0) * 0.65;
                        int r = (int) (c[0] * f);
                        int g = (int) (c[1] * f);
                        int b = (int) (c[2] * f);
                        minimapBuffer[o] = (0xFF << 24) | (r << 16) | (g << 8) | b;
                    }
                }
                o++;
            }
        }

        Graphics2D mg = minimapImage.createGraphics();
        mg.setColor(new Color(0xfd, 0xe6, 0x8a));
        for (World.RelicInstance r : world.relics) {
            if (!r.discovered) continue;
            int px = (int) ((r.cx / (double) WORLD_W) * mw - 1.5);
            int py = (int) ((r.cy / (double) WORLD_H) * mh - 1.5);
            mg.fillRect(px, py, 3, 3);
        }

        if (world.goldenFound) {
            mg.setColor(new Color(0xfa, 0xcc, 0x15));
            int gx = (int) ((world.goldenX / (double) WORLD_W) * mw - 4);
            int gy = (int) ((world.goldenY / (double) WORLD_H) * mh - 4);
            mg.fillOval(gx, gy, 8, 8);
        }

        double rw = (viewW / zoom / WORLD_W) * mw;
        double rh = (viewH / zoom / WORLD_H) * mh;
        double rx = (camX / WORLD_W) * mw - rw * 0.5;
        double ry = (camY / WORLD_H) * mh - rh * 0.5;
        mg.setColor(new Color(255, 255, 255, 230));
        mg.setStroke(new BasicStroke(1.2f));
        mg.draw(new Rectangle2D.Double(rx, ry, Math.max(3.0, rw), Math.max(3.0, rh)));
        mg.dispose();
    }
}

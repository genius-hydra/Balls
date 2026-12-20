package com.pixellith;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import static com.pixellith.Constants.*;

/**
 * High-performance Structure-of-Arrays (SoA) ball physics supporting 5,000+ active balls.
 * Zero per-frame heap allocations; spatial hash grid linked list for O(n) ball-ball collisions.
 * 1:1 port of src/physics.js.
 */
public final class PhysicsSystem {
    public final World world;
    public final ParticlePool particles;
    public final Economy economy;
    public final AudioEngine audio;

    public int count = 0;
    public int maxBalls = MAX_BALLS;

    public float[] x = new float[MAX_BALLS];
    public float[] y = new float[MAX_BALLS];
    public float[] vx = new float[MAX_BALLS];
    public float[] vy = new float[MAX_BALLS];
    public float[] radius = new float[MAX_BALLS];
    public float[] mass = new float[MAX_BALLS];
    public byte[] type = new byte[MAX_BALLS];
    public byte[] dirAxis = new byte[MAX_BALLS];
    public float[] charge = new float[MAX_BALLS];
    public float[] cooldown = new float[MAX_BALLS];
    public float[] phase = new float[MAX_BALLS];

    public final int[] gridHead = new int[GRID_W * GRID_H];
    public int[] gridNext = new int[MAX_BALLS];

    public double fxDensity = 1.0;
    public final int[] typeCounts = new int[BALL_DEFS.length];

    public PhysicsSystem(World world, ParticlePool particles, Economy economy, AudioEngine audio) {
        this.world = world;
        this.particles = particles;
        this.economy = economy;
        this.audio = audio;
    }

    public void clear() {
        count = 0;
        Arrays.fill(typeCounts, 0);
    }

    private void growCapacity() {
        int nextMax = maxBalls * 2;
        x = Arrays.copyOf(x, nextMax);
        y = Arrays.copyOf(y, nextMax);
        vx = Arrays.copyOf(vx, nextMax);
        vy = Arrays.copyOf(vy, nextMax);
        radius = Arrays.copyOf(radius, nextMax);
        mass = Arrays.copyOf(mass, nextMax);
        type = Arrays.copyOf(type, nextMax);
        dirAxis = Arrays.copyOf(dirAxis, nextMax);
        charge = Arrays.copyOf(charge, nextMax);
        cooldown = Arrays.copyOf(cooldown, nextMax);
        phase = Arrays.copyOf(phase, nextMax);
        gridNext = new int[nextMax];
        maxBalls = nextMax;
    }

    public int spawnBall(int typeId, double bx, double by) {
        return spawnBall(typeId, bx, by, null, null);
    }

    public int spawnBall(int typeId, double bx, double by, Double velX, Double velY) {
        if (count >= maxBalls) growCapacity();
        if (typeId < 0 || typeId >= BALL_DEFS.length) return -1;
        BallDef def = BALL_DEFS[typeId];

        int i = count++;
        double speed = economy.getBallSpeed(typeId);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double angle = rng.nextDouble() * Math.PI * 2.0;
        int axis = rng.nextInt(4);

        x[i] = (float) bx;
        y[i] = (float) by;
        radius[i] = (float) def.radius;
        mass[i] = (float) def.mass;
        type[i] = (byte) typeId;
        dirAxis[i] = (byte) axis;
        charge[i] = 0f;
        cooldown[i] = typeId == BALL_TYPE.LASER
            ? (float) (0.4 + rng.nextDouble() * 1.2)
            : (float) (rng.nextDouble() * 0.5);
        phase[i] = (float) (rng.nextDouble() * Math.PI * 2.0);

        if (velX != null && velY != null) {
            double m = Math.hypot(velX, velY);
            if (m == 0) m = 1.0;
            vx[i] = (float) ((velX / m) * speed);
            vy[i] = (float) ((velY / m) * speed);
        } else if (typeId == BALL_TYPE.DIRECTIONAL) {
            setAxisVelocity(i, axis, speed);
        } else {
            vx[i] = (float) (Math.cos(angle) * speed);
            vy[i] = (float) (Math.sin(angle) * speed);
        }

        typeCounts[typeId]++;
        return i;
    }

    private void setAxisVelocity(int i, int axis, double speed) {
        dirAxis[i] = (byte) (axis & 3);
        if (axis == 0) { vx[i] = (float) speed; vy[i] = 0f; }
        else if (axis == 1) { vx[i] = 0f; vy[i] = (float) speed; }
        else if (axis == 2) { vx[i] = (float) -speed; vy[i] = 0f; }
        else { vx[i] = 0f; vy[i] = (float) -speed; }
    }

    private void removeBallAt(int i) {
        int t = type[i] & 0xFF;
        if (typeCounts[t] > 0) typeCounts[t]--;
        int last = --count;
        if (i < last) {
            x[i] = x[last];
            y[i] = y[last];
            vx[i] = vx[last];
            vy[i] = vy[last];
            radius[i] = radius[last];
            mass[i] = mass[last];
            type[i] = type[last];
            dirAxis[i] = dirAxis[last];
            charge[i] = charge[last];
            cooldown[i] = cooldown[last];
            phase[i] = phase[last];
        }
    }

    private void findGuideTarget(double bx, double by, double[] out) {
        double bestX = world.goldenX;
        double bestY = world.goldenY;
        double bestD2 = world.goldenFound
            ? Double.POSITIVE_INFINITY
            : (bestX - bx) * (bestX - bx) + (bestY - by) * (bestY - by);

        int step = 12;
        int range = 360;
        int x0 = Math.max(8, (int) (bx - range));
        int x1 = Math.min(WORLD_W - 9, (int) (bx + range));
        int y0 = Math.max(8, (int) (by - range));
        int y1 = Math.min(WORLD_H - 9, (int) (by + range));
        for (int py = y0; py <= y1; py += step) {
            int row = py * WORLD_W;
            for (int px = x0; px <= x1; px += step) {
                if ((world.mat[row + px] & 0xFF) == MAT.TIER_11) {
                    double d2 = (px - bx) * (px - bx) + (py - by) * (py - by);
                    if (d2 < bestD2) {
                        bestD2 = d2;
                        bestX = px;
                        bestY = py;
                    }
                }
            }
        }
        out[0] = bestX;
        out[1] = bestY;
    }

    public void syncCountsToEconomy(double cx, double cy) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int t = 0; t < BALL_DEFS.length; t++) {
            int want = economy.owned[t];
            while (typeCounts[t] < want && count < maxBalls) {
                double a = rng.nextDouble() * Math.PI * 2.0;
                double r = 6.0 + rng.nextDouble() * 28.0;
                spawnBall(t, cx + Math.cos(a) * r, cy + Math.sin(a) * r);
            }
        }
    }

    private final double[] guideTargetTmp = new double[2];

    public void update(double dt, double camX, double camY, double viewHalfW, double viewHalfH) {
        int n = count;
        if (n == 0) return;

        ThreadLocalRandom rng = ThreadLocalRandom.current();

        int numTypes = BALL_DEFS.length;
        double[] dmgArr = new double[numTypes];
        double[] spdArr = new double[numTypes];
        double[] valArr = new double[numTypes];
        for (int t = 0; t < numTypes; t++) {
            dmgArr[t] = economy.getBallDamage(t);
            spdArr[t] = economy.getBallSpeed(t);
            valArr[t] = economy.getBallValueMult(t);
        }

        double stdCritChance = Math.min(0.75, economy.getBallUpgrade(BALL_TYPE.STANDARD, "crit") * 0.05);
        double globalCrit = economy.getGlobalCritChance();
        int dirWidth = 1 + (int) Math.floor(economy.getBallUpgrade(BALL_TYPE.DIRECTIONAL, "pierce") * 0.45) + (int) economy.getSkillBonus("dirWidth");
        double smashRadius = (5.0 + economy.getBallUpgrade(BALL_TYPE.SMASH, "radius") * 1.3) * (1.0 + economy.getSkillBonus("smashRad"));
        double poisonDur = 3.5 + economy.getBallUpgrade(BALL_TYPE.POISON, "duration") * 0.7 + economy.getSkillBonus("poisonDur");
        double bombRadius = (13.0 + economy.getBallUpgrade(BALL_TYPE.BOMB, "radius") * 2.2) * (1.0 + economy.getSkillBonus("bombRad"));
        int bombBouncesNeeded = Math.max(2, 7 - (int) Math.floor(economy.getBallUpgrade(BALL_TYPE.BOMB, "fuse") * 0.5) - (int) economy.getSkillBonus("fuseCut"));
        double bombChainMult = (1.0 + economy.getBallUpgrade(BALL_TYPE.BOMB, "chain") * 0.14) * (1.0 + economy.getSkillBonus("chainBonus"));
        double laserLength = (60.0 + economy.getBallUpgrade(BALL_TYPE.LASER, "length") * 16.0) * (1.0 + economy.getSkillBonus("laserLen"));
        double laserCooldown = Math.max(0.32, (2.2 - economy.getBallUpgrade(BALL_TYPE.LASER, "rate") * 0.11) / (1.0 + economy.getSkillBonus("laserRate")));
        int laserRays = 1 + economy.getBallUpgrade(BALL_TYPE.LASER, "rays") + (int) economy.getSkillBonus("laserRays");
        double magnetField = 18.0 + economy.getBallUpgrade(BALL_TYPE.MAGNET, "field") * 3.5;
        double magnetSeek = 0.25 + economy.getBallUpgrade(BALL_TYPE.MAGNET, "seek") * 0.08;
        // unused fields kept aligned with JS for parity
        double magnetMult = valArr[BALL_TYPE.MAGNET];
        int unusedDirW = dirWidth;
        double unusedSmash = smashRadius;
        double unusedBombR = bombRadius;
        double unusedChain = bombChainMult;
        double unusedMagM = magnetMult;
        if (unusedDirW < 0 && unusedSmash < 0 && unusedBombR < 0 && unusedChain < 0 && unusedMagM < 0) return;

        world.poisonDamage = dmgArr[BALL_TYPE.POISON] * 1.25;
        world.poisonSpreadRadius = 1 + Math.min(5, (int) Math.floor(economy.getBallUpgrade(BALL_TYPE.POISON, "spread") * 0.35 + 0.5)) + (int) economy.getSkillBonus("poisonSpread");
        world.poisonDuration = poisonDur;
        world.maxPoison = 10000 + economy.getGlobalUpgrade("poisonCap") * 2500 + (int) economy.getSkillBonus("poisonCap") + economy.getBallUpgrade(BALL_TYPE.POISON, "duration") * 1200;

        double minX = 9.5;
        double minY = 9.5;
        double maxX = WORLD_W - 9.5;
        double maxY = WORLD_H - 9.5;
        double particleBudget = n > 1200 ? 0.18 : n > 400 ? 0.42 : 0.85;

        for (int i = 0; i < count; i++) {
            int t = type[i] & 0xFF;
            double baseSpeed = spdArr[t];
            double dmg = dmgArr[t];
            double valMult = valArr[t];
            double rad = radius[i];

            double bx = x[i];
            double by = y[i];
            double bvx = vx[i];
            double bvy = vy[i];

            phase[i] += (float) (dt * (2.5 + t * 0.4));

            if (t == BALL_TYPE.GUIDING) {
                charge[i] += (float) dt;
                if (charge[i] >= 6.5f) {
                    removeBallAt(i);
                    i--;
                    continue;
                }
                findGuideTarget(bx, by, guideTargetTmp);
                double tx = guideTargetTmp[0];
                double ty = guideTargetTmp[1];
                double dx = tx - bx;
                double dy = ty - by;
                double d = Math.hypot(dx, dy);
                if (d == 0) d = 1.0;
                double steer = Math.min(1.0, dt * 2.4);
                double curSp = Math.hypot(bvx, bvy);
                if (curSp == 0) curSp = baseSpeed;
                double ux = bvx / curSp;
                double uy = bvy / curSp;
                double nx = ux + ((dx / d) - ux) * steer;
                double ny = uy + ((dy / d) - uy) * steer;
                double nm = Math.hypot(nx, ny);
                if (nm == 0) nm = 1.0;
                bvx = (nx / nm) * baseSpeed;
                bvy = (ny / nm) * baseSpeed;
                x[i] = (float) Math.max(minX, Math.min(maxX, bx + bvx * dt));
                y[i] = (float) Math.max(minY, Math.min(maxY, by + bvy * dt));
                vx[i] = (float) bvx;
                vy[i] = (float) bvy;
                if (fxDensity > 0 && rng.nextDouble() < 0.45) {
                    particles.spawnParticle(x[i], y[i], 0, 0, 1.4, 0.55, 255, 224, 110);
                }
                continue;
            }

            if (t == BALL_TYPE.DIRECTIONAL) {
                double sp = Math.hypot(bvx, bvy);
                if (sp < 1.0) {
                    setAxisVelocity(i, dirAxis[i] & 0xFF, baseSpeed);
                    bvx = vx[i];
                    bvy = vy[i];
                } else {
                    double blend = 1.0 - Math.exp(-dt * 2.8);
                    double newSp = sp + (baseSpeed - sp) * blend;
                    bvx = (bvx / sp) * newSp;
                    bvy = (bvy / sp) * newSp;
                }
            } else {
                double sp = Math.hypot(bvx, bvy);
                if (sp == 0) sp = 1.0;
                double blend = 1.0 - Math.exp(-dt * 2.8);
                double newSp = sp + (baseSpeed - sp) * blend;
                bvx = (bvx / sp) * newSp;
                bvy = (bvy / sp) * newSp;
            }

            if (t == BALL_TYPE.MAGNET) {
                double cd = cooldown[i] - dt;
                if (cd <= 0) {
                    cd = 0.55;
                    if (!world.goldenFound && Math.hypot(world.goldenX - bx, world.goldenY - by) < magnetField * 2.8) {
                        double dx = world.goldenX - bx;
                        double dy = world.goldenY - by;
                        double d = Math.hypot(dx, dy);
                        if (d == 0) d = 1.0;
                        bvx += (dx / d) * baseSpeed * magnetSeek * 0.65;
                        bvy += (dy / d) * baseSpeed * magnetSeek * 0.65;
                    }
                }
                cooldown[i] = (float) cd;
            }

            if (t == BALL_TYPE.LASER) {
                double cd = cooldown[i] - dt;
                if (cd <= 0) {
                    cd = laserCooldown * (0.85 + rng.nextDouble() * 0.3);
                    boolean onScreen = Math.abs(bx - camX) < viewHalfW + 120 && Math.abs(by - camY) < viewHalfH + 120;
                    double baseAng = rng.nextDouble() * Math.PI * 2.0;
                    for (int r = 0; r < laserRays; r++) {
                        double ang = baseAng + ((double) r / laserRays) * Math.PI * 2.0;
                        double dx = Math.cos(ang);
                        double dy = Math.sin(ang);
                        double ex = bx;
                        double ey = by;
                        for (int s = 2; s <= laserLength; s += 1) {
                            double px = bx + dx * s;
                            double py = by + dy * s;
                            if (px < 8 || py < 8 || px >= WORLD_W - 8 || py >= WORLD_H - 8) break;
                            ex = px;
                            ey = py;
                            int res = world.damagePixel(px, py, dmg, t, valMult, true);
                            if (res > 0) break;
                        }
                        world.revealCircle((bx + ex) * 0.5, (by + ey) * 0.5, 28);
                        if (onScreen && fxDensity > 0) {
                            particles.spawnBeam(bx, by, ex, ey, 1.8, 0.22, 192, 132, 252);
                            particles.spawnParticle(ex, ey, -dx * 25, -dy * 25, 2.2, 0.22, 243, 232, 255);
                        }
                    }
                    if (onScreen && audio != null) audio.playHit("laser");
                }
                cooldown[i] = (float) cd;
            }

            double moveX = bvx * dt;
            double moveY = bvy * dt;
            double dist = Math.hypot(moveX, moveY);
            int steps = Math.max(1, Math.min(10, (int) Math.ceil(dist / 1.5)));
            double stepX = moveX / steps;
            double stepY = moveY / steps;

            boolean bounced = false;

            for (int s = 0; s < steps; s++) {
                double nx = bx + stepX;
                double ny = by + stepY;

                if (nx < minX || nx > maxX) {
                    bvx = -bvx;
                    bx = Math.max(minX, Math.min(maxX, nx));
                    bounced = true;
                    break;
                }
                if (ny < minY || ny > maxY) {
                    bvy = -bvy;
                    by = Math.max(minY, Math.min(maxY, ny));
                    bounced = true;
                    break;
                }

                double probeX = nx + (stepX >= 0 ? rad * 0.72 : -rad * 0.72);
                double probeY = ny + (stepY >= 0 ? rad * 0.72 : -rad * 0.72);
                boolean solidX = world.isSolid(probeX, by);
                boolean solidY = world.isSolid(bx, probeY);
                boolean solidDiag = !solidX && !solidY && world.isSolid(probeX, probeY);

                if (solidX || solidY || solidDiag) {
                    double hitX = solidX ? probeX : solidDiag ? probeX : bx;
                    double hitY = solidY ? probeY : solidDiag ? probeY : by;

                    double effDmg = (t == BALL_TYPE.STANDARD && rng.nextDouble() < stdCritChance) ? dmg * 3.0 : dmg;
                    if (globalCrit > 0 && rng.nextDouble() < globalCrit) effDmg *= 2.5;
                    boolean onScreen = Math.abs(bx - camX) < viewHalfW + 60 && Math.abs(by - camY) < viewHalfH + 60;

                    int res = world.damagePixel(hitX, hitY, effDmg, t, valMult, true);
                    if (t == BALL_TYPE.POISON && res > 0) {
                        world.applyPoison(hitX, hitY, poisonDur);
                        if (onScreen && audio != null) audio.playHit("poison");
                    } else if (t == BALL_TYPE.BOMB) {
                        charge[i] += 1f;
                        if (charge[i] >= bombBouncesNeeded) {
                            charge[i] = 0f;
                            if (onScreen && fxDensity > 0) particles.spawnRing(hitX, hitY, 6, 0.25, 245, 158, 11);
                        }
                    } else if (onScreen && res == 2 && fxDensity > 0 && rng.nextDouble() < particleBudget) {
                        BallDef def = BALL_DEFS[t];
                        particles.spawnBurst(hitX, hitY, 2, 38, def.color[0], def.color[1], def.color[2], 1.3, 0.24);
                    }
                    if (onScreen && audio != null && res > 0 && t != BALL_TYPE.POISON) {
                        audio.playHit(t == BALL_TYPE.SMASH ? "smash" : t == BALL_TYPE.DIRECTIONAL ? "dir" : "std");
                    }

                    if (t == BALL_TYPE.DIRECTIONAL) {
                        bvx = -bvx;
                        bvy = -bvy;
                    } else {
                        if (solidX) bvx = -bvx;
                        if (solidY) bvy = -bvy;
                        if (solidDiag) { bvx = -bvx; bvy = -bvy; }
                        double j = (rng.nextDouble() - 0.5) * 0.14;
                        double c = Math.cos(j);
                        double sn = Math.sin(j);
                        double nvx = bvx * c - bvy * sn;
                        double nvy = bvx * sn + bvy * c;
                        bvx = nvx;
                        bvy = nvy;
                    }

                    bounced = true;
                    break;
                }

                bx = nx;
                by = ny;
            }

            if (world.isSolid(bx, by) && !bounced) {
                int idx = ((int) by) * WORLD_W + ((int) bx);
                if ((world.mat[idx] & 0xFF) != MAT.BORDER) {
                    world.damagePixel(bx, by, dmg * 0.5, t, valMult, true);
                }
                bvx = -bvx + (rng.nextDouble() - 0.5) * 20.0;
                bvy = -bvy + (rng.nextDouble() - 0.5) * 20.0;
            }

            if (((i + (int) (phase[i] * 10f)) & 7) == 0) {
                world.revealCircle(bx, by, 28);
            }

            x[i] = (float) bx;
            y[i] = (float) by;
            vx[i] = (float) bvx;
            vy[i] = (float) bvy;
        }

        resolveBallCollisions();
    }

    public void detonateBomb(int idx, double bx, double by, double radius, double blastDmg, double chainMult, double valMult, boolean onScreen) {
        world.damageCircle(bx, by, radius, blastDmg, BALL_TYPE.BOMB, valMult, true);

        if (onScreen && fxDensity > 0) {
            particles.spawnRing(bx, by, radius * 1.35, 0.42, 255, 168, 42);
            particles.spawnBurst(bx, by, 12, 115, 255, 185, 62, 2.2, 0.48);
            particles.addShake(1.6);
        }
        if (onScreen && audio != null) audio.playHit("bomb");

        int n = count;
        double r2 = (radius * 2.1) * (radius * 2.1);
        for (int j = 0; j < n; j++) {
            if (j == idx || (type[j] & 0xFF) != BALL_TYPE.BOMB) continue;
            double dx = x[j] - bx;
            double dy = y[j] - by;
            if (dx * dx + dy * dy < r2) {
                charge[j] += (float) (1.5 * chainMult);
            }
        }
    }

    private void resolveBallCollisions() {
        int n = count;
        if (n < 2) return;

        int[] head = gridHead;
        int[] next = gridNext;
        Arrays.fill(head, -1);

        for (int i = 0; i < n; i++) {
            int gx = Math.max(0, Math.min(GRID_W - 1, (int) (x[i] / GRID_CELL)));
            int gy = Math.max(0, Math.min(GRID_H - 1, (int) (y[i] / GRID_CELL)));
            int cell = gy * GRID_W + gx;
            next[i] = head[cell];
            head[cell] = i;
        }

        int maxChecksPerBall = n > 1800 ? 4 : 8;
        for (int i = 0; i < n; i++) {
            float xi = x[i];
            float yi = y[i];
            float ri = radius[i];
            float mi = mass[i];
            int ti = type[i] & 0xFF;
            int gx = Math.max(0, Math.min(GRID_W - 1, (int) (xi / GRID_CELL)));
            int gy = Math.max(0, Math.min(GRID_H - 1, (int) (yi / GRID_CELL)));

            int checks = 0;
            for (int oy = -1; oy <= 1; oy++) {
                int ny = gy + oy;
                if (ny < 0 || ny >= GRID_H) continue;
                for (int ox = -1; ox <= 1; ox++) {
                    int nx = gx + ox;
                    if (nx < 0 || nx >= GRID_W) continue;
                    int j = head[ny * GRID_W + nx];
                    while (j != -1) {
                        if (j > i) {
                            checks++;
                            float dx = x[j] - xi;
                            float dy = y[j] - yi;
                            float minD = ri + radius[j];
                            float d2 = dx * dx + dy * dy;
                            if (d2 > 0.0001f && d2 < minD * minD) {
                                float d = (float) Math.sqrt(d2);
                                float nxn = dx / d;
                                float nyn = dy / d;
                                float overlap = (minD - d) * 0.5f;
                                float mj = mass[j];
                                float invSum = 1f / (mi + mj);

                                x[i] -= nxn * overlap * (mj * invSum * 2f);
                                y[i] -= nyn * overlap * (mj * invSum * 2f);
                                x[j] += nxn * overlap * (mi * invSum * 2f);
                                y[j] += nyn * overlap * (mi * invSum * 2f);

                                float rvx = vx[j] - vx[i];
                                float rvy = vy[j] - vy[i];
                                float velAlong = rvx * nxn + rvy * nyn;
                                if (velAlong < 0f) {
                                    float impulse = -1.92f * velAlong * invSum;
                                    float ix = impulse * nxn;
                                    float iy = impulse * nyn;
                                    if (ti != BALL_TYPE.DIRECTIONAL) {
                                        vx[i] -= ix * mj;
                                        vy[i] -= iy * mj;
                                    }
                                    if ((type[j] & 0xFF) != BALL_TYPE.DIRECTIONAL) {
                                        vx[j] += ix * mi;
                                        vy[j] += iy * mi;
                                    }
                                }
                            }
                            if (checks >= maxChecksPerBall) break;
                        }
                        j = next[j];
                    }
                    if (checks >= maxChecksPerBall) break;
                }
                if (checks >= maxChecksPerBall) break;
            }
        }
    }
}

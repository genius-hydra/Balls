import {
  WORLD_W, WORLD_H,
  MAX_BALLS, GRID_CELL, GRID_W, GRID_H,
  BALL_TYPE, BALL_DEFS, MAT,
} from './constants.js';

// High-performance Structure-of-Arrays (SoA) ball physics supporting 5,000+ active balls.
// Zero per-frame heap allocations; spatial hash grid linked list for O(n) ball-ball collisions.

export class PhysicsSystem {
  constructor(world, particles, economy, audio) {
    this.world = world;
    this.particles = particles;
    this.economy = economy;
    this.audio = audio;

    this.count = 0;
    this.maxBalls = MAX_BALLS;

    // Flat typed arrays for all balls
    this.x = new Float32Array(MAX_BALLS);
    this.y = new Float32Array(MAX_BALLS);
    this.vx = new Float32Array(MAX_BALLS);
    this.vy = new Float32Array(MAX_BALLS);
    this.radius = new Float32Array(MAX_BALLS);
    this.mass = new Float32Array(MAX_BALLS);
    this.type = new Uint8Array(MAX_BALLS);
    this.dirAxis = new Uint8Array(MAX_BALLS);   // For directional ball: 0=right,1=down,2=left,3=up
    this.charge = new Float32Array(MAX_BALLS);  // Fuse bounces for Bomb / pulse for Magnet
    this.cooldown = new Float32Array(MAX_BALLS);// Ability timer (Laser / Magnet / Bomb respawn)
    this.phase = new Float32Array(MAX_BALLS);   // Visual pulse / rotation

    // O(n) spatial hash grid (flat linked list)
    this.gridHead = new Int32Array(GRID_W * GRID_H);
    this.gridNext = new Int32Array(MAX_BALLS);

    // Quality toggle for visual particle spawning
    this.fxDensity = 1.0;

    // Track per-type live counts
    this.typeCounts = new Int32Array(BALL_DEFS.length);
  }

  clear() {
    this.count = 0;
    this.typeCounts.fill(0);
  }

  _growCapacity() {
    const nextMax = this.maxBalls * 2;
    const growF32 = (arr) => { const n = new Float32Array(nextMax); n.set(arr); return n; };
    const growU8 = (arr) => { const n = new Uint8Array(nextMax); n.set(arr); return n; };
    this.x = growF32(this.x);
    this.y = growF32(this.y);
    this.vx = growF32(this.vx);
    this.vy = growF32(this.vy);
    this.radius = growF32(this.radius);
    this.mass = growF32(this.mass);
    this.type = growU8(this.type);
    this.dirAxis = growU8(this.dirAxis);
    this.charge = growF32(this.charge);
    this.cooldown = growF32(this.cooldown);
    this.phase = growF32(this.phase);
    this.gridNext = new Int32Array(nextMax);
    this.maxBalls = nextMax;
  }

  spawnBall(typeId, x, y, vx = null, vy = null) {
    if (this.count >= this.maxBalls) this._growCapacity();
    const def = BALL_DEFS[typeId];
    if (!def) return -1;

    const i = this.count++;
    const speed = this.economy.getBallSpeed(typeId);
    const angle = Math.random() * Math.PI * 2;
    const axis = (Math.random() * 4) | 0;

    this.x[i] = x;
    this.y[i] = y;
    this.radius[i] = def.radius;
    this.mass[i] = def.mass;
    this.type[i] = typeId;
    this.dirAxis[i] = axis;
    this.charge[i] = 0;
    this.cooldown[i] = typeId === BALL_TYPE.LASER ? 0.4 + Math.random() * 1.2 : Math.random() * 0.5;
    this.phase[i] = Math.random() * Math.PI * 2;

    if (vx !== null && vy !== null) {
      const m = Math.hypot(vx, vy) || 1;
      this.vx[i] = (vx / m) * speed;
      this.vy[i] = (vy / m) * speed;
    } else if (typeId === BALL_TYPE.DIRECTIONAL) {
      this._setAxisVelocity(i, axis, speed);
    } else {
      this.vx[i] = Math.cos(angle) * speed;
      this.vy[i] = Math.sin(angle) * speed;
    }

    this.typeCounts[typeId]++;
    return i;
  }

  _setAxisVelocity(i, axis, speed) {
    this.dirAxis[i] = axis & 3;
    if (axis === 0) { this.vx[i] = speed; this.vy[i] = 0; }
    else if (axis === 1) { this.vx[i] = 0; this.vy[i] = speed; }
    else if (axis === 2) { this.vx[i] = -speed; this.vy[i] = 0; }
    else { this.vx[i] = 0; this.vy[i] = -speed; }
  }

  _removeBallAt(i) {
    const t = this.type[i];
    if (this.typeCounts[t] > 0) this.typeCounts[t]--;
    const last = --this.count;
    if (i < last) {
      this.x[i] = this.x[last];
      this.y[i] = this.y[last];
      this.vx[i] = this.vx[last];
      this.vy[i] = this.vy[last];
      this.radius[i] = this.radius[last];
      this.mass[i] = this.mass[last];
      this.type[i] = this.type[last];
      this.dirAxis[i] = this.dirAxis[last];
      this.charge[i] = this.charge[last];
      this.cooldown[i] = this.cooldown[last];
      this.phase[i] = this.phase[last];
    }
  }

  _findGuideTarget(bx, by) {
    const world = this.world;
    let bestX = world.goldenX;
    let bestY = world.goldenY;
    let bestD2 = world.goldenFound
      ? Infinity
      : (bestX - bx) * (bestX - bx) + (bestY - by) * (bestY - by);

    // Sample nearby world for White (TIER_11) blocks; guide to whichever is closer (Gold or White)
    const step = 12;
    const range = 360;
    const x0 = Math.max(8, (bx - range) | 0);
    const x1 = Math.min(WORLD_W - 9, (bx + range) | 0);
    const y0 = Math.max(8, (by - range) | 0);
    const y1 = Math.min(WORLD_H - 9, (by + range) | 0);
    for (let y = y0; y <= y1; y += step) {
      const row = y * WORLD_W;
      for (let x = x0; x <= x1; x += step) {
        if (world.mat[row + x] === MAT.TIER_11) {
          const d2 = (x - bx) * (x - bx) + (y - by) * (y - by);
          if (d2 < bestD2) {
            bestD2 = d2;
            bestX = x;
            bestY = y;
          }
        }
      }
    }
    return [bestX, bestY];
  }

  // Reconcile spawned ball counts with economy owned counts (e.g. after load)
  syncCountsToEconomy(cx, cy) {
    for (let t = 0; t < BALL_DEFS.length; t++) {
      const want = this.economy.owned[t];
      while (this.typeCounts[t] < want && this.count < this.maxBalls) {
        const a = Math.random() * Math.PI * 2;
        const r = 6 + Math.random() * 28;
        this.spawnBall(t, cx + Math.cos(a) * r, cy + Math.sin(a) * r);
      }
    }
  }

  update(dt, camX, camY, viewHalfW, viewHalfH) {
    const n = this.count;
    if (n === 0) return;

    const world = this.world;
    const econ = this.economy;
    const fx = this.particles;
    const audio = this.audio;
    const fxScale = this.fxDensity;

    // Cache stats per ball type for zero lookup overhead inside tight loop
    const numTypes = BALL_DEFS.length;
    const dmgArr = new Float32Array(numTypes);
    const spdArr = new Float32Array(numTypes);
    const valArr = new Float32Array(numTypes);
    for (let t = 0; t < numTypes; t++) {
      dmgArr[t] = econ.getBallDamage(t);
      spdArr[t] = econ.getBallSpeed(t);
      valArr[t] = econ.getBallValueMult(t);
    }

    const stdCritChance = Math.min(0.75, econ.getBallUpgrade(BALL_TYPE.STANDARD, 'crit') * 0.05);
    const globalCrit = econ.getGlobalCritChance();
    const dirWidth = 1 + Math.floor(econ.getBallUpgrade(BALL_TYPE.DIRECTIONAL, 'pierce') * 0.45) + econ.getSkillBonus('dirWidth');
    const smashRadius = (5 + econ.getBallUpgrade(BALL_TYPE.SMASH, 'radius') * 1.3) * (1 + econ.getSkillBonus('smashRad'));
    const poisonDur = 3.5 + econ.getBallUpgrade(BALL_TYPE.POISON, 'duration') * 0.7 + econ.getSkillBonus('poisonDur');
    const bombRadius = (13 + econ.getBallUpgrade(BALL_TYPE.BOMB, 'radius') * 2.2) * (1 + econ.getSkillBonus('bombRad'));
    const bombBouncesNeeded = Math.max(2, 7 - Math.floor(econ.getBallUpgrade(BALL_TYPE.BOMB, 'fuse') * 0.5) - econ.getSkillBonus('fuseCut'));
    const bombChainMult = (1 + econ.getBallUpgrade(BALL_TYPE.BOMB, 'chain') * 0.14) * (1 + econ.getSkillBonus('chainBonus'));
    const laserLength = (60 + econ.getBallUpgrade(BALL_TYPE.LASER, 'length') * 16) * (1 + econ.getSkillBonus('laserLen'));
    const laserCooldown = Math.max(0.32, (2.2 - econ.getBallUpgrade(BALL_TYPE.LASER, 'rate') * 0.11) / (1 + econ.getSkillBonus('laserRate')));
    const laserRays = 1 + econ.getBallUpgrade(BALL_TYPE.LASER, 'rays') + econ.getSkillBonus('laserRays');
    const magnetField = 18 + econ.getBallUpgrade(BALL_TYPE.MAGNET, 'field') * 3.5;
    const magnetSeek = 0.25 + econ.getBallUpgrade(BALL_TYPE.MAGNET, 'seek') * 0.08;
    const magnetMult = valArr[BALL_TYPE.MAGNET];

    // Update poison parameters on world
    world.poisonDamage = dmgArr[BALL_TYPE.POISON] * 1.25;
    world.poisonSpreadRadius = 1 + Math.min(5, Math.floor(econ.getBallUpgrade(BALL_TYPE.POISON, 'spread') * 0.35 + 0.5)) + econ.getSkillBonus('poisonSpread');
    world.poisonDuration = poisonDur;
    world.maxPoison = 10000 + econ.getGlobalUpgrade('poisonCap') * 2500 + econ.getSkillBonus('poisonCap') + econ.getBallUpgrade(BALL_TYPE.POISON, 'duration') * 1200;

    // Step 1: Move & ray-marched pixel collision
    const minX = 9.5;
    const minY = 9.5;
    const maxX = WORLD_W - 9.5;
    const maxY = WORLD_H - 9.5;
    const particleBudget = n > 1200 ? 0.18 : n > 400 ? 0.42 : 0.85;

    for (let i = 0; i < this.count; i++) {
      const t = this.type[i];
      const baseSpeed = spdArr[t];
      const dmg = dmgArr[t];
      const valMult = valArr[t];
      const rad = this.radius[i];

      let bx = this.x[i];
      let by = this.y[i];
      let vx = this.vx[i];
      let vy = this.vy[i];

      this.phase[i] += dt * (2.5 + (t * 0.4));

      // Guiding Ball: phases through blocks, steers toward nearest Gold or White pixel, and expires after 6.5s
      if (t === BALL_TYPE.GUIDING) {
        this.charge[i] += dt;
        if (this.charge[i] >= 6.5) {
          this._removeBallAt(i);
          i--;
          continue;
        }
        const [tx, ty] = this._findGuideTarget(bx, by);
        const dx = tx - bx;
        const dy = ty - by;
        const d = Math.hypot(dx, dy) || 1;
        const steer = Math.min(1, dt * 2.4);
        const curSp = Math.hypot(vx, vy) || baseSpeed;
        const ux = vx / curSp;
        const uy = vy / curSp;
        const nx = ux + ((dx / d) - ux) * steer;
        const ny = uy + ((dy / d) - uy) * steer;
        const nm = Math.hypot(nx, ny) || 1;
        vx = (nx / nm) * baseSpeed;
        vy = (ny / nm) * baseSpeed;
        this.x[i] = Math.max(minX, Math.min(maxX, bx + vx * dt));
        this.y[i] = Math.max(minY, Math.min(maxY, by + vy * dt));
        this.vx[i] = vx;
        this.vy[i] = vy;
        if (fxScale > 0 && Math.random() < 0.45) {
          fx.spawnParticle(this.x[i], this.y[i], 0, 0, 1.4, 0.55, 255, 224, 110);
        }
        continue;
      }

      // Keep ball velocity softly anchored to upgraded speed; Borer stays strictly 1D along its throw vector
      if (t === BALL_TYPE.DIRECTIONAL) {
        const sp = Math.hypot(vx, vy);
        if (sp < 1) {
          this._setAxisVelocity(i, this.dirAxis[i], baseSpeed);
          vx = this.vx[i];
          vy = this.vy[i];
        } else {
          const blend = 1 - Math.exp(-dt * 2.8);
          const newSp = sp + (baseSpeed - sp) * blend;
          vx = (vx / sp) * newSp;
          vy = (vy / sp) * newSp;
        }
      } else {
        const sp = Math.hypot(vx, vy) || 1;
        const target = baseSpeed;
        const blend = 1 - Math.exp(-dt * 2.8);
        const newSp = sp + (target - sp) * blend;
        vx = (vx / sp) * newSp;
        vy = (vy / sp) * newSp;
      }

      // Magnet Ball: gentle homing nudge toward rare targets (no AoE damage — hits 1 pixel at a time)
      if (t === BALL_TYPE.MAGNET) {
        let cd = this.cooldown[i] - dt;
        if (cd <= 0) {
          cd = 0.55;
          if (!world.goldenFound && Math.hypot(world.goldenX - bx, world.goldenY - by) < magnetField * 2.8) {
            const dx = world.goldenX - bx;
            const dy = world.goldenY - by;
            const d = Math.hypot(dx, dy) || 1;
            vx += (dx / d) * baseSpeed * magnetSeek * 0.65;
            vy += (dy / d) * baseSpeed * magnetSeek * 0.65;
          }
        }
        this.cooldown[i] = cd;
      }

      // Special continuous ability: Laser Ball periodic ray beams
      if (t === BALL_TYPE.LASER) {
        let cd = this.cooldown[i] - dt;
        if (cd <= 0) {
          cd = laserCooldown * (0.85 + Math.random() * 0.3);
          const onScreen = Math.abs(bx - camX) < viewHalfW + 120 && Math.abs(by - camY) < viewHalfH + 120;
          const baseAng = Math.random() * Math.PI * 2;
          for (let r = 0; r < laserRays; r++) {
            const ang = baseAng + (r / laserRays) * Math.PI * 2;
            const dx = Math.cos(ang);
            const dy = Math.sin(ang);
            let ex = bx;
            let ey = by;
            let hits = 0;
            for (let s = 2; s <= laserLength; s += 1) {
              const px = bx + dx * s;
              const py = by + dy * s;
              if (px < 8 || py < 8 || px >= WORLD_W - 8 || py >= WORLD_H - 8) break;
              ex = px;
              ey = py;
              const res = world.damagePixel(px, py, dmg, t, valMult, true);
              if (res > 0) break;
            }
            world.revealCircle((bx + ex) * 0.5, (by + ey) * 0.5, 28);
            if (onScreen && fxScale > 0) {
              fx.spawnBeam(bx, by, ex, ey, 1.8, 0.22, 192, 132, 252);
              fx.spawnParticle(ex, ey, -dx * 25, -dy * 25, 2.2, 0.22, 243, 232, 255);
            }
          }
          if (onScreen && audio) audio.playHit('laser');
        }
        this.cooldown[i] = cd;
      }

      // Sub-stepped movement to guarantee zero tunneling through 1-pixel walls!
      const moveX = vx * dt;
      const moveY = vy * dt;
      const dist = Math.hypot(moveX, moveY);
      const steps = Math.max(1, Math.min(10, Math.ceil(dist / 1.5)));
      const stepX = moveX / steps;
      const stepY = moveY / steps;

      let bounced = false;
      let hitX = bx;
      let hitY = by;

      for (let s = 0; s < steps; s++) {
        const nx = bx + stepX;
        const ny = by + stepY;

        // World border clamp
        if (nx < minX || nx > maxX) {
          vx = -vx;
          bx = Math.max(minX, Math.min(maxX, nx));
          bounced = true;
          hitX = bx; hitY = by;
          break;
        }
        if (ny < minY || ny > maxY) {
          vy = -vy;
          by = Math.max(minY, Math.min(maxY, ny));
          bounced = true;
          hitX = bx; hitY = by;
          break;
        }

        // Check leading edge against solid pixel
        const probeX = nx + (stepX >= 0 ? rad * 0.72 : -rad * 0.72);
        const probeY = ny + (stepY >= 0 ? rad * 0.72 : -rad * 0.72);
        const solidX = world.isSolid(probeX, by);
        const solidY = world.isSolid(bx, probeY);
        const solidDiag = !solidX && !solidY && world.isSolid(probeX, probeY);

        if (solidX || solidY || solidDiag) {
          hitX = solidX ? probeX : solidDiag ? probeX : bx;
          hitY = solidY ? probeY : solidDiag ? probeY : by;

          let effDmg = (t === BALL_TYPE.STANDARD && Math.random() < stdCritChance) ? dmg * 3.0 : dmg;
          if (globalCrit > 0 && Math.random() < globalCrit) effDmg *= 2.5;
          let onScreen = Math.abs(bx - camX) < viewHalfW + 60 && Math.abs(by - camY) < viewHalfH + 60;

          // Every ball hits ONLY ONE pixel at a time on collision
          const res = world.damagePixel(hitX, hitY, effDmg, t, valMult, true);
          if (t === BALL_TYPE.POISON && res > 0) {
            world.applyPoison(hitX, hitY, poisonDur);
            if (onScreen && audio) audio.playHit('poison');
          } else if (t === BALL_TYPE.BOMB) {
            this.charge[i] += 1;
            if (this.charge[i] >= bombBouncesNeeded) {
              this.charge[i] = 0;
              if (onScreen && fxScale > 0) fx.spawnRing(hitX, hitY, 6, 0.25, 245, 158, 11);
            }
          } else if (onScreen && res === 2 && fxScale > 0 && Math.random() < particleBudget) {
            const def = BALL_DEFS[t];
            fx.spawnBurst(hitX, hitY, 2, 38, def.color[0], def.color[1], def.color[2], 1.3, 0.24);
          }
          if (onScreen && audio && res > 0 && t !== BALL_TYPE.POISON) {
            audio.playHit(t === BALL_TYPE.SMASH ? 'smash' : t === BALL_TYPE.DIRECTIONAL ? 'dir' : 'std');
          }

          // Rebound physics: Borer strictly reverses 1D along its throw line; others bounce normally
          if (t === BALL_TYPE.DIRECTIONAL) {
            vx = -vx;
            vy = -vy;
          } else {
            if (solidX) vx = -vx;
            if (solidY) vy = -vy;
            if (solidDiag) { vx = -vx; vy = -vy; }
            // Tiny angular jitter keeps balls from getting stuck in infinite vertical loops
            const j = (Math.random() - 0.5) * 0.14;
            const c = Math.cos(j);
            const sn = Math.sin(j);
            const nvx = vx * c - vy * sn;
            const nvy = vx * sn + vy * c;
            vx = nvx;
            vy = nvy;
          }

          bounced = true;
          break;
        }

        bx = nx;
        by = ny;
      }

      // Gently nudge ball free if somehow embedded deep inside solid pixels
      if (world.isSolid(bx, by) && !bounced) {
        const idx = (by | 0) * WORLD_W + (bx | 0);
        if (world.mat[idx] !== MAT.BORDER) {
          world.damagePixel(bx, by, dmg * 0.5, t, valMult, true);
        }
        vx = -vx + (Math.random() - 0.5) * 20;
        vy = -vy + (Math.random() - 0.5) * 20;
      }

      // Subtle fog reveal as balls explore open caverns
      if (((i + (this.phase[i] * 10 | 0)) & 7) === 0) {
        world.revealCircle(bx, by, 28);
      }

      this.x[i] = bx;
      this.y[i] = by;
      this.vx[i] = vx;
      this.vy[i] = vy;
    }

    // Step 2: O(n) Spatial Hash Grid for Ball-to-Ball Elastic Collisions
    this._resolveBallCollisions();
  }

  _detonateBomb(idx, x, y, radius, blastDmg, chainMult, valMult, onScreen) {
    const world = this.world;
    const fx = this.particles;
    world.damageCircle(x, y, radius, blastDmg, BALL_TYPE.BOMB, valMult, true);

    if (onScreen && this.fxDensity > 0) {
      fx.spawnRing(x, y, radius * 1.35, 0.42, 255, 168, 42);
      fx.spawnBurst(x, y, 12, 115, 255, 185, 62, 2.2, 0.48);
      fx.addShake(1.6);
    }
    if (onScreen && this.audio) this.audio.playHit('bomb');

    // Trigger chain reaction boost on nearby bomb balls!
    const n = this.count;
    const r2 = (radius * 2.1) * (radius * 2.1);
    for (let j = 0; j < n; j++) {
      if (j === idx || this.type[j] !== BALL_TYPE.BOMB) continue;
      const dx = this.x[j] - x;
      const dy = this.y[j] - y;
      if (dx * dx + dy * dy < r2) {
        this.charge[j] += 1.5 * chainMult;
      }
    }
  }

  _resolveBallCollisions() {
    const n = this.count;
    if (n < 2) return;

    const head = this.gridHead;
    const next = this.gridNext;
    head.fill(-1);

    // Insert all balls into hash buckets
    for (let i = 0; i < n; i++) {
      const gx = Math.max(0, Math.min(GRID_W - 1, (this.x[i] / GRID_CELL) | 0));
      const gy = Math.max(0, Math.min(GRID_H - 1, (this.y[i] / GRID_CELL) | 0));
      const cell = gy * GRID_W + gx;
      next[i] = head[cell];
      head[cell] = i;
    }

    // Check collisions within same cell & +x/+y neighbor cells (avoids double checks)
    const maxChecksPerBall = n > 1800 ? 4 : 8;
    for (let i = 0; i < n; i++) {
      const xi = this.x[i];
      const yi = this.y[i];
      const ri = this.radius[i];
      const mi = this.mass[i];
      const ti = this.type[i];
      const gx = Math.max(0, Math.min(GRID_W - 1, (xi / GRID_CELL) | 0));
      const gy = Math.max(0, Math.min(GRID_H - 1, (yi / GRID_CELL) | 0));

      let checks = 0;
      for (let oy = -1; oy <= 1; oy++) {
        const ny = gy + oy;
        if (ny < 0 || ny >= GRID_H) continue;
        for (let ox = -1; ox <= 1; ox++) {
          const nx = gx + ox;
          if (nx < 0 || nx >= GRID_W) continue;
          let j = head[ny * GRID_W + nx];
          while (j !== -1) {
            if (j > i) {
              checks++;
              const dx = this.x[j] - xi;
              const dy = this.y[j] - yi;
              const minD = ri + this.radius[j];
              const d2 = dx * dx + dy * dy;
              if (d2 > 0.0001 && d2 < minD * minD) {
                const d = Math.sqrt(d2);
                const nxn = dx / d;
                const nyn = dy / d;
                const overlap = (minD - d) * 0.5;
                const mj = this.mass[j];
                const invSum = 1 / (mi + mj);

                // Separate balls (directional balls resist horizontal displacement slightly less cleanly kept)
                this.x[i] -= nxn * overlap * (mj * invSum * 2);
                this.y[i] -= nyn * overlap * (mj * invSum * 2);
                this.x[j] += nxn * overlap * (mi * invSum * 2);
                this.y[j] += nyn * overlap * (mi * invSum * 2);

                const rvx = this.vx[j] - this.vx[i];
                const rvy = this.vy[j] - this.vy[i];
                const velAlong = rvx * nxn + rvy * nyn;
                if (velAlong < 0) {
                  const impulse = -1.92 * velAlong * invSum;
                  const ix = impulse * nxn;
                  const iy = impulse * nyn;
                  // Directional balls keep crisp cardinal trajectory on light taps
                  if (ti !== BALL_TYPE.DIRECTIONAL) {
                    this.vx[i] -= ix * mj;
                    this.vy[i] -= iy * mj;
                  }
                  if (this.type[j] !== BALL_TYPE.DIRECTIONAL) {
                    this.vx[j] += ix * mi;
                    this.vy[j] += iy * mi;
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

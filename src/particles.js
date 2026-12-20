// Zero-GC pooled particle, shockwave ring, and laser beam systems

export class ParticlePool {
  constructor(maxParticles = 4096, maxRings = 256, maxBeams = 256) {
    this.maxParticles = maxParticles;
    this.px = new Float32Array(maxParticles);
    this.py = new Float32Array(maxParticles);
    this.pvx = new Float32Array(maxParticles);
    this.pvy = new Float32Array(maxParticles);
    this.plife = new Float32Array(maxParticles);
    this.pmax = new Float32Array(maxParticles);
    this.psize = new Float32Array(maxParticles);
    this.pr = new Uint8Array(maxParticles);
    this.pg = new Uint8Array(maxParticles);
    this.pb = new Uint8Array(maxParticles);
    this.pCount = 0;

    this.maxRings = maxRings;
    this.rx = new Float32Array(maxRings);
    this.ry = new Float32Array(maxRings);
    this.rr = new Float32Array(maxRings);
    this.rmaxR = new Float32Array(maxRings);
    this.rlife = new Float32Array(maxRings);
    this.rmaxL = new Float32Array(maxRings);
    this.rcr = new Uint8Array(maxRings);
    this.rcg = new Uint8Array(maxRings);
    this.rcb = new Uint8Array(maxRings);
    this.rCount = 0;

    this.maxBeams = maxBeams;
    this.bx0 = new Float32Array(maxBeams);
    this.by0 = new Float32Array(maxBeams);
    this.bx1 = new Float32Array(maxBeams);
    this.by1 = new Float32Array(maxBeams);
    this.bw = new Float32Array(maxBeams);
    this.blife = new Float32Array(maxBeams);
    this.bmaxL = new Float32Array(maxBeams);
    this.bcr = new Uint8Array(maxBeams);
    this.bcg = new Uint8Array(maxBeams);
    this.bcb = new Uint8Array(maxBeams);
    this.bCount = 0;

    // Subtle camera screen shake impulse
    this.shake = 0;
  }

  addShake(amount) {
    this.shake = Math.min(10, this.shake + amount);
  }

  spawnParticle(x, y, vx, vy, size, life, r, g, b) {
    let i = this.pCount;
    if (i >= this.maxParticles) {
      i = (Math.random() * this.maxParticles) | 0;
    } else {
      this.pCount++;
    }
    this.px[i] = x;
    this.py[i] = y;
    this.pvx[i] = vx;
    this.pvy[i] = vy;
    this.psize[i] = size;
    this.plife[i] = life;
    this.pmax[i] = life;
    this.pr[i] = r;
    this.pg[i] = g;
    this.pb[i] = b;
  }

  spawnBurst(x, y, count, speed, r, g, b, size = 1.6, life = 0.45) {
    for (let i = 0; i < count; i++) {
      const a = Math.random() * Math.PI * 2;
      const sp = speed * (0.35 + Math.random() * 0.9);
      this.spawnParticle(
        x, y,
        Math.cos(a) * sp,
        Math.sin(a) * sp,
        size * (0.7 + Math.random() * 0.7),
        life * (0.6 + Math.random() * 0.6),
        r, g, b,
      );
    }
  }

  spawnRing(x, y, maxR, life, r, g, b) {
    let i = this.rCount;
    if (i >= this.maxRings) {
      i = (Math.random() * this.maxRings) | 0;
    } else {
      this.rCount++;
    }
    this.rx[i] = x;
    this.ry[i] = y;
    this.rr[i] = 1;
    this.rmaxR[i] = maxR;
    this.rlife[i] = life;
    this.rmaxL[i] = life;
    this.rcr[i] = r;
    this.rcg[i] = g;
    this.rcb[i] = b;
  }

  spawnBeam(x0, y0, x1, y1, width, life, r, g, b) {
    let i = this.bCount;
    if (i >= this.maxBeams) {
      i = (Math.random() * this.maxBeams) | 0;
    } else {
      this.bCount++;
    }
    this.bx0[i] = x0;
    this.by0[i] = y0;
    this.bx1[i] = x1;
    this.by1[i] = y1;
    this.bw[i] = width;
    this.blife[i] = life;
    this.bmaxL[i] = life;
    this.bcr[i] = r;
    this.bcg[i] = g;
    this.bcb[i] = b;
  }

  update(dt) {
    this.shake = Math.max(0, this.shake - dt * 18);

    // Particles
    const drag = Math.pow(0.08, dt);
    let i = 0;
    while (i < this.pCount) {
      const life = this.plife[i] - dt;
      if (life <= 0) {
        const last = this.pCount - 1;
        this.px[i] = this.px[last];
        this.py[i] = this.py[last];
        this.pvx[i] = this.pvx[last];
        this.pvy[i] = this.pvy[last];
        this.psize[i] = this.psize[last];
        this.plife[i] = this.plife[last];
        this.pmax[i] = this.pmax[last];
        this.pr[i] = this.pr[last];
        this.pg[i] = this.pg[last];
        this.pb[i] = this.pb[last];
        this.pCount = last;
        continue;
      }
      this.plife[i] = life;
      this.px[i] += this.pvx[i] * dt;
      this.py[i] += this.pvy[i] * dt;
      this.pvx[i] *= drag;
      this.pvy[i] *= drag;
      i++;
    }

    // Rings
    i = 0;
    while (i < this.rCount) {
      const life = this.rlife[i] - dt;
      if (life <= 0) {
        const last = this.rCount - 1;
        this.rx[i] = this.rx[last];
        this.ry[i] = this.ry[last];
        this.rr[i] = this.rr[last];
        this.rmaxR[i] = this.rmaxR[last];
        this.rlife[i] = this.rlife[last];
        this.rmaxL[i] = this.rmaxL[last];
        this.rcr[i] = this.rcr[last];
        this.rcg[i] = this.rcg[last];
        this.rcb[i] = this.rcb[last];
        this.rCount = last;
        continue;
      }
      this.rlife[i] = life;
      const p = 1 - life / this.rmaxL[i];
      this.rr[i] = this.rmaxR[i] * (1 - Math.pow(1 - p, 2.5));
      i++;
    }

    // Beams
    i = 0;
    while (i < this.bCount) {
      const life = this.blife[i] - dt;
      if (life <= 0) {
        const last = this.bCount - 1;
        this.bx0[i] = this.bx0[last];
        this.by0[i] = this.by0[last];
        this.bx1[i] = this.bx1[last];
        this.by1[i] = this.by1[last];
        this.bw[i] = this.bw[last];
        this.blife[i] = this.blife[last];
        this.bmaxL[i] = this.bmaxL[last];
        this.bcr[i] = this.bcr[last];
        this.bcg[i] = this.bcg[last];
        this.bcb[i] = this.bcb[last];
        this.bCount = last;
        continue;
      }
      this.blife[i] = life;
      i++;
    }
  }
}

import {
  WORLD_W, WORLD_H, TOTAL_PIXELS,
  CHUNK_SIZE, CHUNKS_X, CHUNKS_Y, TOTAL_CHUNKS,
  FOG_CELL, FOG_W, FOG_H,
  MAT, MATERIAL_META, MAT_COLORS, RELIC_PALETTE,
  FLAG_POISONED, FLAG_DAMAGED, FLAG_SPECIAL_COLOR, FLAG_REVEALED_EDGE,
} from './constants.js';
import { mulberry32, hash2D, fbm2D } from './rng.js';
import { getRelicTemplates, getSilverStatues } from './relics.js';

export class World {
  constructor(seed) {
    this.seed = seed >>> 0;
    this.width = WORLD_W;
    this.height = WORLD_H;

    // Flat typed arrays for 10,240,000 pixels (~41 MB total)
    this.mat = new Uint8Array(TOTAL_PIXELS);
    this.hp = new Uint16Array(TOTAL_PIXELS);
    this.shade = new Uint8Array(TOTAL_PIXELS);
    this.flags = new Uint8Array(TOTAL_PIXELS);

    // Fog of war / exploration visibility (200x200 bytes = 40 KB)
    this.fog = new Uint8Array(FOG_W * FOG_H);
    this.fogDirty = true;
    this.exploredCells = 0;

    // Chunk dirty tracking for fast GPU upload + delta saves
    this.chunkDirty = new Uint8Array(TOTAL_CHUNKS);
    this.chunkModified = new Uint8Array(TOTAL_CHUNKS); // for compact delta saving
    this.dirtyChunkList = [];

    // Reusable 128x128 RGBA scratch buffer (64 KB) for uploading dirty chunks
    this.chunkRGBA = new Uint8Array(CHUNK_SIZE * CHUNK_SIZE * 4);

    // Poison simulation (active infected indices + remaining life in seconds)
    this.maxPoison = 12000;
    this.poisonIdx = new Uint32Array(60000);
    this.poisonLife = new Float32Array(60000);
    this.poisonCount = 0;
    this.poisonTickAccum = 0;
    this.poisonDamage = 4.0;
    this.poisonSpreadRadius = 2;
    this.poisonDuration = 4.0;

    // World entities & stats
    this.totalMineable = 0;
    this.destroyedCount = 0;
    this.goldenX = 0;
    this.goldenY = 0;
    this.goldenFound = false;

    this.upgradePixels = []; // { x, y, collected, kind, label }
    this.relics = [];        // { id, name, lore, reward, cx, cy, w, h, totalPixels, revealedPixels, discovered }
    this.relicIndexMap = new Map(); // pixelIndex -> relic array index
    this.statues = [];       // Indestructible silver mystery statues

    // Event callback for game hooks (resource gain, particles, discovery, golden pixel)
    this.onPixelDestroyed = null;
    this.onUpgradePixel = null;
    this.onRelicDiscovered = null;
    this.onGoldenPixel = null;

    this.generate(this.seed);
  }

  generate(seed) {
    this.seed = seed >>> 0;
    const rand = mulberry32(this.seed);

    this.mat.fill(MAT.AIR);
    this.hp.fill(0);
    this.shade.fill(128);
    this.flags.fill(0);
    this.fog.fill(0);
    this.exploredCells = 0;
    this.chunkDirty.fill(1);
    this.chunkModified.fill(0);
    this.dirtyChunkList.length = 0;
    for (let i = 0; i < TOTAL_CHUNKS; i++) this.dirtyChunkList.push(i);

    this.poisonCount = 0;
    this.destroyedCount = 0;
    this.goldenFound = false;
    this.upgradePixels = [];
    this.relics = [];
    this.relicIndexMap.clear();
    this.statues = [];

    const cx = WORLD_W >> 1;
    const cy = WORLD_H >> 1;
    const maxDist = Math.hypot(cx, cy);

    // Precompute low-res noise grid (160x160, bilinearly sampled) so generating 10.24M pixels takes ~120ms!
    const N = 160;
    const biomeNoise = new Float32Array((N + 1) * (N + 1));
    const veinNoise = new Float32Array((N + 1) * (N + 1));
    const caveNoise = new Float32Array((N + 1) * (N + 1));
    for (let gy = 0; gy <= N; gy++) {
      for (let gx = 0; gx <= N; gx++) {
        const k = gy * (N + 1) + gx;
        biomeNoise[k] = fbm2D(gx * 0.065, gy * 0.065, this.seed + 17, 3);
        veinNoise[k] = fbm2D(gx * 0.14, gy * 0.14, this.seed + 911, 2);
        caveNoise[k] = fbm2D(gx * 0.11, gy * 0.11, this.seed + 4219, 2);
      }
    }

    const sampleGrid = (grid, x, y) => {
      const fx = (x / WORLD_W) * N;
      const fy = (y / WORLD_H) * N;
      const ix = fx | 0;
      const iy = fy | 0;
      const tx = fx - ix;
      const ty = fy - iy;
      const k = iy * (N + 1) + ix;
      const a = grid[k];
      const b = grid[k + 1];
      const c = grid[k + (N + 1)];
      const d = grid[k + (N + 1) + 1];
      const top = a + (b - a) * tx;
      const bot = c + (d - c) * tx;
      return top + (bot - top) * ty;
    };

    const borderThickness = 8;
    // Dramatic organic horizontal-ish cavern at spawn like the reference!
    const startRx = 34;
    const startRy = 20;

    let mineable = 0;
    const matArr = this.mat;
    const hpArr = this.hp;
    const shadeArr = this.shade;
    const sSeed = this.seed;

    for (let y = 0; y < WORLD_H; y++) {
      const dy = y - cy;
      const rowOffset = y * WORLD_W;
      const isYBorder = y < borderThickness || y >= WORLD_H - borderThickness;
      for (let x = 0; x < WORLD_W; x++) {
        const idx = rowOffset + x;
        if (isYBorder || x < borderThickness || x >= WORLD_W - borderThickness) {
          matArr[idx] = MAT.BORDER;
          hpArr[idx] = 65535;
          shadeArr[idx] = 128;
          continue;
        }

        const dx = x - cx;
        // Organic winding starter tunnel around the glowing white spawn core
        const ang = Math.atan2(dy, dx);
        const wobble = Math.sin(ang * 4 + 0.6) * 5 + Math.cos(ang * 7 - 0.3) * 2.5;
        const ellip = (dx * dx) / ((startRx + wobble) * (startRx + wobble)) + (dy * dy) / ((startRy + wobble * 0.6) * (startRy + wobble * 0.6));
        if (ellip < 1.0) {
          matArr[idx] = MAT.AIR;
          hpArr[idx] = 0;
          continue;
        }

        const distRatio = Math.sqrt(dx * dx + dy * dy) / maxDist;
        const bN = sampleGrid(biomeNoise, x, y);
        const vN = sampleGrid(veinNoise, x, y);
        const cN = sampleGrid(caveNoise, x, y);

        // Occasional natural air pockets further out
        if (distRatio > 0.10 && cN > 0.79 && cN < 0.845) {
          matArr[idx] = MAT.AIR;
          hpArr[idx] = 0;
          continue;
        }

        // Fast deterministic per-pixel hash for mosaic hit-tier mixing!
        let ph = (x * 374761393 + y * 668265263 + sSeed) | 0;
        ph = ((ph ^ (ph >>> 13)) * 1274126177) | 0;
        const r = ((ph ^ (ph >>> 16)) >>> 0) / 4294967296;

        // Vivid rainbow durability mosaic — rich multi-colour mix right from spawn, escalating outward!
        const depth = distRatio * 1.15 + (bN - 0.5) * 0.42 + (vN - 0.5) * 0.34 + (r - 0.5) * 0.52;
        let m;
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

        // Crisp shade variation keeps every block distinct while preserving vivid tier colour
        const sh = (118 + (r * 36)) | 0;

        matArr[idx] = m;
        hpArr[idx] = MATERIAL_META[m].hp;
        shadeArr[idx] = sh;
        mineable++;
      }
    }

    // Place crisp starter emerald & cobalt accent blocks right around spawn cavern
    for (let i = 0; i < 6; i++) {
      const ang = (i / 6) * Math.PI * 2 + rand() * 0.4;
      const px = Math.round(cx + Math.cos(ang) * (startRx + 8));
      const py = Math.round(cy + Math.sin(ang) * (startRy + 6));
      this._paintCluster(px, py, 2 + (rand() * 2) | 0, i % 2 === 0 ? MAT.TIER_5 : MAT.TIER_4, rand);
    }

    // Place 28 handcrafted hidden relics deterministically across biomes
    const templates = getRelicTemplates();
    const placedCenters = [];
    for (let i = 0; i < templates.length; i++) {
      const tpl = templates[i];
      let rx = 0;
      let ry = 0;
      for (let attempt = 0; attempt < 40; attempt++) {
        const ang = rand() * Math.PI * 2;
        const rad = (tpl.minR + rand() * (tpl.maxR - tpl.minR)) * (WORLD_W * 0.46);
        rx = Math.round(cx + Math.cos(ang) * rad);
        ry = Math.round(cy + Math.sin(ang) * rad);
        if (rx < 40 || rx > WORLD_W - 40 || ry < 40 || ry > WORLD_H - 40) continue;
        let ok = true;
        for (const pc of placedCenters) {
          if (Math.hypot(rx - pc[0], ry - pc[1]) < 150) {
            ok = false;
            break;
          }
        }
        if (ok) break;
      }
      placedCenters.push([rx, ry]);

      const { w, h, pixels } = tpl.sprite;
      const ox = rx - (w >> 1);
      const oy = ry - (h >> 1);
      const relicArrIdx = this.relics.length;

      // Subtle contrasting stone halo frame around relic (so discovering it pops!)
      for (let py = oy - 2; py < oy + h + 2; py++) {
        for (let px = ox - 2; px < ox + w + 2; px++) {
          if (px < borderThickness || py < borderThickness || px >= WORLD_W - borderThickness || py >= WORLD_H - borderThickness) continue;
          const idx = py * WORLD_W + px;
          if (this.mat[idx] === MAT.AIR) {
            this.mat[idx] = MAT.OBSIDIAN;
            this.hp[idx] = 10;
            this.shade[idx] = 90;
          }
        }
      }

      for (const [sx, sy, palIdx] of pixels) {
        const px = ox + sx;
        const py = oy + sy;
        const idx = py * WORLD_W + px;
        this.mat[idx] = MAT.RELIC;
        this.hp[idx] = MATERIAL_META[MAT.RELIC].hp;
        this.shade[idx] = palIdx;
        this.flags[idx] |= FLAG_SPECIAL_COLOR;
        this.relicIndexMap.set(idx, relicArrIdx);
      }

      this.relics.push({
        id: tpl.id,
        name: tpl.name,
        lore: tpl.lore,
        reward: tpl.reward,
        cx: rx,
        cy: ry,
        ox, oy, w, h,
        totalPixels: pixels.length,
        revealedPixels: 0,
        discovered: false,
      });
    }

    // Place indestructible Silver Mystery Statues (balls bounce off them as you excavate around them!)
    const silverShades = [0, 70, 115, 160, 205];
    const statueTemplates = getSilverStatues();
    for (let i = 0; i < statueTemplates.length; i++) {
      const tpl = statueTemplates[i];
      let sx = 0;
      let sy = 0;
      for (let attempt = 0; attempt < 40; attempt++) {
        const ang = rand() * Math.PI * 2;
        const rad = (tpl.minR + rand() * (tpl.maxR - tpl.minR)) * (WORLD_W * 0.46);
        sx = Math.round(cx + Math.cos(ang) * rad);
        sy = Math.round(cy + Math.sin(ang) * rad);
        if (sx < 40 || sx > WORLD_W - 40 || sy < 40 || sy > WORLD_H - 40) continue;
        let ok = true;
        for (const pc of placedCenters) {
          if (Math.hypot(sx - pc[0], sy - pc[1]) < 90) {
            ok = false;
            break;
          }
        }
        if (ok) break;
      }
      placedCenters.push([sx, sy]);

      const { w, h, pixels } = tpl.sprite;
      const ox = sx - (w >> 1);
      const oy = sy - (h >> 1);
      for (const [pxOff, pyOff, palIdx] of pixels) {
        const px = ox + pxOff;
        const py = oy + pyOff;
        if (px < borderThickness || py < borderThickness || px >= WORLD_W - borderThickness || py >= WORLD_H - borderThickness) continue;
        const idx = py * WORLD_W + px;
        if (this.mat[idx] !== MAT.AIR && MATERIAL_META[this.mat[idx]]?.mineable) {
          mineable--;
        }
        this.mat[idx] = MAT.SILVER;
        this.hp[idx] = 65535;
        this.shade[idx] = silverShades[palIdx] || 132;
        this.flags[idx] = 0;
      }
      this.statues.push({ id: tpl.id, name: tpl.name, cx: sx, cy: sy, w, h });
    }

    // Place 110 special Upgrade-Pixels across progressive rings (guaranteed first few nearby!)
    const upgradeKinds = [
      { kind: 'damage', label: '+10% Global Damage' },
      { kind: 'speed', label: '+8% Global Speed' },
      { kind: 'value', label: '+15% Pixel Value' },
      { kind: 'poison', label: '+Poison Power & Cap' },
      { kind: 'blast', label: '+Blast & Smash Radius' },
      { kind: 'cap', label: '+75 Max Ball Capacity' },
      { kind: 'bonus', label: 'Resource Cache' },
    ];

    // Guaranteed early discovery within ~30-55 pixels of spawn cavern!
    for (let i = 0; i < 4; i++) {
      const ang = (i / 4) * Math.PI * 2 + 0.35 + rand() * 0.4;
      const ux = Math.round(cx + Math.cos(ang) * (startRx + 24 + rand() * 18));
      const uy = Math.round(cy + Math.sin(ang) * (startRy + 20 + rand() * 16));
      this._placeUpgradePixel(ux, uy, i === 0 ? { kind: 'unlock_hint', label: 'Discovery Surge (+200 Pixels & +10% Damage)' } : upgradeKinds[i % upgradeKinds.length]);
    }

    for (let i = 0; i < 106; i++) {
      const ang = rand() * Math.PI * 2;
      const radFactor = 0.08 + Math.pow(rand(), 0.72) * 0.84;
      const ux = Math.round(cx + Math.cos(ang) * (radFactor * WORLD_W * 0.46));
      const uy = Math.round(cy + Math.sin(ang) * (radFactor * WORLD_H * 0.46));
      if (ux < 24 || uy < 24 || ux >= WORLD_W - 24 || uy >= WORLD_H - 24) continue;
      if (this.mat[uy * WORLD_W + ux] === MAT.RELIC) continue;
      this._placeUpgradePixel(ux, uy, upgradeKinds[i % upgradeKinds.length]);
    }

    // Place EXACTLY ONE hidden Golden Pixel!
    // Positioned at 48%–86% of world radius (genuinely deep & mysterious, never outside border)
    const gAng = rand() * Math.PI * 2;
    const gRad = (0.48 + rand() * 0.38) * (WORLD_W * 0.46);
    this.goldenX = Math.max(40, Math.min(WORLD_W - 40, Math.round(cx + Math.cos(gAng) * gRad)));
    this.goldenY = Math.max(40, Math.min(WORLD_H - 40, Math.round(cy + Math.sin(gAng) * gRad)));

    // Wrap the Golden Pixel in a tiny poetic 3x3 reinforced shrine so breaking through feels awesome
    for (let dy = -3; dy <= 3; dy++) {
      for (let dx = -3; dx <= 3; dx++) {
        if (dx === 0 && dy === 0) continue;
        const dist = Math.abs(dx) + Math.abs(dy);
        const idx = (this.goldenY + dy) * WORLD_W + (this.goldenX + dx);
        if (dist <= 3) {
          this.mat[idx] = MAT.AMBER_VEIN;
          this.hp[idx] = 28;
          this.shade[idx] = 175;
        }
      }
    }
    const gIdx = this.goldenY * WORLD_W + this.goldenX;
    this.mat[gIdx] = MAT.GOLDEN;
    this.hp[gIdx] = MATERIAL_META[MAT.GOLDEN].hp;
    this.shade[gIdx] = 255;
    this.flags[gIdx] = 0;

    // Guarantee exact mineable count
    this.totalMineable = mineable;

    // Reveal the starting cavern & gentle margin in fog of war
    this.revealCircle(cx, cy, startRx + 18);

    // Precompute edge highlights around starting cavern
    for (let y = cy - startRy - 14; y <= cy + startRy + 14; y++) {
      for (let x = cx - startRx - 14; x <= cx + startRx + 14; x++) {
        if (this.mat[y * WORLD_W + x] === MAT.AIR) {
          this._markNeighborEdges(x, y);
        }
      }
    }
  }

  _paintCluster(cx, cy, r, material, rand) {
    const meta = MATERIAL_META[material];
    for (let dy = -r; dy <= r; dy++) {
      for (let dx = -r; dx <= r; dx++) {
        if (dx * dx + dy * dy > r * r * (0.65 + rand() * 0.5)) continue;
        const x = cx + dx;
        const y = cy + dy;
        if (x < 10 || y < 10 || x >= WORLD_W - 10 || y >= WORLD_H - 10) continue;
        const idx = y * WORLD_W + x;
        if (this.mat[idx] !== MAT.AIR && this.mat[idx] !== MAT.BORDER && this.mat[idx] !== MAT.GOLDEN) {
          this.mat[idx] = material;
          this.hp[idx] = meta.hp;
          this.shade[idx] = 145 + ((rand() * 55) | 0);
        }
      }
    }
  }

  _placeUpgradePixel(x, y, info) {
    const idx = y * WORLD_W + x;
    this.mat[idx] = MAT.UPGRADE;
    this.hp[idx] = MATERIAL_META[MAT.UPGRADE].hp;
    this.shade[idx] = 255;
    this.flags[idx] = 0;
    // Small sparkling 3x3 cross of rare crystal around upgrade pixel so it catches the eye!
    const dirs = [[1, 0], [-1, 0], [0, 1], [0, -1]];
    for (const [dx, dy] of dirs) {
      const ni = (y + dy) * WORLD_W + (x + dx);
      if (this.mat[ni] !== MAT.AIR && this.mat[ni] !== MAT.BORDER && this.mat[ni] !== MAT.UPGRADE && this.mat[ni] !== MAT.GOLDEN) {
        this.mat[ni] = MAT.RARE_CRYSTAL;
        this.hp[ni] = 8;
        this.shade[ni] = 190;
      }
    }
    this.upgradePixels.push({ x, y, idx, collected: false, kind: info.kind, label: info.label });
  }

  markChunkDirty(cx, cy) {
    if (cx < 0 || cy < 0 || cx >= CHUNKS_X || cy >= CHUNKS_Y) return;
    const cIdx = cy * CHUNKS_X + cx;
    if (!this.chunkDirty[cIdx]) {
      this.chunkDirty[cIdx] = 1;
      this.dirtyChunkList.push(cIdx);
    }
  }

  markPixelDirty(x, y) {
    this.markChunkDirty(x >> 7, y >> 7);
  }

  _markNeighborEdges(x, y) {
    if (x > 1) {
      const i = y * WORLD_W + (x - 1);
      if (this.mat[i] !== MAT.AIR) this.flags[i] |= FLAG_REVEALED_EDGE;
    }
    if (x < WORLD_W - 2) {
      const i = y * WORLD_W + (x + 1);
      if (this.mat[i] !== MAT.AIR) this.flags[i] |= FLAG_REVEALED_EDGE;
    }
    if (y > 1) {
      const i = (y - 1) * WORLD_W + x;
      if (this.mat[i] !== MAT.AIR) this.flags[i] |= FLAG_REVEALED_EDGE;
    }
    if (y < WORLD_H - 2) {
      const i = (y + 1) * WORLD_W + x;
      if (this.mat[i] !== MAT.AIR) this.flags[i] |= FLAG_REVEALED_EDGE;
    }
  }

  isSolid(x, y) {
    if (x < 0 || y < 0 || x >= WORLD_W || y >= WORLD_H) return true;
    return this.mat[(y | 0) * WORLD_W + (x | 0)] !== MAT.AIR;
  }

  revealCircle(wx, wy, radius) {
    const fx0 = Math.max(0, ((wx - radius) / FOG_CELL) | 0);
    const fx1 = Math.min(FOG_W - 1, ((wx + radius) / FOG_CELL) | 0);
    const fy0 = Math.max(0, ((wy - radius) / FOG_CELL) | 0);
    const fy1 = Math.min(FOG_H - 1, ((wy + radius) / FOG_CELL) | 0);
    const r2 = (radius / FOG_CELL + 0.5) * (radius / FOG_CELL + 0.5);
    const fcx = wx / FOG_CELL;
    const fcy = wy / FOG_CELL;

    let changed = false;
    for (let fy = fy0; fy <= fy1; fy++) {
      const dy = fy - fcy;
      const row = fy * FOG_W;
      for (let fx = fx0; fx <= fx1; fx++) {
        const dx = fx - fcx;
        const d2 = dx * dx + dy * dy;
        if (d2 <= r2) {
          const i = row + fx;
          const prev = this.fog[i];
          if (prev < 255) {
            if (prev === 0) this.exploredCells++;
            const val = d2 < r2 * 0.65 ? 255 : Math.max(prev, Math.min(255, ((1 - d2 / r2) * 520) | 0));
            if (val > prev) {
              this.fog[i] = val;
              changed = true;
            }
          }
        }
      }
    }
    if (changed) this.fogDirty = true;
  }

  damagePixel(x, y, dmg, sourceType = 0, valueBonus = 1.0, silent = false) {
    const ix = x | 0;
    const iy = y | 0;
    if (ix < 0 || iy < 0 || ix >= WORLD_W || iy >= WORLD_H) return 0;

    const idx = iy * WORLD_W + ix;
    const m = this.mat[idx];
    if (m === MAT.AIR || m === MAT.BORDER || m === MAT.SILVER) return 0;

    const curHp = this.hp[idx];
    // Handle fractional damage cleanly via exact expected-value rounding so low DPS never stalls at 1 HP
    const effDmg = dmg < 1 ? (Math.random() < dmg ? 1 : 0) : dmg;
    if (effDmg === 0) return 1;
    if (effDmg >= curHp) {
      // DESTROY PIXEL
      this.mat[idx] = MAT.AIR;
      this.hp[idx] = 0;
      this.flags[idx] = 0;
      this.destroyedCount++;

      const cx = ix >> 7;
      const cy = iy >> 7;
      const cIdx = cy * CHUNKS_X + cx;
      this.chunkModified[cIdx] = 1;
      this.markChunkDirty(cx, cy);
      this._markNeighborEdges(ix, iy);
      if ((ix & 127) <= 1) this.markChunkDirty(cx - 1, cy);
      if ((ix & 127) >= 126) this.markChunkDirty(cx + 1, cy);
      if ((iy & 127) <= 1) this.markChunkDirty(cx, cy - 1);
      if ((iy & 127) >= 126) this.markChunkDirty(cx, cy + 1);

      // Reveal nearby fog
      if ((this.destroyedCount & 3) === 0 || m >= MAT.RARE_CRYSTAL) {
        this.revealCircle(ix, iy, 36);
      }

      const meta = MATERIAL_META[m];
      const baseVal = meta.value * valueBonus;
      const baseXp = meta.xp || 1;

      if (m === MAT.UPGRADE) {
        const up = this.upgradePixels.find((u) => u.idx === idx && !u.collected);
        if (up) {
          up.collected = true;
          if (this.onUpgradePixel) this.onUpgradePixel(up);
        }
      } else if (m === MAT.RELIC) {
        const rIdx = this.relicIndexMap.get(idx);
        if (rIdx !== undefined) {
          const relic = this.relics[rIdx];
          if (relic && !relic.discovered) {
            relic.revealedPixels++;
            if (relic.revealedPixels >= Math.max(3, Math.ceil(relic.totalPixels * 0.18))) {
              relic.discovered = true;
              if (this.onRelicDiscovered) this.onRelicDiscovered(relic);
            }
          }
        }
      } else if (m === MAT.GOLDEN && !this.goldenFound) {
        this.goldenFound = true;
        if (this.onGoldenPixel) this.onGoldenPixel(ix, iy);
      }

      if (this.onPixelDestroyed) {
        this.onPixelDestroyed(ix, iy, m, baseVal, sourceType, silent, baseXp);
      }
      return 2; // destroyed
    } else {
      // Partial damage
      const intDmg = Math.floor(effDmg + (Math.random() < (effDmg % 1) ? 1 : 0));
      if (intDmg >= curHp) {
        return this.damagePixel(x, y, curHp, sourceType, valueBonus, silent);
      }
      const newHp = curHp - intDmg;
      if (newHp !== curHp) {
        this.hp[idx] = newHp;
        this.flags[idx] |= FLAG_DAMAGED;
        this.markPixelDirty(ix, iy);
      }
      return 1; // damaged
    }
  }

  damageCircle(cx, cy, radius, dmg, sourceType = 0, valueBonus = 1.0, silent = false) {
    const r = Math.ceil(radius);
    const r2 = radius * radius;
    const x0 = Math.max(8, (cx - r) | 0);
    const x1 = Math.min(WORLD_W - 9, (cx + r) | 0);
    const y0 = Math.max(8, (cy - r) | 0);
    const y1 = Math.min(WORLD_H - 9, (cy + r) | 0);

    let destroyed = 0;
    for (let y = y0; y <= y1; y++) {
      const dy = y - cy;
      const dy2 = dy * dy;
      for (let x = x0; x <= x1; x++) {
        const dx = x - cx;
        const d2 = dx * dx + dy2;
        if (d2 <= r2) {
          const falloff = 1 - (Math.sqrt(d2) / (radius + 0.5)) * 0.35;
          if (this.damagePixel(x, y, dmg * falloff, sourceType, valueBonus, silent || destroyed > 8) === 2) {
            destroyed++;
          }
        }
      }
    }
    this.revealCircle(cx, cy, radius + 34);
    return destroyed;
  }

  applyPoison(x, y, duration = this.poisonDuration) {
    const ix = x | 0;
    const iy = y | 0;
    if (ix < 8 || iy < 8 || ix >= WORLD_W - 8 || iy >= WORLD_H - 8) return;
    if (this.poisonCount >= this.maxPoison || this.poisonCount >= this.poisonIdx.length) return;
    const idx = iy * WORLD_W + ix;
    const m = this.mat[idx];
    if (m === MAT.AIR || m === MAT.BORDER || m === MAT.SILVER) return;
    if (this.flags[idx] & FLAG_POISONED) return;

    this.flags[idx] |= FLAG_POISONED;
    this.poisonIdx[this.poisonCount] = idx;
    this.poisonLife[this.poisonCount] = duration;
    this.poisonCount++;
    this.markPixelDirty(ix, iy);
  }

  updatePoison(dt, valueBonus = 1.0) {
    if (this.poisonCount === 0) return 0;
    this.poisonTickAccum += dt;
    if (this.poisonTickAccum < 0.08) return 0;
    const step = this.poisonTickAccum;
    this.poisonTickAccum = 0;

    let destroyed = 0;
    const dmg = this.poisonDamage * step;
    const spreadRad = this.poisonSpreadRadius;
    const maxP = Math.min(this.maxPoison, this.poisonIdx.length);
    const budget = Math.min(this.poisonCount, 1200);

    // Rotate through active poisoned pixels efficiently for zero spikes
    let i = 0;
    let processed = 0;
    while (i < this.poisonCount && processed < budget) {
      const idx = this.poisonIdx[i];
      const m = this.mat[idx];
      if (m === MAT.AIR || m === MAT.BORDER || m === MAT.SILVER) {
        this._removePoisonAt(i);
        continue;
      }

      const x = idx % WORLD_W;
      const y = (idx / WORLD_W) | 0;
      const life = this.poisonLife[i] - step;

      // Try spreading to a random neighbor
      if (this.poisonCount < maxP && Math.random() < 0.22) {
        const dx = ((Math.random() * (spreadRad * 2 + 1)) | 0) - spreadRad;
        const dy = ((Math.random() * (spreadRad * 2 + 1)) | 0) - spreadRad;
        if (dx !== 0 || dy !== 0) {
          this.applyPoison(x + dx, y + dy, this.poisonDuration * 0.85);
        }
      }

      const res = this.damagePixel(x, y, dmg, 3, valueBonus, true);
      if (res === 2) {
        destroyed++;
        this._removePoisonAt(i);
        continue;
      }

      if (life <= 0) {
        this.flags[idx] &= ~FLAG_POISONED;
        this.markPixelDirty(x, y);
        this._removePoisonAt(i);
        continue;
      }

      this.poisonLife[i] = life;
      i++;
      processed++;
    }
    return destroyed;
  }

  _removePoisonAt(i) {
    const last = this.poisonCount - 1;
    this.poisonIdx[i] = this.poisonIdx[last];
    this.poisonLife[i] = this.poisonLife[last];
    this.poisonCount = last;
  }

  // Build RGBA pixels for a single 128x128 chunk into reusable scratch buffer
  // Alpha channel encodes special shader hints:
  //   255 = normal solid pixel
  //   250 = damaged pixel
  //   240 = poisoned pixel
  //   230 = upgrade pixel (animated magenta-cyan pulse)
  //   220 = golden pixel (animated golden radiance!)
  //   210 = rare crystal / amber sparkle
  //   0   = air
  buildChunkRGBA(cIdx) {
    const cx = cIdx % CHUNKS_X;
    const cy = (cIdx / CHUNKS_X) | 0;
    const x0 = cx * CHUNK_SIZE;
    const y0 = cy * CHUNK_SIZE;

    const rgba = this.chunkRGBA;
    const matArr = this.mat;
    const shadeArr = this.shade;
    const flagArr = this.flags;

    let out = 0;
    for (let ly = 0; ly < CHUNK_SIZE; ly++) {
      const rowOffset = (y0 + ly) * WORLD_W + x0;
      for (let lx = 0; lx < CHUNK_SIZE; lx++) {
        const idx = rowOffset + lx;
        const m = matArr[idx];
        if (m === MAT.AIR) {
          rgba[out] = 0;
          rgba[out + 1] = 0;
          rgba[out + 2] = 0;
          rgba[out + 3] = 0;
          out += 4;
          continue;
        }

        const fl = flagArr[idx];
        const wx = x0 + lx;
        const wy = y0 + ly;
        const exposed = (fl & FLAG_REVEALED_EDGE) !== 0;

        // Pixels hidden behind other pixels are rendered in a neutral gradient of darkness
        // so their colour type cannot be seen until the blocks in front are broken.
        if (!exposed && m !== MAT.BORDER && m !== MAT.UPGRADE && m !== MAT.GOLDEN) {
          const nearEdge =
            (wx > 0 && (flagArr[idx - 1] & FLAG_REVEALED_EDGE)) ||
            (wx < WORLD_W - 1 && (flagArr[idx + 1] & FLAG_REVEALED_EDGE)) ||
            (wy > 0 && (flagArr[idx - WORLD_W] & FLAG_REVEALED_EDGE)) ||
            (wy < WORLD_H - 1 && (flagArr[idx + WORLD_W] & FLAG_REVEALED_EDGE));
          if (nearEdge) {
            rgba[out] = 14;
            rgba[out + 1] = 22;
            rgba[out + 2] = 25;
            rgba[out + 3] = 255;
          } else {
            rgba[out] = 4;
            rgba[out + 1] = 10;
            rgba[out + 2] = 12;
            rgba[out + 3] = 255;
          }
          out += 4;
          continue;
        }

        let r, g, b, a = 255;

        if (fl & FLAG_SPECIAL_COLOR) {
          const pal = RELIC_PALETTE[shadeArr[idx] & 15] || RELIC_PALETTE[0];
          r = pal[0];
          g = pal[1];
          b = pal[2];
        } else {
          const base = MAT_COLORS[m];
          const s = shadeArr[idx] / 128;
          r = Math.min(255, (base[0] * s) | 0);
          g = Math.min(255, (base[1] * s) | 0);
          b = Math.min(255, (base[2] * s) | 0);
        }

        if (fl & FLAG_POISONED) {
          r = (r * 0.3 + 22) | 0;
          g = Math.min(255, (g * 0.38 + 185) | 0);
          b = (b * 0.3 + 42) | 0;
          a = 240;
        } else if (fl & FLAG_DAMAGED) {
          const curHp = this.hp[idx];
          const maxHp = Math.max(1, MATERIAL_META[m].hp);
          const ratio = Math.max(0.28, curHp / maxHp);
          r = (r * (0.48 + ratio * 0.52)) | 0;
          g = (g * (0.48 + ratio * 0.52)) | 0;
          b = (b * (0.48 + ratio * 0.52)) | 0;
          a = 250;
        }

        if (m === MAT.UPGRADE) {
          r = 188; g = 56; b = 224; a = 255;
        } else if (m === MAT.GOLDEN) {
          r = 236; g = 198; b = 38; a = 255;
        }

        rgba[out] = r;
        rgba[out + 1] = g;
        rgba[out + 2] = b;
        rgba[out + 3] = a;
        out += 4;
      }
    }
    return { cx, cy, rgba };
  }

  getExplorePercent() {
    return (this.exploredCells / (FOG_W * FOG_H)) * 100;
  }

  getDestroyedPercent() {
    return this.totalMineable > 0 ? (this.destroyedCount / this.totalMineable) * 100 : 0;
  }

  // Export compact delta save for modified chunks (only 2 KB per modified chunk!)
  exportModifiedChunks() {
    const chunks = [];
    for (let cIdx = 0; cIdx < TOTAL_CHUNKS; cIdx++) {
      if (!this.chunkModified[cIdx]) continue;
      const cx = cIdx % CHUNKS_X;
      const cy = (cIdx / CHUNKS_X) | 0;
      const x0 = cx * CHUNK_SIZE;
      const y0 = cy * CHUNK_SIZE;
      const bitset = new Uint8Array((CHUNK_SIZE * CHUNK_SIZE) >> 3); // 2048 bytes
      let bit = 0;
      for (let ly = 0; ly < CHUNK_SIZE; ly++) {
        const row = (y0 + ly) * WORLD_W + x0;
        for (let lx = 0; lx < CHUNK_SIZE; lx++) {
          if (this.mat[row + lx] === MAT.AIR) {
            bitset[bit >> 3] |= 1 << (bit & 7);
          }
          bit++;
        }
      }
      chunks.push({ cIdx, bitset });
    }
    return chunks;
  }

  applyModifiedChunks(chunks, fogData) {
    if (Array.isArray(chunks)) {
      let restoredDestroyed = 0;
      for (const { cIdx, bitset } of chunks) {
        const cx = cIdx % CHUNKS_X;
        const cy = (cIdx / CHUNKS_X) | 0;
        const x0 = cx * CHUNK_SIZE;
        const y0 = cy * CHUNK_SIZE;
        let bit = 0;
        for (let ly = 0; ly < CHUNK_SIZE; ly++) {
          const row = (y0 + ly) * WORLD_W + x0;
          for (let lx = 0; lx < CHUNK_SIZE; lx++) {
            const isAir = (bitset[bit >> 3] >> (bit & 7)) & 1;
            if (isAir) {
              const idx = row + lx;
              if (this.mat[idx] !== MAT.AIR && this.mat[idx] !== MAT.BORDER) {
                this.mat[idx] = MAT.AIR;
                this.hp[idx] = 0;
                this.flags[idx] = 0;
                restoredDestroyed++;
              }
            }
            bit++;
          }
        }
        this.chunkModified[cIdx] = 1;
        this.markChunkDirty(cx, cy);
      }
      this.destroyedCount = restoredDestroyed;
    }

    if (fogData && fogData.length === this.fog.length) {
      this.fog.set(fogData);
      let exp = 0;
      for (let i = 0; i < this.fog.length; i++) if (this.fog[i] > 0) exp++;
      this.exploredCells = exp;
      this.fogDirty = true;
    }
  }
}

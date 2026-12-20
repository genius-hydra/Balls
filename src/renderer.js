import * as PIXI from '../node_modules/pixi.js/dist/pixi.min.mjs';
import {
  WORLD_W, WORLD_H, CHUNK_SIZE, CHUNKS_X, CHUNKS_Y, TOTAL_CHUNKS,
  FOG_W, BALL_DEFS, MAT, MAT_COLORS,
} from './constants.js';

function createBallCircleTexture() {
  const size = 32;
  const c = document.createElement('canvas');
  c.width = size;
  c.height = size;
  const ctx = c.getContext('2d');
  const cx = size * 0.5;
  const r = size * 0.46;

  // Clean muted solid ball with subtle edge shading, no inner shapes
  const grad = ctx.createRadialGradient(cx, cx, r * 0.25, cx, cx, r);
  grad.addColorStop(0, 'rgba(218, 218, 218, 1)');
  grad.addColorStop(0.75, 'rgba(202, 202, 202, 1)');
  grad.addColorStop(1, 'rgba(148, 148, 148, 1)');

  ctx.beginPath();
  ctx.arc(cx, cx, r, 0, Math.PI * 2);
  ctx.fillStyle = grad;
  ctx.fill();

  return PIXI.Texture.from(c);
}

export class Renderer {
  constructor(canvas, minimapCanvas, world) {
    this.canvas = canvas;
    this.minimapCanvas = minimapCanvas;
    this.minimapCtx = minimapCanvas ? minimapCanvas.getContext('2d') : null;
    this.minimapImg = this.minimapCtx
      ? this.minimapCtx.createImageData(minimapCanvas.width, minimapCanvas.height)
      : null;

    this.world = world;
    this.viewW = window.innerWidth;
    this.viewH = window.innerHeight;
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.minimapTimer = 0;

    this.ready = false;
    this.chunks = new Array(TOTAL_CHUNKS).fill(null);
    this.ballSprites = [];
    this.ballTints = BALL_DEFS.map((d) => parseInt(d.hex.slice(1), 16));

    this.app = new PIXI.Application();
    this._initPromise = this._initPixi();
  }

  async _initPixi() {
    await this.app.init({
      canvas: this.canvas,
      width: this.viewW,
      height: this.viewH,
      resolution: this.dpr,
      autoDensity: true,
      backgroundColor: 0x030a0c,
      antialias: false,
      preference: 'webgl',
    });

    this.camera = new PIXI.Container();
    this.app.stage.addChild(this.camera);

    this.worldLayer = new PIXI.Container();
    this.coreGfx = new PIXI.Graphics();
    this.fxGfx = new PIXI.Graphics();
    this.ballsLayer = new PIXI.Container();
    this.partGfx = new PIXI.Graphics();

    this.camera.addChild(this.worldLayer);
    this.camera.addChild(this.coreGfx);
    this.camera.addChild(this.fxGfx);
    this.camera.addChild(this.ballsLayer);
    this.camera.addChild(this.partGfx);

    // Subtle white square spawn core at world center
    this.coreGfx.rect(WORLD_W * 0.5 - 0.9, WORLD_H * 0.5 - 0.9, 1.8, 1.8).fill(0xd8e2ec);

    this.ballTex = createBallCircleTexture();
    this.ready = true;
    this.syncAllChunks();
  }

  setWorld(world) {
    this.world = world;
    this.syncAllChunks();
  }

  syncAllChunks() {
    this.world.dirtyChunkList.length = 0;
    for (let i = 0; i < TOTAL_CHUNKS; i++) {
      this.world.chunkDirty[i] = 1;
      this.world.dirtyChunkList.push(i);
    }
  }

  resize(w, h, dpr) {
    this.viewW = Math.max(1, w);
    this.viewH = Math.max(1, h);
    this.dpr = dpr;
    if (this.ready && this.app.renderer) {
      this.app.renderer.resize(this.viewW, this.viewH, dpr);
    }
  }

  _ensureChunk(cIdx) {
    let entry = this.chunks[cIdx];
    if (entry) return entry;

    const rgba = new Uint8Array(CHUNK_SIZE * CHUNK_SIZE * 4);
    const source = new PIXI.BufferImageSource({
      resource: rgba,
      width: CHUNK_SIZE,
      height: CHUNK_SIZE,
      scaleMode: 'nearest',
    });
    const texture = new PIXI.Texture({ source });
    const sprite = new PIXI.Sprite(texture);
    const cx = cIdx % CHUNKS_X;
    const cy = (cIdx / CHUNKS_X) | 0;
    sprite.position.set(cx * CHUNK_SIZE, cy * CHUNK_SIZE);
    this.worldLayer.addChild(sprite);

    entry = { sprite, source, rgba };
    this.chunks[cIdx] = entry;
    return entry;
  }

  _flushDirtyChunks() {
    const world = this.world;
    if (world.dirtyChunkList.length === 0) return;

    for (let i = 0; i < world.dirtyChunkList.length; i++) {
      const cIdx = world.dirtyChunkList[i];
      const out = world.buildChunkRGBA(cIdx);
      const entry = this._ensureChunk(cIdx);
      entry.rgba.set(out.rgba);
      entry.source.update();
      world.chunkDirty[cIdx] = 0;
    }
    world.dirtyChunkList.length = 0;
  }

  render(camX, camY, zoom, _timeSec, physics, particles) {
    if (!this.ready) return;

    this._flushDirtyChunks();

    let cx = camX;
    let cy = camY;
    if (particles && particles.shake > 0.01) {
      cx += (Math.random() - 0.5) * particles.shake * 0.7;
      cy += (Math.random() - 0.5) * particles.shake * 0.7;
    }

    this.camera.position.set(this.viewW * 0.5, this.viewH * 0.5);
    this.camera.scale.set(zoom);
    this.camera.pivot.set(cx, cy);

    const halfW = this.viewW / (2 * zoom) + 4;
    const halfH = this.viewH / (2 * zoom) + 4;
    const minCX = Math.max(0, ((cx - halfW) / CHUNK_SIZE) | 0);
    const maxCX = Math.min(CHUNKS_X - 1, ((cx + halfW) / CHUNK_SIZE) | 0);
    const minCY = Math.max(0, ((cy - halfH) / CHUNK_SIZE) | 0);
    const maxCY = Math.min(CHUNKS_Y - 1, ((cy + halfH) / CHUNK_SIZE) | 0);

    // Cull offscreen chunk sprites
    for (let cIdx = 0; cIdx < TOTAL_CHUNKS; cIdx++) {
      const entry = this.chunks[cIdx];
      if (!entry) continue;
      const gx = cIdx % CHUNKS_X;
      const gy = (cIdx / CHUNKS_X) | 0;
      entry.sprite.visible = gx >= minCX && gx <= maxCX && gy >= minCY && gy <= maxCY;
    }

    // Rings & Laser Beams
    const fx = this.fxGfx;
    fx.clear();
    if (particles) {
      for (let i = 0; i < particles.rCount; i++) {
        const lifeRatio = particles.rlife[i] / particles.rmaxL[i];
        const rad = particles.rmaxR[i] * (1 - lifeRatio * 0.85);
        const col = (particles.rcr[i] << 16) | (particles.rcg[i] << 8) | particles.rcb[i];
        fx.circle(particles.rx[i], particles.ry[i], rad)
          .stroke({ width: Math.max(0.25, 1.5 / zoom), color: col, alpha: lifeRatio * 0.75 });
      }
      for (let i = 0; i < particles.bCount; i++) {
        const alpha = particles.blife[i] / particles.bmaxL[i];
        const col = (particles.bcr[i] << 16) | (particles.bcg[i] << 8) | particles.bcb[i];
        fx.moveTo(particles.bx0[i], particles.by0[i])
          .lineTo(particles.bx1[i], particles.by1[i])
          .stroke({ width: Math.max(0.25, particles.bw[i] * 0.35), color: col, alpha: alpha * 0.9 });
      }
    }

    // Balls via pooled PixiJS Sprites
    let visCount = 0;
    const n = physics.count;
    const minDrawRad = 1.5 / Math.max(0.18, zoom);
    for (let i = 0; i < n; i++) {
      const bx = physics.x[i];
      const by = physics.y[i];
      if (Math.abs(bx - cx) > halfW + 12 || Math.abs(by - cy) > halfH + 12) continue;

      let sp = this.ballSprites[visCount];
      if (!sp) {
        sp = new PIXI.Sprite(this.ballTex);
        sp.anchor.set(0.5);
        this.ballsLayer.addChild(sp);
        this.ballSprites.push(sp);
      }
      const d = Math.max(physics.radius[i], minDrawRad) * 2;
      sp.visible = true;
      sp.position.set(bx, by);
      sp.width = d;
      sp.height = d;
      sp.tint = this.ballTints[physics.type[i]] ?? 0xd8dee8;
      visCount++;
    }
    for (let i = visCount; i < this.ballSprites.length; i++) {
      this.ballSprites[i].visible = false;
    }

    // Pixel destruction particles
    const pg = this.partGfx;
    pg.clear();
    if (particles && particles.pCount > 0) {
      const minSz = 1.0 / Math.max(0.25, zoom);
      for (let i = 0; i < particles.pCount; i++) {
        const sz = Math.max(particles.psize[i] * 0.35, minSz);
        const alpha = particles.plife[i] / particles.pmax[i];
        const col = (particles.pr[i] << 16) | (particles.pg[i] << 8) | particles.pb[i];
        pg.rect(particles.px[i] - sz * 0.5, particles.py[i] - sz * 0.5, sz, sz)
          .fill({ color: col, alpha });
      }
    }

    this.app.renderer.render(this.app.stage);
  }

  renderMinimap(dt, camX, camY, zoom, viewW, viewH) {
    if (!this.minimapCtx || !this.minimapImg) return;
    this.minimapTimer += dt;
    if (this.minimapTimer < 0.25) return;
    this.minimapTimer = 0;

    const ctx = this.minimapCtx;
    const mw = this.minimapCanvas.width;
    const mh = this.minimapCanvas.height;
    const data = this.minimapImg.data;
    const world = this.world;

    let o = 0;
    for (let my = 0; my < mh; my++) {
      const wy = ((my / mh) * WORLD_H) | 0;
      const fy = ((wy / 16) | 0) * FOG_W;
      const wRow = wy * WORLD_W;
      for (let mx = 0; mx < mw; mx++) {
        const wx = ((mx / mw) * WORLD_W) | 0;
        const fog = world.fog[fy + ((wx / 16) | 0)];
        if (fog === 0) {
          data[o] = 10; data[o + 1] = 13; data[o + 2] = 22; data[o + 3] = 255;
        } else {
          const m = world.mat[wRow + wx];
          if (m === MAT.AIR) {
            data[o] = 24; data[o + 1] = 32; data[o + 2] = 48; data[o + 3] = 255;
          } else {
            const c = MAT_COLORS[m];
            const f = 0.35 + (fog / 255) * 0.65;
            data[o] = (c[0] * f) | 0;
            data[o + 1] = (c[1] * f) | 0;
            data[o + 2] = (c[2] * f) | 0;
            data[o + 3] = 255;
          }
        }
        o += 4;
      }
    }
    ctx.putImageData(this.minimapImg, 0, 0);

    ctx.fillStyle = '#fde68a';
    for (const r of world.relics) {
      if (!r.discovered) continue;
      ctx.fillRect((r.cx / WORLD_W) * mw - 1.5, (r.cy / WORLD_H) * mh - 1.5, 3, 3);
    }

    if (world.goldenFound) {
      ctx.fillStyle = '#facc15';
      ctx.beginPath();
      ctx.arc((world.goldenX / WORLD_W) * mw, (world.goldenY / WORLD_H) * mh, 4, 0, Math.PI * 2);
      ctx.fill();
    }

    const rw = (viewW / zoom / WORLD_W) * mw;
    const rh = (viewH / zoom / WORLD_H) * mh;
    const rx = (camX / WORLD_W) * mw - rw * 0.5;
    const ry = (camY / WORLD_H) * mh - rh * 0.5;
    ctx.strokeStyle = 'rgba(255,255,255,0.9)';
    ctx.lineWidth = 1.2;
    ctx.strokeRect(rx, ry, Math.max(3, rw), Math.max(3, rh));
  }
}

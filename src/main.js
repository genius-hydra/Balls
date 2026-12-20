import {
  WORLD_W, WORLD_H, TOTAL_PIXELS,
  BALL_DEFS, BALL_TYPE, DOCK_ORDER, ACHIEVEMENTS, MAT, MAT_COLORS,
} from './constants.js';
import { hashSeed, formatSeed } from './rng.js';
import { World } from './world.js';
import { ParticlePool } from './particles.js';
import { PhysicsSystem } from './physics.js';
import { Renderer } from './renderer.js';
import { AudioEngine } from './audio.js';
import { Economy, formatNum } from './economy.js';
import { AchievementManager } from './achievements.js';
import { saveGameState, loadGameState, clearGameState, exportSaveJSON, importSaveJSON } from './save.js';
import { SkillTreePanel } from './ui/SkillTreePanel.js';

const $ = (id) => document.getElementById(id);

class GameApp {
  constructor() {
    this.canvas = $('gameCanvas');
    this.aimCanvas = $('aimCanvas');
    this.aimCtx = this.aimCanvas.getContext('2d');
    this.minimapCanvas = $('minimapCanvas');

    this.settings = { master: 0.7, music: 0.35, sfx: 0.6, muted: false };
    this.audio = new AudioEngine();
    this.economy = new Economy();
    this.particles = new ParticlePool();

    this.skillTreeOpen = false;
    this.selectedBall = BALL_TYPE.STANDARD;
    this.skillTree = new SkillTreePanel(this.economy, {
      onPurchase: (node) => {
        this.audio.unlock();
        this.audio.playBuy();
        this.toast('upgrade', node.name, node.desc);
        this._renderDocks();
        this._updateHUD();
      },
      onClose: () => this._toggleSkillTree(false),
    });

    this.achievements = new AchievementManager((ach) => {
      this.toast('info', `★ ${ach.name}`);
      this.audio.playDiscovery(false);
    });

    this.seed = hashSeed(Math.floor(Math.random() * 1e9));
    this.world = new World(this.seed);
    this.physics = new PhysicsSystem(this.world, this.particles, this.economy, this.audio);
    this.renderer = new Renderer(this.canvas, this.minimapCanvas, this.world);

    this._bindWorldCallbacks();

    // Start zoomed in so every pixel block is crisp & chunky (1.75x larger than balls)
    this.camX = WORLD_W * 0.5;
    this.camY = WORLD_H * 0.5;
    this.zoom = 18;
    this.targetZoom = 18;

    this.started = false;
    this.paused = false;
    this.playTime = 0;
    this.saveTimer = 0;
    this.uiTimer = 0;

    this.keys = new Set();
    this.draggingPan = false;
    this.draggingMinimap = false;
    this.pointerDown = false;
    this.lastPX = 0;
    this.lastPY = 0;
    this.pointerWorldX = this.camX;
    this.pointerWorldY = this.camY;
    this.aim = { active: false, startX: 0, startY: 0, curX: 0, curY: 0, ballType: BALL_TYPE.STANDARD, valid: false };

    this.physics.syncCountsToEconomy(this.camX, this.camY);

    this._handleResize();
    this._bindEvents();
    this._renderDocks();
    this._updateHUD();

    loadGameState().then((saved) => {
      if (saved && saved.seed) {
        this._pendingSave = saved;
        $('btnContinue').classList.remove('hidden');
      }
    });

    this.lastTime = performance.now();
    requestAnimationFrame((now) => this._loop(now));
  }

  _bindWorldCallbacks() {
    this.economy.onMilestone = (pts) => {
      this.audio.playDiscovery(false);
      this.toast('upgrade', `+${pts} ✦`);
      if (this.skillTreeOpen) this.skillTree.updateStates();
    };
    this.economy.onBallUnlocked = (tid) => {
      const def = BALL_DEFS[tid];
      if (!def) return;
      this.physics.spawnBall(tid, WORLD_W * 0.5, WORLD_H * 0.5);
      this.toast('upgrade', `Unlocked ${def.name}`);
      this._renderDocks();
    };

    this.world.onPixelDestroyed = (x, y, mat, baseVal, _src, silent) => {
      const rareBoost = mat >= MAT.TIER_7 && mat <= MAT.TIER_11 ? this.economy.getRareValueMult() : 1.0;
      this.economy.addPixels(baseVal * rareBoost);
      this.economy.checkMilestone(this.world.destroyedCount);
      const revealMult = this.economy.getFogRevealMult();
      if (revealMult > 1.05 && (this.world.destroyedCount & 7) === 0) {
        this.world.revealCircle(x, y, 28 * revealMult);
      }
      if (!silent && Math.random() < 0.65) {
        const c = MAT_COLORS[mat] || [200, 200, 200];
        this.particles.spawnBurst(x, y, mat >= MAT.TIER_6 ? 4 : 2, 46, c[0], c[1], c[2], 0.55, 0.28);
      }
    };

    this.world.onUpgradePixel = (up) => {
      const beforeGuide = this.economy.guidingBalls;
      this.economy.applyUpgradePixelBonus(up);
      this.particles.spawnRing(up.x, up.y, 26, 0.55, 216, 90, 255);
      this.particles.spawnBurst(up.x, up.y, 16, 75, 224, 90, 255, 0.8, 0.5);
      this.particles.addShake(1.8);
      this.audio.playDiscovery(true);
      this.toast('upgrade', this.economy.guidingBalls > beforeGuide ? 'Shard Block (+2 ✦, +1 Compass)' : 'Shard Block (+2 ✦)');
      this._renderDocks();
      if (this.skillTreeOpen) this.skillTree.updateStates();
    };

    this.world.onRelicDiscovered = (relic) => {
      this.economy.relicsFound++;
      this.economy.relicStars++;
      const reward = Math.round(relic.reward * this.economy.getRelicRewardMult());
      this.economy.addRawBonus(reward);
      this.particles.spawnRing(relic.cx, relic.cy, 38, 0.75, 255, 216, 48);
      this.particles.spawnBurst(relic.cx, relic.cy, 24, 90, 255, 216, 48, 0.9, 0.7);
      this.audio.playDiscovery(true);
      this.toast('relic', `${relic.name} (+${formatNum(reward)})`);
    };

    this.world.onGoldenPixel = (x, y) => {
      this.economy.addRawBonus(1000000);
      this.particles.spawnRing(x, y, 160, 2.0, 255, 216, 48);
      this.particles.spawnBurst(x, y, 150, 180, 255, 216, 48, 1.4, 2.2);
      this.particles.addShake(8);
      this.audio.playGoldenFinale();
      this.camX = x;
      this.camY = y;
      this.targetZoom = 12;
      this._showGoldenFinale();
      this.saveNow(true);
    };
  }

  _showGoldenFinale() {
    const mins = Math.floor(this.playTime / 60);
    const secs = Math.floor(this.playTime % 60);
    $('goldenStats').innerHTML = `
      <div>SEED<b>${formatSeed(this.seed)}</b></div>
      <div>TIME<b>${mins}m ${secs}s</b></div>
      <div>BLOCKS<b>${formatNum(this.world.destroyedCount)}</b></div>
      <div>BALLS<b>${this.physics.count}</b></div>
    `;
    $('goldenModal').classList.remove('hidden');
  }

  _toggleSkillTree(force) {
    this.skillTreeOpen = force !== undefined ? force : !this.skillTreeOpen;
    const modal = $('skillTreeModal');
    modal.classList.toggle('hidden', !this.skillTreeOpen);
    if (this.skillTreeOpen) {
      this.skillTree.mount(modal);
    } else {
      this.skillTree._cleanup();
    }
  }

  _renderDocks() {
    const left = $('leftDock');
    const right = $('rightDock');
    const tip = $('dockTooltip');
    left.innerHTML = '';
    right.innerHTML = '';

    for (const tid of DOCK_ORDER) {
      const def = BALL_DEFS[tid];
      if (!def) continue;
      const unlocked = !!this.economy.unlocked[tid];

      if (!unlocked) {
        const dot = document.createElement('div');
        dot.className = 'locked-dot';
        dot.title = `${def.name} — Unlock in Skill Tree`;
        left.appendChild(dot);
        continue;
      }

      const cost = this.economy.getBallCost(tid, 1);
      const afford = this.economy.pixels >= cost;
      const box = document.createElement('div');
      box.className = `dock-slot ${afford ? '' : 'cant-afford'} ${this.selectedBall === tid ? 'selected' : ''}`;
      box.style.setProperty('--sc', def.hex);
      box.innerHTML = `<div class="orb"></div><div class="cost">${formatNum(cost)}<i>♦</i></div>`;

      box.addEventListener('click', () => {
        this.audio.unlock();
        this.selectedBall = tid;
        this._renderDocks();
      });

      box.addEventListener('pointerenter', (e) => {
        tip.innerHTML = `<b style="color:${def.hex}">${def.name}</b>${def.desc}<br>Owned: ${this.economy.owned[tid]} · DMG: ${this.economy.getBallDamage(tid).toFixed(1)}`;
        tip.classList.remove('hidden');
        tip.style.left = `${e.clientX + 16}px`;
        tip.style.top = `${e.clientY - 6}px`;
      });
      box.addEventListener('pointermove', (e) => {
        tip.style.left = `${e.clientX + 16}px`;
        tip.style.top = `${e.clientY - 6}px`;
      });
      box.addEventListener('pointerleave', () => tip.classList.add('hidden'));

      left.appendChild(box);
    }

    // Right edge: compact active count boxes for owned balls + limited Guiding Ball slot
    for (const tid of DOCK_ORDER) {
      const owned = this.economy.owned[tid];
      if (owned <= 0 && tid !== this.selectedBall) continue;
      const def = BALL_DEFS[tid];
      const rbox = document.createElement('div');
      rbox.className = `right-slot ${this.selectedBall === tid ? 'selected' : ''}`;
      rbox.style.setProperty('--sc', def.hex);
      rbox.innerHTML = `<span class="cnt">${owned}</span><div class="orb"></div>`;
      rbox.addEventListener('click', () => {
        this.selectedBall = tid;
        this._renderDocks();
      });
      right.appendChild(rbox);
    }

    // Guiding Ball (Compass) limited slot on right dock
    const gDef = BALL_DEFS[BALL_TYPE.GUIDING];
    const gCount = this.economy.guidingBalls;
    const gBox = document.createElement('div');
    gBox.className = `right-slot ${this.selectedBall === BALL_TYPE.GUIDING ? 'selected' : ''} ${gCount <= 0 ? 'cant-afford' : ''}`;
    gBox.style.setProperty('--sc', gDef.hex);
    gBox.innerHTML = `<span class="cnt">${gCount}</span><div class="orb"></div>`;
    gBox.addEventListener('click', () => {
      this.selectedBall = BALL_TYPE.GUIDING;
      this._renderDocks();
    });
    gBox.addEventListener('pointerenter', (e) => {
      tip.innerHTML = `<b style="color:${gDef.hex}">${gDef.name}</b>${gDef.desc}<br>Stock: ${gCount} / ${this.economy.maxGuidingBalls}`;
      tip.classList.remove('hidden');
      tip.style.left = `${e.clientX - 180}px`;
      tip.style.top = `${e.clientY - 6}px`;
    });
    gBox.addEventListener('pointerleave', () => tip.classList.add('hidden'));
    right.appendChild(gBox);
  }

  _updateHUD() {
    $('statPixels').textContent = Math.floor(this.economy.pixels).toLocaleString();
    $('statSkillPoints').textContent = this.economy.skillPoints;
    $('statRelicStars').textContent = this.economy.relicStars;

    const broken = this.world.destroyedCount;
    const pct = Math.min(100, (broken / 10_000_000) * 100);
    $('levelFill').style.width = `${pct.toFixed(3)}%`;
    $('levelXP').textContent = `${broken.toLocaleString()} / 10,000,000`;
    $('minimapCoords').textContent = `${Math.round(this.camX)}, ${Math.round(this.camY)}`;

    // Lightweight affordability update on left square slots
    const slots = document.querySelectorAll('#leftDock .dock-slot');
    let si = 0;
    for (const tid of DOCK_ORDER) {
      if (!this.economy.unlocked[tid]) continue;
      const el = slots[si++];
      if (!el) break;
      const cost = this.economy.getBallCost(tid, 1);
      const afford = this.economy.pixels >= cost;
      el.classList.toggle('cant-afford', !afford);
    }

    if (this.skillTreeOpen) this.skillTree.updateStates();
  }

  _renderCodexModal() {
    const comp = this.economy.getSkillCompletion();
    const sonarOn = this.economy.getSkillBonus('sonar') > 0 && !this.world.goldenFound;
    let sonarLine = 'Locked (Unlock in Skill Tree)';
    if (this.world.goldenFound) sonarLine = 'DISCOVERED';
    else if (sonarOn) {
      const d = Math.hypot(this.camX - this.world.goldenX, this.camY - this.world.goldenY);
      const pct = Math.max(0, Math.min(100, Math.round((1 - d / (WORLD_W * 0.72)) * 100)));
      sonarLine = `${pct}% (${pct > 80 ? 'SCORCHING' : pct > 55 ? 'WARM' : 'COLD'})`;
    }

    let html = `
      <div class="stat-row"><span>Blocks Destroyed</span><b>${this.world.destroyedCount.toLocaleString()} / ${TOTAL_PIXELS.toLocaleString()}</b></div>
      <div class="stat-row"><span>Explored</span><b>${this.world.getExplorePercent().toFixed(2)}%</b></div>
      <div class="stat-row"><span>Pixels / Sec</span><b>${formatNum(this.economy.pps)}/s</b></div>
      <div class="stat-row"><span>Active Balls</span><b>${this.physics.count}</b></div>
      <div class="stat-row"><span>Skill Nodes</span><b>${comp.cur} / ${comp.max}</b></div>
      <div class="stat-row"><span>Resonance</span><b>${sonarLine}</b></div>
      <div class="stat-row"><span>Seed</span><b>${formatSeed(this.seed)}</b></div>
      <div class="codex-sec">BALLS</div>
    `;
    for (const def of BALL_DEFS) {
      const u = !!this.economy.unlocked[def.id];
      html += `<div class="codex-row ${u ? 'found' : ''}"><span style="color:${u ? def.hex : '#556270'}">${u ? def.name : '???'}</span><span>${u ? `DMG ${this.economy.getBallDamage(def.id).toFixed(1)} · x${this.economy.owned[def.id]}` : 'Locked'}</span></div>`;
    }
    html += `<div class="codex-sec">RELICS (${this.economy.relicsFound} / ${this.world.relics.length})</div>`;
    for (const r of this.world.relics) {
      html += `<div class="codex-row ${r.discovered ? 'found' : ''}"><span>${r.discovered ? r.name : '???'}</span><span>${r.discovered ? 'Found' : 'Hidden'}</span></div>`;
    }
    html += `<div class="codex-sec">ACHIEVEMENTS (${this.achievements.unlocked.size} / ${ACHIEVEMENTS.length})</div>`;
    for (const a of ACHIEVEMENTS) {
      const done = this.achievements.unlocked.has(a.id);
      html += `<div class="codex-row ${done ? 'found' : ''}"><span>${done ? '★ ' : ''}${a.name}</span><span>${a.desc}</span></div>`;
    }
    $('codexBody').innerHTML = html;
  }

  _loadNewSeed(seedInput) {
    this.seed = hashSeed(seedInput);
    this.world = new World(this.seed);
    this._bindWorldCallbacks();
    this.economy.reset();
    this.particles = new ParticlePool();
    this.physics = new PhysicsSystem(this.world, this.particles, this.economy, this.audio);
    this.renderer.setWorld(this.world);
    this.achievements.deserialize([]);
    this.playTime = 0;
    this.camX = WORLD_W * 0.5;
    this.camY = WORLD_H * 0.5;
    this.zoom = 11.5;
    this.targetZoom = 11.5;
    this.physics.syncCountsToEconomy(this.camX, this.camY);
    this._renderDocks();
    this._updateHUD();
  }

  _applyLoadedSave(saved) {
    this.seed = saved.seed >>> 0;
    this.world = new World(this.seed);
    this._bindWorldCallbacks();
    this.world.applyModifiedChunks(saved.chunks, saved.fog);
    this.world.goldenFound = !!saved.goldenFound;
    if (Array.isArray(saved.relicsDiscovered)) {
      saved.relicsDiscovered.forEach((id) => {
        const r = this.world.relics.find((x) => x.id === id);
        if (r) r.discovered = true;
      });
    }
    if (Array.isArray(saved.upgradesCollected)) {
      const set = new Set(saved.upgradesCollected);
      this.world.upgradePixels.forEach((u) => { if (set.has(u.idx)) u.collected = true; });
    }
    this.economy.deserialize(saved.economy);
    this.achievements.deserialize(saved.achievements);
    this.playTime = saved.playTime || 0;
    this.particles = new ParticlePool();
    this.physics = new PhysicsSystem(this.world, this.particles, this.economy, this.audio);
    this.renderer.setWorld(this.world);
    this.camX = saved.camX ?? WORLD_W * 0.5;
    this.camY = saved.camY ?? WORLD_H * 0.5;
    this.zoom = saved.zoom ?? 11.5;
    this.targetZoom = this.zoom;
    if (Array.isArray(saved.balls)) {
      for (const b of saved.balls) this.physics.spawnBall(b[0], b[1], b[2]);
    }
    this.physics.syncCountsToEconomy(WORLD_W * 0.5, WORLD_H * 0.5);
    this._renderDocks();
    this._updateHUD();
  }

  _buildSavePayload() {
    const balls = [];
    for (let i = 0; i < Math.min(this.physics.count, 1500); i++) {
      balls.push([this.physics.type[i], Math.round(this.physics.x[i]), Math.round(this.physics.y[i])]);
    }
    return {
      version: 2,
      seed: this.seed,
      playTime: this.playTime,
      camX: this.camX,
      camY: this.camY,
      zoom: this.zoom,
      goldenFound: this.world.goldenFound,
      economy: this.economy.serialize(),
      achievements: this.achievements.serialize(),
      relicsDiscovered: this.world.relics.filter((r) => r.discovered).map((r) => r.id),
      upgradesCollected: this.world.upgradePixels.filter((u) => u.collected).map((u) => u.idx),
      fog: this.world.fog,
      chunks: this.world.exportModifiedChunks(),
      balls,
      savedAt: Date.now(),
    };
  }

  async saveNow(silent = false) {
    const ok = await saveGameState(this._buildSavePayload());
    if (!silent && ok) this.toast('info', 'Saved');
  }

  toast(kind, title) {
    const wrap = $('toasts');
    const el = document.createElement('div');
    el.className = `toast ${kind}`;
    el.textContent = title;
    wrap.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transition = 'opacity 0.3s';
      setTimeout(() => el.remove(), 320);
    }, 2800);
  }

  _handleResize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.renderer.resize(window.innerWidth, window.innerHeight, dpr);
    this.aimCanvas.width = Math.max(1, Math.floor(window.innerWidth * dpr));
    this.aimCanvas.height = Math.max(1, Math.floor(window.innerHeight * dpr));
    this.aimCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  _screenToWorld(sx, sy) {
    return [
      (sx - window.innerWidth * 0.5) / this.zoom + this.camX,
      (sy - window.innerHeight * 0.5) / this.zoom + this.camY,
    ];
  }

  _worldToScreen(wx, wy) {
    return [
      (wx - this.camX) * this.zoom + window.innerWidth * 0.5,
      (wy - this.camY) * this.zoom + window.innerHeight * 0.5,
    ];
  }

  _bindEvents() {
    window.addEventListener('resize', () => this._handleResize());

    $('btnStartNew').addEventListener('click', () => {
      this.audio.unlock();
      this.started = true;
      $('welcomeOverlay').classList.add('hidden');
    });
    $('btnContinue').addEventListener('click', () => {
      this.audio.unlock();
      if (this._pendingSave) this._applyLoadedSave(this._pendingSave);
      this.started = true;
      $('welcomeOverlay').classList.add('hidden');
    });

    $('btnSkillTree').addEventListener('click', () => {
      this.audio.unlock();
      this._toggleSkillTree();
    });
    $('btnCodex').addEventListener('click', () => {
      this._renderCodexModal();
      $('codexModal').classList.toggle('hidden');
    });
    $('btnCloseCodex').addEventListener('click', () => $('codexModal').classList.add('hidden'));
    $('btnMapToggle').addEventListener('click', () => $('minimapWrap').classList.toggle('hidden'));
    $('btnCloseMap').addEventListener('click', () => $('minimapWrap').classList.add('hidden'));
    $('btnPause').addEventListener('click', () => this._togglePause());
    $('btnSave').addEventListener('click', () => this.saveNow(false));
    $('btnMute').addEventListener('click', () => {
      this.audio.unlock();
      this.settings.muted = !this.settings.muted;
      this.audio.setVolumes({ muted: this.settings.muted });
      $('btnMute').classList.toggle('active', this.settings.muted);
    });
    $('btnSettings').addEventListener('click', () => {
      $('seedInput').value = formatSeed(this.seed);
      $('settingsModal').classList.remove('hidden');
    });
    $('btnCloseSettings').addEventListener('click', () => $('settingsModal').classList.add('hidden'));

    ['volMaster', 'volMusic', 'volSfx'].forEach((id) => {
      $(id).addEventListener('input', () => {
        this.audio.unlock();
        this.settings.master = Number($('volMaster').value);
        this.settings.music = Number($('volMusic').value);
        this.settings.sfx = Number($('volSfx').value);
        this.audio.setVolumes(this.settings);
      });
    });

    $('btnApplySeed').addEventListener('click', async () => {
      await clearGameState();
      this._loadNewSeed($('seedInput').value.trim() || Math.floor(Math.random() * 1e9));
      $('settingsModal').classList.add('hidden');
      this.toast('info', `Seed ${formatSeed(this.seed)}`);
    });
    $('btnExportSave').addEventListener('click', () => {
      const json = exportSaveJSON(this._buildSavePayload());
      const blob = new Blob([json], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url; a.download = `10m-${formatSeed(this.seed)}.json`; a.click();
      URL.revokeObjectURL(url);
    });
    $('btnImportSave').addEventListener('click', () => $('importFileInput').click());
    $('importFileInput').addEventListener('change', async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        this._applyLoadedSave(importSaveJSON(await f.text()));
        $('settingsModal').classList.add('hidden');
        this.toast('info', 'Imported');
      } catch (err) { this.toast('info', String(err)); }
      e.target.value = '';
    });

    $('btnContinueEndless').addEventListener('click', () => $('goldenModal').classList.add('hidden'));
    $('btnPlayNewSeed').addEventListener('click', () => {
      $('goldenModal').classList.add('hidden');
      this._loadNewSeed(Math.floor(Math.random() * 1e9));
    });

    // Canvas interaction: left-drag places & throws a ball; right/middle/shift-drag pans
    this.canvas.addEventListener('contextmenu', (e) => e.preventDefault());
    this.canvas.addEventListener('pointerdown', (e) => {
      this.audio.unlock();
      this.pointerDown = true;
      this.lastPX = e.clientX;
      this.lastPY = e.clientY;
      const [wx, wy] = this._screenToWorld(e.clientX, e.clientY);
      this.pointerWorldX = wx; this.pointerWorldY = wy;
      if (e.button === 1 || e.button === 2 || e.shiftKey) {
        this.draggingPan = true;
      } else if (e.button === 0 && this.started && !this.skillTreeOpen) {
        const ballType = this.selectedBall;
        const canAfford = ballType === BALL_TYPE.GUIDING
          ? this.economy.guidingBalls > 0
          : this.economy.pixels >= this.economy.getBallCost(ballType, 1);
        const inOpenAir = wx >= 8 && wy >= 8 && wx < WORLD_W - 8 && wy < WORLD_H - 8 && !this.world.isSolid(wx, wy);
        this.aim = { active: true, startX: wx, startY: wy, curX: wx, curY: wy, ballType, valid: canAfford && inOpenAir, canAfford };
      }
    });
    window.addEventListener('pointermove', (e) => {
      const dx = e.clientX - this.lastPX;
      const dy = e.clientY - this.lastPY;
      this.lastPX = e.clientX;
      this.lastPY = e.clientY;
      const [wx, wy] = this._screenToWorld(e.clientX, e.clientY);
      this.pointerWorldX = wx; this.pointerWorldY = wy;
      if (this.aim.active) {
        this.aim.curX = wx;
        this.aim.curY = wy;
      }
      if (this.draggingPan) {
        this.camX -= dx / this.zoom;
        this.camY -= dy / this.zoom;
        this.camX = Math.max(0, Math.min(WORLD_W, this.camX));
        this.camY = Math.max(0, Math.min(WORLD_H, this.camY));
      }
      if (this.draggingMinimap) this._jumpFromMinimap(e);
    });
    window.addEventListener('pointerup', () => {
      if (this.aim.active) {
        if (this.aim.valid) this._throwBallFromAim();
        this.aim.active = false;
      }
      this.pointerDown = false;
      this.draggingPan = false;
      this.draggingMinimap = false;
    });
    this.canvas.addEventListener('wheel', (e) => {
      e.preventDefault();
      const factor = e.deltaY < 0 ? 1.18 : 1 / 1.18;
      this.targetZoom = Math.max(0.28, Math.min(26, this.targetZoom * factor));
    }, { passive: false });

    this.minimapCanvas.addEventListener('pointerdown', (e) => {
      this.draggingMinimap = true;
      this._jumpFromMinimap(e);
    });

    window.addEventListener('keydown', (e) => {
      if (e.target.tagName === 'INPUT') return;
      const k = e.key.toLowerCase();
      this.keys.add(k);
      if (k === 'u' || k === 'tab') { e.preventDefault(); this._toggleSkillTree(); }
      if (k === 'escape') {
        if (this.skillTreeOpen) this._toggleSkillTree(false);
        $('codexModal').classList.add('hidden');
        $('settingsModal').classList.add('hidden');
      }
      if (k === 'c') { this._renderCodexModal(); $('codexModal').classList.toggle('hidden'); }
      if (k === 'm') $('minimapWrap').classList.toggle('hidden');
      if (k === 'h') { this.camX = WORLD_W * 0.5; this.camY = WORLD_H * 0.5; }
      if (k === ' ') { e.preventDefault(); this._togglePause(); }
      if ((e.ctrlKey || e.metaKey) && k === 's') { e.preventDefault(); this.saveNow(false); }
    });
    window.addEventListener('keyup', (e) => this.keys.delete(e.key.toLowerCase()));
  }

  _jumpFromMinimap(e) {
    const rect = this.minimapCanvas.getBoundingClientRect();
    const nx = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width));
    const ny = Math.max(0, Math.min(1, (e.clientY - rect.top) / rect.height));
    this.camX = nx * WORLD_W;
    this.camY = ny * WORLD_H;
  }

  _togglePause() {
    this.paused = !this.paused;
    $('btnPause').classList.toggle('active', this.paused);
    $('btnPause').textContent = this.paused ? '>' : 'II';
  }

  _throwBallFromAim() {
    if (this.aim.ballType === BALL_TYPE.GUIDING) {
      if (this.economy.guidingBalls <= 0) return;
      this.economy.guidingBalls--;
    } else {
      const added = this.economy.buyBall(this.aim.ballType, 1);
      if (added <= 0) return;
    }

    const p = this.physics;
    const dx = this.aim.startX - this.aim.curX;
    const dy = this.aim.startY - this.aim.curY;
    const dist = Math.hypot(dx, dy);
    const baseSpeed = this.economy.getBallSpeed(this.aim.ballType);
    const forceMult = dist < 0.35 ? 1.0 : Math.min(2.4, 0.55 + dist / 6.5);
    const speed = baseSpeed * forceMult;

    let vx, vy;
    if (this.aim.ballType === BALL_TYPE.DIRECTIONAL) {
      if (dist < 0.35) {
        const axis = (Math.random() * 4) | 0;
        vx = axis === 0 ? speed : axis === 2 ? -speed : 0;
        vy = axis === 1 ? speed : axis === 3 ? -speed : 0;
      } else if (Math.abs(dx) >= Math.abs(dy)) {
        vx = (dx >= 0 ? 1 : -1) * speed;
        vy = 0;
      } else {
        vx = 0;
        vy = (dy >= 0 ? 1 : -1) * speed;
      }
    } else if (dist < 0.35) {
      const ang = Math.random() * Math.PI * 2;
      vx = Math.cos(ang) * speed;
      vy = Math.sin(ang) * speed;
    } else {
      vx = (dx / dist) * speed;
      vy = (dy / dist) * speed;
    }

    const idx = p.spawnBall(this.aim.ballType, this.aim.startX, this.aim.startY, vx, vy);
    if (idx >= 0) {
      p.vx[idx] = vx;
      p.vy[idx] = vy;
    }

    this.audio.playBuy();
    this._renderDocks();
    this._updateHUD();
  }

  _renderAimPreview() {
    const ctx = this.aimCtx;
    ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
    if (!this.aim.active || this.skillTreeOpen) return;

    const [sx0, sy0] = this._worldToScreen(this.aim.startX, this.aim.startY);
    const [sx1, sy1] = this._worldToScreen(this.aim.curX, this.aim.curY);
    const def = BALL_DEFS[this.aim.ballType] || BALL_DEFS[0];
    const col = this.aim.valid ? def.hex : '#f04848';
    const rad = Math.max(4, def.radius * this.zoom);

    ctx.save();
    ctx.strokeStyle = col;
    ctx.fillStyle = col;
    ctx.lineWidth = 1.8;

    // Ghost ball at placement point
    ctx.globalAlpha = this.aim.valid ? 0.55 : 0.35;
    ctx.beginPath();
    ctx.arc(sx0, sy0, rad, 0, Math.PI * 2);
    ctx.fill();
    ctx.globalAlpha = 0.9;
    ctx.stroke();

    // Slingshot pullback tether + opposite forward throw arrow
    const pullDx = sx1 - sx0;
    const pullDy = sy1 - sy0;
    const len = Math.hypot(pullDx, pullDy);
    if (this.aim.valid && len > 6) {
      // Pullback line (dim dashed)
      ctx.save();
      ctx.globalAlpha = 0.38;
      ctx.setLineDash([3, 4]);
      ctx.beginPath();
      ctx.moveTo(sx0, sy0);
      ctx.lineTo(sx1, sy1);
      ctx.stroke();
      ctx.restore();

      // Forward throw arrow (opposite direction)
      const tx = sx0 - pullDx;
      const ty = sy0 - pullDy;
      const ux = -pullDx / len;
      const uy = -pullDy / len;
      ctx.beginPath();
      ctx.moveTo(sx0, sy0);
      ctx.lineTo(tx, ty);
      ctx.stroke();

      const head = 8;
      ctx.beginPath();
      ctx.moveTo(tx, ty);
      ctx.lineTo(tx - ux * head - uy * (head * 0.55), ty - uy * head + ux * (head * 0.55));
      ctx.lineTo(tx - ux * head + uy * (head * 0.55), ty - uy * head - ux * (head * 0.55));
      ctx.closePath();
      ctx.fill();
    }
    ctx.restore();
  }

  _loop(now) {
    const dt = Math.min(0.05, Math.max(0.001, (now - this.lastTime) / 1000));
    this.lastTime = now;

    if (!this.skillTreeOpen) {
      const panSpeed = 520 / Math.max(0.3, this.zoom);
      if (this.keys.has('w') || this.keys.has('arrowup')) this.camY -= panSpeed * dt;
      if (this.keys.has('s') || this.keys.has('arrowdown')) this.camY += panSpeed * dt;
      if (this.keys.has('a') || this.keys.has('arrowleft')) this.camX -= panSpeed * dt;
      if (this.keys.has('d') || this.keys.has('arrowright')) this.camX += panSpeed * dt;
      this.camX = Math.max(0, Math.min(WORLD_W, this.camX));
      this.camY = Math.max(0, Math.min(WORLD_H, this.camY));
      this.zoom += (this.targetZoom - this.zoom) * Math.min(1, dt * 12);
    }

    if (!this.paused) {
      const hw = window.innerWidth / (2 * this.zoom);
      const hh = window.innerHeight / (2 * this.zoom);
      this.physics.update(dt, this.camX, this.camY, hw, hh);
      this.world.updatePoison(dt, this.economy.getBallValueMult(BALL_TYPE.POISON));
      this.particles.update(dt);
      this.economy.tickPPS(dt);
      if (this.started) {
        this.playTime += dt;
        this.achievements.check(dt, {
          destroyed: this.world.destroyedCount,
          balls: this.physics.count,
          upgradesFound: this.economy.upgradesFound,
          relicsFound: this.economy.relicsFound,
          unlockedTypes: this.economy.getUnlockedCount(),
          explorePct: this.world.getExplorePercent(),
          goldenFound: this.world.goldenFound ? 1 : 0,
        });
      }
    }

    this.renderer.render(this.camX, this.camY, this.zoom, now / 1000, this.physics, this.particles);
    this._renderAimPreview();
    if (!$('minimapWrap').classList.contains('hidden')) {
      this.renderer.renderMinimap(dt, this.camX, this.camY, this.zoom, window.innerWidth, window.innerHeight);
    }

    this.uiTimer += dt;
    if (this.uiTimer >= 0.16) {
      this.uiTimer = 0;
      this._updateHUD();
    }

    if (this.started) {
      this.saveTimer += dt;
      if (this.saveTimer >= 30) {
        this.saveTimer = 0;
        this.saveNow(true);
      }
    }

    requestAnimationFrame((t) => this._loop(t));
  }
}

window.addEventListener('DOMContentLoaded', () => {
  window.game = new GameApp();
});

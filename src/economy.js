import { BALL_DEFS, BALL_TYPE, GLOBAL_UPGRADES } from './constants.js';
import { SKILL_NODES, SKILL_NODE_MAP } from './skillTree.js';

// Smooth Level XP curve — brisk early levels, dramatic late scale like reference!
export function getXPForLevel(level) {
  if (level <= 1) return 200;
  if (level === 2) return 1500;
  if (level === 3) return 10000;
  if (level === 4) return 28000;
  if (level === 5) return 65000;
  return Math.round(10000 * Math.pow(1.9, level - 3));
}

export class Economy {
  constructor() {
    this.reset();
  }

  reset() {
    this.pixels = 80; // Enough to immediately click & buy your first Crusher!
    this.totalEarned = 80;
    this.totalBallsBought = 0;

    // Upgrade Points (♦ purple star currency, earned from pixel-break milestones & Shard Blocks)
    this.skillPoints = 2; // Start with 2 points so players can test the Skill Tree right away!
    this.totalSkillPoints = 2;
    this.nextMilestone = 60;
    this.onMilestone = null;
    this.onBallUnlocked = null;

    this.owned = new Int32Array(BALL_DEFS.length);
    // Start with zero balls! Player places & throws their first ball using starting points.

    // Limited Guiding Balls earned from hitting purple Shard Blocks
    this.guidingBalls = 0;
    this.maxGuidingBalls = 10;

    // First 4 balls are visible on the left vertical dock right away (matches reference!)
    this.unlocked = new Uint8Array(BALL_DEFS.length);
    this.unlocked[BALL_TYPE.STANDARD] = 1;
    this.unlocked[BALL_TYPE.SMASH] = 1;
    this.unlocked[BALL_TYPE.DIRECTIONAL] = 1;
    this.unlocked[BALL_TYPE.POISON] = 1;

    this.ballUpgrades = BALL_DEFS.map((def) => {
      const map = {};
      for (const u of def.upgrades) map[u.id] = 0;
      return map;
    });

    this.globalUpgrades = {};
    for (const g of GLOBAL_UPGRADES) this.globalUpgrades[g.id] = 0;

    // Interconnected Skill Tree purchased node IDs (0 or 1)
    this.skillNodes = {};
    for (const n of SKILL_NODES) this.skillNodes[n.id] = 0;

    // Cached aggregate bonuses from purchased skill nodes
    this._recomputeSkillStats();

    // Permanent bonuses earned from Upgrade Blocks in the world
    this.bonusDamageMult = 1.0;
    this.bonusSpeedMult = 1.0;
    this.bonusValueMult = 1.0;
    this.bonusBallCap = 0;
    this.upgradesFound = 0;
    this.relicsFound = 0;
    this.relicStars = 0; // White star counter below purple star in top-right!

    // Rolling Pixels-Per-Second tracker
    this.ppsBuckets = new Float64Array(10);
    this.ppsIdx = 0;
    this.ppsTimer = 0;
    this.pps = 0;
    this.ppsHistory = [];
    this.currentEarnedWindow = 0;
  }

  _recomputeSkillStats() {
    const s = {
      globalVal: 0,
      xpMult: 0,
      ballCap: 0,
      relicMult: 0,
      sonar: 0,
      crit: 0,
      smashRad: 0,
      dirWidth: 0,
      poisonSpread: 0,
      poisonDur: 0,
      poisonCap: 0,
      bombRad: 0,
      chainBonus: 0,
      fuseCut: 0,
      laserRate: 0,
      laserLen: 0,
      laserRays: 0,
      ballDmg: new Float64Array(7),
      ballSpd: new Float64Array(7),
      ballVal: new Float64Array(7),
    };

    for (const node of SKILL_NODES) {
      if ((this.skillNodes[node.id] || 0) <= 0 || !node.stat) continue;
      const st = node.stat;
      if (st.globalVal) s.globalVal += st.globalVal;
      if (st.xpMult) s.xpMult += st.xpMult;
      if (st.ballCap) s.ballCap += st.ballCap;
      if (st.relicMult) s.relicMult += st.relicMult;
      if (st.sonar) s.sonar += st.sonar;
      if (st.crit) s.crit += st.crit;
      if (st.smashRad) s.smashRad += st.smashRad;
      if (st.dirWidth) s.dirWidth += st.dirWidth;
      if (st.poisonSpread) s.poisonSpread += st.poisonSpread;
      if (st.poisonDur) s.poisonDur += st.poisonDur;
      if (st.poisonCap) s.poisonCap += st.poisonCap;
      if (st.bombRad) s.bombRad += st.bombRad;
      if (st.chainBonus) s.chainBonus += st.chainBonus;
      if (st.fuseCut) s.fuseCut += st.fuseCut;
      if (st.laserRate) s.laserRate += st.laserRate;
      if (st.laserLen) s.laserLen += st.laserLen;
      if (st.laserRays) s.laserRays += st.laserRays;
      if (st.ballDmg) s.ballDmg[st.ballDmg[0]] += st.ballDmg[1];
      if (st.ballSpd) s.ballSpd[st.ballSpd[0]] += st.ballSpd[1];
      if (st.ballVal) s.ballVal[st.ballVal[0]] += st.ballVal[1];
    }

    this.sk = s;
  }

  getSkillBonus(key) {
    return (this.sk && this.sk[key]) || 0;
  }

  addPixels(amount) {
    if (amount <= 0) return;
    const finalAmt = amount * this.getGlobalValueMult();
    this.pixels += finalAmt;
    this.totalEarned += finalAmt;
    this.currentEarnedWindow += finalAmt;
  }

  checkMilestone(destroyedCount) {
    while (destroyedCount >= this.nextMilestone) {
      const pts = 2;
      this.skillPoints += pts;
      this.totalSkillPoints += pts;
      this.nextMilestone = Math.round(this.nextMilestone * 2.15 + 80);
      if (this.onMilestone) this.onMilestone(pts);
    }
  }

  addRawBonus(amount) {
    if (amount <= 0) return;
    this.pixels += amount;
    this.totalEarned += amount;
    this.currentEarnedWindow += amount;
  }

  tickPPS(dt) {
    this.ppsTimer += dt;
    if (this.ppsTimer >= 0.5) {
      this.ppsBuckets[this.ppsIdx] = this.currentEarnedWindow / this.ppsTimer;
      this.ppsIdx = (this.ppsIdx + 1) % this.ppsBuckets.length;
      this.currentEarnedWindow = 0;
      this.ppsTimer = 0;
      let sum = 0;
      for (let i = 0; i < this.ppsBuckets.length; i++) sum += this.ppsBuckets[i];
      this.pps = sum / this.ppsBuckets.length;
      this.ppsHistory.push(this.pps);
      if (this.ppsHistory.length > 40) this.ppsHistory.shift();
    }
  }

  // ── Skill Tree API (spends Upgrade Points ♦) ──
  getSkillLevel(id) {
    return this.skillNodes[id] || 0;
  }

  isSkillUnlocked(id) {
    const node = SKILL_NODE_MAP.get(id);
    if (!node) return false;
    if (!node.prereqs || node.prereqs.length === 0) return true;
    return node.prereqs.some((p) => (this.skillNodes[p] || 0) >= 1);
  }

  getSkillCost(id) {
    const node = SKILL_NODE_MAP.get(id);
    if (!node) return Infinity;
    const lvl = this.getSkillLevel(id);
    if (lvl >= node.max) return Infinity;
    return node.cost || 1;
  }

  getSkillState(id) {
    const node = SKILL_NODE_MAP.get(id);
    if (!node) return 'locked';
    const lvl = this.getSkillLevel(id);
    if (lvl >= node.max) return 'maxed';
    if (!this.isSkillUnlocked(id)) return 'locked';
    return 'available';
  }

  buySkillNode(id) {
    const node = SKILL_NODE_MAP.get(id);
    if (!node) return false;
    if (!this.isSkillUnlocked(id)) return false;
    const lvl = this.getSkillLevel(id);
    if (lvl >= node.max) return false;
    const cost = this.getSkillCost(id);
    if (this.skillPoints < cost) return false;

    this.skillPoints -= cost;
    this.skillNodes[id] = lvl + 1;
    this._recomputeSkillStats();

    // Unlock new ball type if this node grants one!
    if (node.stat && node.stat.unlockBall !== undefined) {
      const tid = node.stat.unlockBall;
      if (!this.unlocked[tid]) {
        this.unlocked[tid] = 1;
        this.owned[tid] += 1;
        this.totalBallsBought += 1;
        if (this.onBallUnlocked) this.onBallUnlocked(tid);
      }
    }
    return true;
  }

  getSkillCompletion() {
    let cur = 0;
    let max = 0;
    for (const n of SKILL_NODES) {
      cur += this.getSkillLevel(n.id);
      max += n.max;
    }
    return { cur, max, pct: max > 0 ? (cur / max) * 100 : 0 };
  }

  getTotalOwned() {
    let s = 0;
    for (let i = 0; i < this.owned.length; i++) s += this.owned[i];
    return s;
  }

  getUnlockedCount() {
    let s = 0;
    for (let i = 0; i < this.unlocked.length; i++) if (this.unlocked[i]) s++;
    return s;
  }

  getMaxBalls() {
    return Infinity;
  }

  getGlobalUpgrade(id) {
    if (id === 'sonar') return Math.max(this.globalUpgrades.sonar || 0, this.getSkillBonus('sonar'));
    return this.globalUpgrades[id] || 0;
  }

  getBallUpgrade(typeId, id) {
    return (this.ballUpgrades[typeId] && this.ballUpgrades[typeId][id]) || 0;
  }

  getGlobalValueMult() {
    return (1 + this.getGlobalUpgrade('valueMult') * 0.25 + this.getSkillBonus('globalVal')) * this.bonusValueMult;
  }

  getRareValueMult() {
    return 1 + this.getSkillBonus('relicMult') * 0.5;
  }

  getRelicRewardMult() {
    return 1 + this.getSkillBonus('relicMult');
  }

  getUpgradeBonusMult() {
    return 1 + this.getSkillBonus('relicMult') * 0.5;
  }

  getFogRevealMult() {
    return 1 + this.getSkillBonus('sonar') * 0.35;
  }

  getGlobalCritChance() {
    return Math.min(0.60, this.getSkillBonus('crit'));
  }

  getBallDamage(typeId) {
    const def = BALL_DEFS[typeId];
    const lvl = this.getBallUpgrade(typeId, 'damage');
    const globalDmg = 1 + (this.globalUpgrades.globalDamage || 0) * 0.20;
    const skMult = 1 + (this.sk ? this.sk.ballDmg[typeId] : 0);
    return def.baseDamage * (1 + lvl * 0.35 + Math.pow(lvl, 1.35) * 0.08) * globalDmg * skMult * this.bonusDamageMult;
  }

  getBallSpeed(typeId) {
    const def = BALL_DEFS[typeId];
    const lvl = this.getBallUpgrade(typeId, 'speed') || 0;
    const globalSpd = 1 + (this.globalUpgrades.globalSpeed || 0) * 0.10;
    const skSpd = 1 + (this.sk ? this.sk.ballSpd[typeId] : 0);
    return Math.min(360, def.baseSpeed * (1 + lvl * 0.09) * globalSpd * skSpd * this.bonusSpeedMult);
  }

  getBallValueMult(typeId) {
    const vLvl = this.getBallUpgrade(typeId, 'value') || this.getBallUpgrade(typeId, 'mult') || 0;
    const skVal = this.sk ? this.sk.ballVal[typeId] : 0;
    return 1 + vLvl * 0.22 + skVal;
  }

  getBallCost(typeId, qty = 1) {
    const def = BALL_DEFS[typeId];
    const have = this.owned[typeId];
    let total = 0;
    for (let i = 0; i < qty; i++) {
      total += Math.floor(def.baseCost * Math.pow(def.costScale, have + i));
    }
    return total;
  }

  getMaxAffordableBalls(typeId) {
    const def = BALL_DEFS[typeId];
    let total = 0;
    let count = 0;
    const have = this.owned[typeId];
    while (count < 500) {
      const next = Math.floor(def.baseCost * Math.pow(def.costScale, have + count));
      if (total + next > this.pixels) break;
      total += next;
      count++;
    }
    return { count, cost: total };
  }

  getBallUpgradeCost(typeId, upgId) {
    const def = BALL_DEFS[typeId];
    const u = def.upgrades.find((x) => x.id === upgId);
    if (!u) return Infinity;
    const lvl = this.getBallUpgrade(typeId, upgId);
    if (lvl >= u.max) return Infinity;
    return Math.floor(u.baseCost * Math.pow(u.scale, lvl));
  }

  getGlobalUpgradeCost(upgId) {
    const u = GLOBAL_UPGRADES.find((x) => x.id === upgId);
    if (!u) return Infinity;
    const lvl = this.getGlobalUpgrade(upgId);
    if (lvl >= u.max) return Infinity;
    return Math.floor(u.baseCost * Math.pow(u.scale, lvl));
  }

  unlockBall(typeId) {
    const def = BALL_DEFS[typeId];
    if (!def || this.unlocked[typeId]) return false;
    if (this.pixels < def.unlockCost) return false;
    this.pixels -= def.unlockCost;
    this.unlocked[typeId] = 1;
    this.owned[typeId] += 1;
    this.totalBallsBought += 1;
    return true;
  }

  buyBall(typeId, qty = 1) {
    if (!this.unlocked[typeId]) return 0;
    const n = qty === 'max' ? this.getMaxAffordableBalls(typeId).count : qty;
    if (n <= 0) return 0;
    const cost = this.getBallCost(typeId, n);
    if (this.pixels < cost) return 0;
    this.pixels -= cost;
    this.owned[typeId] += n;
    this.totalBallsBought += n;
    return n;
  }

  buyBallUpgrade(typeId, upgId) {
    const cost = this.getBallUpgradeCost(typeId, upgId);
    if (!Number.isFinite(cost) || this.pixels < cost) return false;
    this.pixels -= cost;
    this.ballUpgrades[typeId][upgId]++;
    return true;
  }

  buyGlobalUpgrade(upgId) {
    const cost = this.getGlobalUpgradeCost(upgId);
    if (!Number.isFinite(cost) || this.pixels < cost) return false;
    this.pixels -= cost;
    this.globalUpgrades[upgId]++;
    return true;
  }

  applyUpgradePixelBonus(up) {
    this.upgradesFound++;
    this.skillPoints += 2; // Every Shard Block gives +2 Upgrade Points!
    this.totalSkillPoints += 2;
    if (this.guidingBalls < this.maxGuidingBalls) {
      this.guidingBalls++;
    }
    const mult = this.getUpgradeBonusMult();
    switch (up.kind) {
      case 'damage':
        this.bonusDamageMult *= 1 + 0.08 * mult;
        break;
      case 'speed':
        this.bonusSpeedMult = Math.min(2.4, this.bonusSpeedMult * (1 + 0.06 * mult));
        break;
      case 'value':
        this.bonusValueMult *= 1 + 0.12 * mult;
        break;
      case 'cap':
        this.bonusBallCap += Math.round(75 * mult);
        break;
      default:
        this.addRawBonus(Math.max(150, Math.round(this.totalEarned * 0.08 * mult)));
        break;
    }
  }

  serialize() {
    return {
      pixels: this.pixels,
      totalEarned: this.totalEarned,
      totalBallsBought: this.totalBallsBought,
      skillPoints: this.skillPoints,
      totalSkillPoints: this.totalSkillPoints,
      nextMilestone: this.nextMilestone,
      relicStars: this.relicStars,
      owned: Array.from(this.owned),
      unlocked: Array.from(this.unlocked),
      ballUpgrades: this.ballUpgrades,
      globalUpgrades: this.globalUpgrades,
      skillNodes: this.skillNodes,
      bonusDamageMult: this.bonusDamageMult,
      bonusSpeedMult: this.bonusSpeedMult,
      bonusValueMult: this.bonusValueMult,
      bonusBallCap: this.bonusBallCap,
      upgradesFound: this.upgradesFound,
      relicsFound: this.relicsFound,
      guidingBalls: this.guidingBalls,
    };
  }

  deserialize(data) {
    if (!data) return;
    this.pixels = Number(data.pixels) || 0;
    this.totalEarned = Number(data.totalEarned) || 0;
    this.totalBallsBought = Number(data.totalBallsBought) || 0;
    this.skillPoints = data.skillPoints !== undefined ? Number(data.skillPoints) : 2;
    this.totalSkillPoints = Math.max(this.skillPoints, Number(data.totalSkillPoints) || this.skillPoints);
    this.nextMilestone = Math.max(60, Number(data.nextMilestone) || 60);
    this.relicStars = Number(data.relicStars) || 0;

    if (Array.isArray(data.owned)) this.owned.set(data.owned.slice(0, this.owned.length));
    if (Array.isArray(data.unlocked)) {
      this.unlocked.set(data.unlocked.slice(0, this.unlocked.length));
      // Ensure core 4 balls stay visible on the left dock
      this.unlocked[BALL_TYPE.STANDARD] = 1;
      this.unlocked[BALL_TYPE.SMASH] = 1;
      this.unlocked[BALL_TYPE.DIRECTIONAL] = 1;
      this.unlocked[BALL_TYPE.POISON] = 1;
    }
    if (Array.isArray(data.ballUpgrades)) this.ballUpgrades = data.ballUpgrades;
    if (data.globalUpgrades) this.globalUpgrades = { ...this.globalUpgrades, ...data.globalUpgrades };

    for (const n of SKILL_NODES) this.skillNodes[n.id] = 0;
    if (data.skillNodes && typeof data.skillNodes === 'object') {
      for (const n of SKILL_NODES) {
        if (data.skillNodes[n.id]) this.skillNodes[n.id] = 1;
      }
    }
    this._recomputeSkillStats();

    this.bonusDamageMult = data.bonusDamageMult || 1;
    this.bonusSpeedMult = data.bonusSpeedMult || 1;
    this.bonusValueMult = data.bonusValueMult || 1;
    this.bonusBallCap = data.bonusBallCap || 0;
    this.upgradesFound = data.upgradesFound || 0;
    this.relicsFound = data.relicsFound || 0;
    this.guidingBalls = Math.min(this.maxGuidingBalls, Number(data.guidingBalls) || 0);
  }
}

export function formatNum(n) {
  if (!Number.isFinite(n)) return 'MAX';
  if (n < 1000) return Math.floor(n).toLocaleString();
  if (n < 1e6) return (n / 1e3).toFixed(n < 1e4 ? 2 : 1) + 'K';
  if (n < 1e9) return (n / 1e6).toFixed(2) + 'M';
  return (n / 1e9).toFixed(2) + 'B';
}

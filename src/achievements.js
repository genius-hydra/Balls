import { ACHIEVEMENTS } from './constants.js';

// Steam-ready Achievement & Platform Bridge
// When packaged in Electron/Tauri with Steamworks, hooks directly into native callbacks.
export class AchievementManager {
  constructor(onUnlock) {
    this.unlocked = new Set();
    this.onUnlock = onUnlock;
    this.checkTimer = 0;
  }

  check(dt, stats) {
    this.checkTimer += dt;
    if (this.checkTimer < 0.75) return;
    this.checkTimer = 0;

    for (const ach of ACHIEVEMENTS) {
      if (this.unlocked.has(ach.id)) continue;
      const val = stats[ach.stat] || 0;
      if (val >= ach.target) {
        this.unlocked.add(ach.id);
        if (this.onUnlock) this.onUnlock(ach);
        // Optional Steamworks bridge hook
        if (typeof window !== 'undefined' && window.steamBridge && window.steamBridge.unlockAchievement) {
          window.steamBridge.unlockAchievement(ach.id);
        }
      }
    }
  }

  serialize() {
    return Array.from(this.unlocked);
  }

  deserialize(arr) {
    this.unlocked = new Set(Array.isArray(arr) ? arr : []);
  }
}

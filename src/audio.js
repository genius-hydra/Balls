// Procedural Web Audio API sound engine:
// - Relaxing generative pentatonic ambient soundtrack
// - Throttled, pitch-varied tactile SFX for all 7 balls, upgrades, relics, and the Golden Pixel
// - Separate Master, Music, and SFX volume controls

const PENTATONIC = [130.81, 146.83, 164.81, 196.0, 220.0, 261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 659.25];

export class AudioEngine {
  constructor() {
    this.ctx = null;
    this.masterGain = null;
    this.musicGain = null;
    this.sfxGain = null;

    this.masterVol = 0.7;
    this.musicVol = 0.35;
    this.sfxVol = 0.6;
    this.muted = false;

    this.lastHit = Object.create(null);
    this.musicTimer = null;
    this.chordStep = 0;
  }

  unlock() {
    if (this.ctx) {
      if (this.ctx.state === 'suspended') this.ctx.resume().catch(() => {});
      return;
    }
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    this.ctx = new AudioCtx();

    this.masterGain = this.ctx.createGain();
    this.musicGain = this.ctx.createGain();
    this.sfxGain = this.ctx.createGain();

    this.musicGain.connect(this.masterGain);
    this.sfxGain.connect(this.masterGain);
    this.masterGain.connect(this.ctx.destination);

    this.applyVolumes();
    this._startAmbientLoop();
  }

  applyVolumes() {
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    const m = this.muted ? 0 : this.masterVol;
    this.masterGain.gain.setTargetAtTime(m, now, 0.05);
    this.musicGain.gain.setTargetAtTime(this.musicVol * 0.45, now, 0.08);
    this.sfxGain.gain.setTargetAtTime(this.sfxVol * 0.55, now, 0.05);
  }

  setVolumes({ master, music, sfx, muted }) {
    if (master !== undefined) this.masterVol = master;
    if (music !== undefined) this.musicVol = music;
    if (sfx !== undefined) this.sfxVol = sfx;
    if (muted !== undefined) this.muted = muted;
    this.applyVolumes();
  }

  _startAmbientLoop() {
    if (this.musicTimer) return;
    const chords = [
      [130.81, 196.0, 246.94, 329.63], // Cmaj7
      [110.0, 164.81, 196.0, 261.63],  // Am7
      [174.61, 220.0, 261.63, 329.63], // Fmaj7
      [146.83, 196.0, 220.0, 293.66],  // Dm/G wash
    ];

    const playPad = () => {
      if (!this.ctx || this.ctx.state !== 'running') return;
      const now = this.ctx.currentTime;
      const chord = chords[this.chordStep % chords.length];
      this.chordStep++;

      for (const freq of chord) {
        const osc = this.ctx.createOscillator();
        const filt = this.ctx.createBiquadFilter();
        const g = this.ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, now);
        filt.type = 'lowpass';
        filt.frequency.setValueAtTime(620, now);
        g.gain.setValueAtTime(0.0001, now);
        g.gain.linearRampToValueAtTime(0.06, now + 2.2);
        g.gain.exponentialRampToValueAtTime(0.0001, now + 8.5);
        osc.connect(filt).connect(g).connect(this.musicGain);
        osc.start(now);
        osc.stop(now + 8.8);
      }

      // Soft crystalline arpeggio shimmer
      for (let i = 0; i < 3; i++) {
        const delay = 1.2 + i * 1.9 + Math.random() * 0.7;
        const note = PENTATONIC[(Math.random() * (PENTATONIC.length - 4) + 4) | 0];
        const osc = this.ctx.createOscillator();
        const g = this.ctx.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(note, now + delay);
        g.gain.setValueAtTime(0.0001, now + delay);
        g.gain.linearRampToValueAtTime(0.035, now + delay + 0.04);
        g.gain.exponentialRampToValueAtTime(0.0001, now + delay + 2.4);
        osc.connect(g).connect(this.musicGain);
        osc.start(now + delay);
        osc.stop(now + delay + 2.6);
      }
    };

    playPad();
    this.musicTimer = setInterval(playPad, 7200);
  }

  _canPlay(key, minGapMs) {
    if (!this.ctx || this.ctx.state !== 'running' || this.muted || this.sfxVol <= 0.01) return false;
    const now = performance.now();
    const prev = this.lastHit[key] || 0;
    if (now - prev < minGapMs) return false;
    this.lastHit[key] = now;
    return true;
  }

  playHit(kind) {
    const now = this.ctx ? this.ctx.currentTime : 0;
    if (kind === 'std') {
      if (!this._canPlay('std', 55)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'triangle';
      const f = 260 + Math.random() * 240;
      o.frequency.setValueAtTime(f, now);
      o.frequency.exponentialRampToValueAtTime(f * 0.55, now + 0.045);
      g.gain.setValueAtTime(0.08, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.05);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.055);
    } else if (kind === 'dir') {
      if (!this._canPlay('dir', 70)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'square';
      o.frequency.setValueAtTime(620 + Math.random() * 180, now);
      o.frequency.exponentialRampToValueAtTime(340, now + 0.05);
      g.gain.setValueAtTime(0.04, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.055);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.06);
    } else if (kind === 'smash') {
      if (!this._canPlay('smash', 85)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'sine';
      o.frequency.setValueAtTime(145 + Math.random() * 30, now);
      o.frequency.exponentialRampToValueAtTime(42, now + 0.14);
      g.gain.setValueAtTime(0.18, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.16);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.17);
    } else if (kind === 'poison') {
      if (!this._canPlay('poison', 110)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'sine';
      o.frequency.setValueAtTime(420 + Math.random() * 190, now);
      o.frequency.linearRampToValueAtTime(760, now + 0.06);
      g.gain.setValueAtTime(0.045, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.08);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.09);
    } else if (kind === 'bomb') {
      if (!this._canPlay('bomb', 90)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'sawtooth';
      const filt = this.ctx.createBiquadFilter();
      filt.type = 'lowpass';
      filt.frequency.setValueAtTime(480, now);
      filt.frequency.exponentialRampToValueAtTime(80, now + 0.28);
      o.frequency.setValueAtTime(110, now);
      o.frequency.exponentialRampToValueAtTime(28, now + 0.28);
      g.gain.setValueAtTime(0.22, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.30);
      o.connect(filt).connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.32);
    } else if (kind === 'laser') {
      if (!this._canPlay('laser', 110)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'sawtooth';
      o.frequency.setValueAtTime(1120, now);
      o.frequency.exponentialRampToValueAtTime(260, now + 0.14);
      g.gain.setValueAtTime(0.065, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.15);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.16);
    } else if (kind === 'magnet') {
      if (!this._canPlay('magnet', 140)) return;
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'sine';
      o.frequency.setValueAtTime(320, now);
      o.frequency.linearRampToValueAtTime(510, now + 0.12);
      g.gain.setValueAtTime(0.055, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.16);
      o.connect(g).connect(this.sfxGain);
      o.start(now); o.stop(now + 0.17);
    }
  }

  playBuy() {
    if (!this._canPlay('buy', 40)) return;
    const now = this.ctx.currentTime;
    [523.25, 659.25].forEach((f, i) => {
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'triangle';
      o.frequency.setValueAtTime(f, now + i * 0.045);
      g.gain.setValueAtTime(0.11, now + i * 0.045);
      g.gain.exponentialRampToValueAtTime(0.001, now + i * 0.045 + 0.14);
      o.connect(g).connect(this.sfxGain);
      o.start(now + i * 0.045);
      o.stop(now + i * 0.045 + 0.16);
    });
  }

  playDiscovery(major = false) {
    if (!this.ctx || this.ctx.state !== 'running' || this.muted) return;
    const now = this.ctx.currentTime;
    const notes = major ? [392.0, 493.88, 587.33, 783.99, 987.77] : [440.0, 554.37, 659.25, 880.0];
    notes.forEach((f, idx) => {
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'triangle';
      const t0 = now + idx * 0.08;
      o.frequency.setValueAtTime(f, t0);
      g.gain.setValueAtTime(0.001, t0);
      g.gain.linearRampToValueAtTime(0.14, t0 + 0.02);
      g.gain.exponentialRampToValueAtTime(0.0008, t0 + 0.75);
      o.connect(g).connect(this.sfxGain);
      o.start(t0); o.stop(t0 + 0.8);
    });
  }

  playGoldenFinale() {
    if (!this.ctx || this.ctx.state !== 'running' || this.muted) return;
    const now = this.ctx.currentTime;
    // Soaring Cmaj9 fanfare!
    const notes = [261.63, 329.63, 392.0, 493.88, 587.33, 659.25, 783.99, 1046.5, 1174.66];
    notes.forEach((f, idx) => {
      const o = this.ctx.createOscillator();
      const o2 = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      o.type = 'triangle';
      o2.type = 'sine';
      const t0 = now + idx * 0.11;
      o.frequency.setValueAtTime(f, t0);
      o2.frequency.setValueAtTime(f * 2, t0);
      g.gain.setValueAtTime(0.0001, t0);
      g.gain.linearRampToValueAtTime(0.18, t0 + 0.05);
      g.gain.exponentialRampToValueAtTime(0.0005, t0 + 3.2);
      o.connect(g);
      o2.connect(g);
      g.connect(this.sfxGain);
      o.start(t0); o2.start(t0);
      o.stop(t0 + 3.4); o2.stop(t0 + 3.4);
    });
  }
}

package com.pixellith;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Procedural software synthesizer using javax.sound.sampled:
 * - Relaxing generative pentatonic ambient soundtrack (pad chords + shimmer arpeggios)
 * - Throttled, pitch-varied tactile SFX for all 7 balls, buy, discovery, and Golden Finale
 * - Separate Master, Music, and SFX volume controls
 * 1:1 port of src/audio.js.
 */
public final class AudioEngine {
    private static final float SAMPLE_RATE = 44100f;
    private static final double[] PENTATONIC = {
        130.81, 146.83, 164.81, 196.0, 220.0, 261.63,
        293.66, 329.63, 392.0, 440.0, 523.25, 659.25
    };
    private static final double[][] CHORDS = {
        {130.81, 196.0, 246.94, 329.63},
        {110.0, 164.81, 196.0, 261.63},
        {174.61, 220.0, 261.63, 329.63},
        {146.83, 196.0, 220.0, 293.66}
    };

    private enum Wave { SINE, TRIANGLE, SQUARE, SAW }

    private static final class Voice {
        final Wave wave;
        final double freqStart;
        final double freqEnd;
        final double delaySec;
        final double attackSec;
        final double durationSec;
        final double peakGain;
        final boolean isMusic;
        final boolean expFreq;
        double ageSec;
        double phase;

        Voice(Wave wave, double freqStart, double freqEnd, double delaySec,
              double attackSec, double durationSec, double peakGain,
              boolean isMusic, boolean expFreq) {
            this.wave = wave;
            this.freqStart = freqStart;
            this.freqEnd = freqEnd;
            this.delaySec = delaySec;
            this.attackSec = attackSec;
            this.durationSec = durationSec;
            this.peakGain = peakGain;
            this.isMusic = isMusic;
            this.expFreq = expFreq;
        }
    }

    public volatile double masterVol = 0.7;
    public volatile double musicVol = 0.35;
    public volatile double sfxVol = 0.6;
    public volatile boolean muted = false;

    private volatile boolean unlocked = false;
    private volatile boolean running = true;
    private final Map<String, Long> lastHit = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Voice> voices = new CopyOnWriteArrayList<>();
    private int chordStep = 0;
    private double musicAccumSec = 7.2;

    public void unlock() {
        if (unlocked) return;
        unlocked = true;
        Thread t = new Thread(this::audioLoop, "pixellith-audio");
        t.setDaemon(true);
        t.start();
    }

    public void shutdown() {
        running = false;
    }

    public void setVolumes(Double master, Double music, Double sfx, Boolean mutedFlag) {
        if (master != null) this.masterVol = master;
        if (music != null) this.musicVol = music;
        if (sfx != null) this.sfxVol = sfx;
        if (mutedFlag != null) this.muted = mutedFlag;
    }

    private void audioLoop() {
        AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
            int bufFrames = 1024;
            line.open(fmt, bufFrames * 2 * 2);
            line.start();
            byte[] buf = new byte[bufFrames * 2];
            double dt = 1.0 / SAMPLE_RATE;

            while (running) {
                musicAccumSec += bufFrames * dt;
                if (musicAccumSec >= 7.2) {
                    musicAccumSec -= 7.2;
                    spawnAmbientChord();
                }

                double mVol = muted ? 0.0 : masterVol;
                double musGain = musicVol * 0.45;
                double sfGain = sfxVol * 0.55;

                for (int s = 0; s < bufFrames; s++) {
                    double mix = 0.0;
                    for (int i = 0; i < voices.size(); i++) {
                        Voice v = voices.get(i);
                        v.ageSec += dt;
                        if (v.ageSec < v.delaySec) continue;
                        double t = v.ageSec - v.delaySec;
                        if (t >= v.durationSec) {
                            voices.remove(v);
                            i--;
                            continue;
                        }
                        double progress = t / v.durationSec;
                        double freq = v.freqStart;
                        if (v.freqEnd != v.freqStart) {
                            if (v.expFreq && v.freqStart > 0 && v.freqEnd > 0) {
                                freq = v.freqStart * Math.pow(v.freqEnd / v.freqStart, progress);
                            } else {
                                freq = v.freqStart + (v.freqEnd - v.freqStart) * progress;
                            }
                        }
                        v.phase += (freq * dt);
                        if (v.phase >= 1.0) v.phase -= Math.floor(v.phase);

                        double env;
                        if (t < v.attackSec) {
                            env = t / Math.max(0.001, v.attackSec);
                        } else {
                            double rel = (t - v.attackSec) / Math.max(0.001, v.durationSec - v.attackSec);
                            env = Math.pow(0.001, rel);
                        }

                        double sample = switch (v.wave) {
                            case SINE -> Math.sin(v.phase * Math.PI * 2.0);
                            case TRIANGLE -> 1.0 - 4.0 * Math.abs(v.phase - 0.5);
                            case SQUARE -> v.phase < 0.5 ? 0.7 : -0.7;
                            case SAW -> 2.0 * v.phase - 1.0;
                        };
                        mix += sample * env * v.peakGain * (v.isMusic ? musGain : sfGain);
                    }

                    mix *= mVol;
                    if (mix > 0.95) mix = 0.95;
                    else if (mix < -0.95) mix = -0.95;
                    short pcm = (short) (mix * 32767.0);
                    buf[s * 2] = (byte) (pcm & 0xFF);
                    buf[s * 2 + 1] = (byte) ((pcm >> 8) & 0xFF);
                }

                line.write(buf, 0, buf.length);
            }
        } catch (Exception ignored) {
            // Audio device unavailable (e.g. headless environment) — silently degrade.
        }
    }

    private void spawnAmbientChord() {
        if (voices.size() > 64) return;
        double[] chord = CHORDS[chordStep % CHORDS.length];
        chordStep++;
        for (double freq : chord) {
            voices.add(new Voice(Wave.SINE, freq, freq, 0.0, 2.2, 8.8, 0.055, true, false));
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < 3; i++) {
            double delay = 1.2 + i * 1.9 + rng.nextDouble() * 0.7;
            int idx = rng.nextInt(4, PENTATONIC.length);
            double note = PENTATONIC[idx];
            voices.add(new Voice(Wave.TRIANGLE, note, note, delay, 0.04, 2.6, 0.035, true, false));
        }
    }

    private boolean canPlay(String key, long minGapMs) {
        if (!unlocked || muted || sfxVol <= 0.01) return false;
        long now = System.currentTimeMillis();
        Long prev = lastHit.get(key);
        if (prev != null && now - prev < minGapMs) return false;
        lastHit.put(key, now);
        return true;
    }

    public void playHit(String kind) {
        if (voices.size() > 96) return;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        switch (kind) {
            case "std" -> {
                if (!canPlay("std", 55)) return;
                double f = 260.0 + rng.nextDouble() * 240.0;
                voices.add(new Voice(Wave.TRIANGLE, f, f * 0.55, 0, 0.002, 0.055, 0.08, false, true));
            }
            case "dir" -> {
                if (!canPlay("dir", 70)) return;
                double f = 620.0 + rng.nextDouble() * 180.0;
                voices.add(new Voice(Wave.SQUARE, f, 340.0, 0, 0.002, 0.06, 0.04, false, true));
            }
            case "smash" -> {
                if (!canPlay("smash", 85)) return;
                double f = 145.0 + rng.nextDouble() * 30.0;
                voices.add(new Voice(Wave.SINE, f, 42.0, 0, 0.004, 0.17, 0.18, false, true));
            }
            case "poison" -> {
                if (!canPlay("poison", 110)) return;
                double f = 420.0 + rng.nextDouble() * 190.0;
                voices.add(new Voice(Wave.SINE, f, 760.0, 0, 0.003, 0.09, 0.045, false, false));
            }
            case "bomb" -> {
                if (!canPlay("bomb", 90)) return;
                voices.add(new Voice(Wave.SAW, 110.0, 28.0, 0, 0.005, 0.32, 0.22, false, true));
            }
            case "laser" -> {
                if (!canPlay("laser", 110)) return;
                voices.add(new Voice(Wave.SAW, 1120.0, 260.0, 0, 0.002, 0.16, 0.065, false, true));
            }
            case "magnet" -> {
                if (!canPlay("magnet", 140)) return;
                voices.add(new Voice(Wave.SINE, 320.0, 510.0, 0, 0.005, 0.17, 0.055, false, false));
            }
            default -> {}
        }
    }

    public void playBuy() {
        if (!canPlay("buy", 40)) return;
        double[] notes = {523.25, 659.25};
        for (int i = 0; i < notes.length; i++) {
            voices.add(new Voice(Wave.TRIANGLE, notes[i], notes[i], i * 0.045, 0.004, 0.14, 0.11, false, false));
        }
    }

    public void playDiscovery(boolean major) {
        if (!unlocked || muted) return;
        double[] notes = major
            ? new double[] {392.0, 493.88, 587.33, 783.99, 987.77}
            : new double[] {440.0, 554.37, 659.25, 880.0};
        for (int i = 0; i < notes.length; i++) {
            voices.add(new Voice(Wave.TRIANGLE, notes[i], notes[i], i * 0.08, 0.02, 0.75, 0.14, false, false));
        }
    }

    public void playGoldenFinale() {
        if (!unlocked || muted) return;
        double[] notes = {261.63, 329.63, 392.0, 493.88, 587.33, 659.25, 783.99, 1046.5, 1174.66};
        for (int i = 0; i < notes.length; i++) {
            double f = notes[i];
            double delay = i * 0.11;
            voices.add(new Voice(Wave.TRIANGLE, f, f, delay, 0.05, 3.2, 0.18, false, false));
            voices.add(new Voice(Wave.SINE, f * 2.0, f * 2.0, delay, 0.05, 3.2, 0.12, false, false));
        }
    }
}

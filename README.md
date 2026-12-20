# PIXELLITH: 10M

A 10-million-pixel procedural mining, physics, destruction, and incremental exploration game — available in both **Web (PixiJS 8)** and a 1:1 zero-dependency **Java Desktop (Swing / Java2D)** port in the same repository.

Dig through **3,200 × 3,200 (10,240,000)** deterministic, color-coded pixel blocks, unlock specialized physics balls, expand a **60-node interconnected Skill Tree**, uncover **28 handcrafted relics**, and hunt down the **single hidden Golden Pixel**.

---

## Features

- **10,240,000 destructible pixels** across 625 chunks (`128 × 128` each) with dirty-chunk rendering and fog of war.
- **Deterministic seeded world generation** using Mulberry32 PRNG and 2D FBM noise (exact parity between JS and Java — identical Golden Pixel coordinates for the same seed).
- **Color-coded block HP tiers** from `1-Hit Block` through `140-Hit Block`, plus:
  - **110 Shard (Upgrade) Blocks** — grant `+2 ✦` Skill Points, permanent bonuses, and `+1 Compass` ball.
  - **28 handcrafted hidden Relics** (1,623 relic pixels) — bonus currency and Archive stars.
  - **8 indestructible Silver Mystery Statues**.
  - **1 hidden Golden Pixel** — the win condition (with endless continue or new seed).
- **8 Ball Types** (7 dockable types + Compass) with Structure-of-Arrays (SoA) physics and spatial hash grid collisions capable of simulating thousands of balls smoothly:
  - `Striker` (Standard) — predictable bouncing miner (base cost: `15`)
  - `Crusher` (Smash) — heavy shockwave miner (base cost: `74`)
  - `Borer` (Directional) — drills straight horizontal or vertical shafts (base cost: `120`)
  - `Blight` (Poison) — spreads corrosive erosion across touching blocks (base cost: `160`)
  - `Vortex` (Magnet) — unlocked via Skill Tree; gravitational pulse, loot multiplier, rare seeker (base cost: `390`)
  - `Beam` (Laser) — unlocked via Skill Tree; fires piercing rays across distant blocks (base cost: `1,450`)
  - `Nova` (Bomb) — unlocked via Skill Tree; chain-reaction detonations (base cost: `2,700`)
  - `Compass` (Guiding) — earned from purple Shard Blocks (max stock: `10`); phases through blocks and steers toward the nearest Golden or White (`140-Hit`) pixel
- **60-node Skill Tree** (31 circle / 29 square nodes) with pan/zoom canvas and live stat scaling.
- **16 Achievements** and an in-game **Archive & Stats** view.
- **Procedural Audio** (ambient pentatonic soundtrack + throttled pitch-varied SFX) built with Web Audio API (Web) and `javax.sound.sampled` (Java).
- **Compatible v2 Save Format** using compact Base64-encoded modified-chunk delta bitsets (`2 KB` per chunk), with JSON Export/Import across both versions.

---

## Prerequisites

- **Web version:** Node.js **≥ 18** and npm
- **Java version:** JDK **21+** (optional: Apache Maven **3.9+**)

---

## Running the Game

### Option 1: Web Version (PixiJS)

```bash
npm install
npm start
```

Then open [http://127.0.0.1:4173](http://127.0.0.1:4173) in your browser.
To use a different port:

```bash
PORT=8080 npm start
```

### Option 2: Java Desktop Version (Swing / Java2D)

The Java port has **zero external dependencies**. It launches straight into gameplay with `0` balls and `80` pixels so you can drag and throw immediately.

**With `javac` / `java`:**

```bash
mkdir -p target/classes
javac --release 21 -encoding UTF-8 -d target/classes src/main/java/com/pixellith/*.java
java -cp target/classes com.pixellith.GameApp
```

**With Maven (executable JAR):**

```bash
mvn package
java -jar target/pixellith-10m-1.0.0.jar
```

---

## Controls

| Action | Input |
| :--- | :--- |
| Place & slingshot-throw selected ball | **Left-Drag** in open air |
| Select ball type | Click a slot on the **left** or **right** dock |
| Zoom in / out | **Scroll Wheel** |
| Pan camera | **Right-Drag**, **Middle-Drag**, **Shift-Drag**, **WASD**, or **Arrow Keys** |
| Open / close Skill Tree | **`U`**, **`Tab`**, or top-right **purple `✦`** box |
| Open / close Archive & Stats (Codex) | **`C`** or top-right **white `✦`** box |
| Toggle Minimap | **`M`** or bottom-left **`MAP`** button |
| Center camera on spawn `(1600, 1600)` | **`H`** |
| Pause / Resume | **`Space`** or bottom-left **`II`** button |
| Save game | **`Ctrl+S`** / **`Cmd+S`** or bottom-left **`SAV`** button |
| Close open overlay | **`Esc`** |

---

## Saves & Persistence

- **Web:** Autosaves every 30 seconds to IndexedDB (`pixellith_10m_db` / `saves` / `autosave_v1`). Export/Import JSON via **`CFG`**.
- **Java:** Autosaves every 30 seconds and on window close to `~/.pixellith10m/autosave_v1.json`. Export/Import JSON via **`CFG`**.
  - On startup, the Java app always starts fresh with `0` balls and `80` pixels rather than auto-loading the autosave file. You can load an exported save anytime via **`CFG` → `Import`**, or switch/reset seeds via **`CFG` → `New Seed`**.

Both versions share the same v2 delta-bitset JSON save format.

---

## Running Verification Tests

Both implementations include parity and physics stress tests (determinism, exact Golden Pixel/relic/upgrade counts, economy, poison spread, save/load roundtrip, Skill Tree graph integrity, and a 2,500-ball physics benchmark).

**JavaScript:**

```bash
npm test
```

**Java:**

```bash
javac --release 21 -encoding UTF-8 -d target/classes src/main/java/com/pixellith/*.java
javac --release 21 -encoding UTF-8 -cp target/classes -d target/test-classes src/test/java/com/pixellith/*.java
java -cp target/classes:target/test-classes com.pixellith.VerifyTest
```

---

## Project Structure

```text
.
├── index.html                  # Web entry point & HUD markup
├── styles.css                  # Web UI styling
├── server.js                   # Minimal zero-dependency static server (default port 4173)
├── package.json                # Node scripts & pixi.js dependency
├── pom.xml                     # Maven build config (Java 21, zero dependencies)
├── tests/
│   └── verify.mjs              # JS verification & stress-test suite
└── src/
    ├── *.js, ui/               # Web ES modules (world, physics, renderer, economy, skillTree, audio, save, i18n, etc.)
    ├── main/java/com/pixellith/
    │   ├── GameApp.java        # Swing desktop app, game loop, HUD & dialogs
    │   ├── World.java          # 3200x3200 procedural world, poison, fog, delta chunk export/import
    │   ├── PhysicsSystem.java  # SoA physics & spatial hash grid collisions
    │   ├── Renderer.java       # Java2D chunked world, balls, particles & minimap renderer
    │   ├── Economy.java        # Currency, ball unlocks, upgrades & PPS tracking
    │   ├── SkillTree.java      # 60-node skill tree graph definition
    │   ├── SkillTreePanel.java # Interactive pan/zoom Skill Tree overlay
    │   ├── ParticlePool.java   # Zero-GC pooled particles, rings & beams
    │   ├── Relics.java         # 28 relic sprites & 8 silver statue templates
    │   ├── AudioEngine.java    # Software synthesizer (javax.sound.sampled)
    │   ├── SaveManager.java    # Delta-bitset JSON persistence (dependency-free parser/writer)
    │   ├── AchievementManager.java
    │   ├── Constants.java
    │   ├── Rng.java            # Mulberry32 PRNG & 2D FBM noise
    │   └── I18n.java
    └── test/java/com/pixellith/
        └── VerifyTest.java     # Java verification & parity test suite
```

---

## Technical Highlights

- **Zero-GC SoA Physics:** Ball positions, velocities, radii, masses, types, charges, and cooldowns live in flat primitive arrays (`Float32Array` / `float[]`), with linked-list spatial hashing (`100 × 100` cells of `32 × 32` px) for ball-to-ball collisions.
- **Chunked Rendering:** Only dirty `128 × 128` chunks are rebuilt and re-uploaded (`BufferImageSource` in PixiJS / `DataBufferInt` in Java2D); offscreen chunks are culled each frame.
- **Compact Delta Saves:** Modified chunks serialize only an air/solid bitset (`2,048` bytes per dirty chunk) rather than the full 10.24M-pixel world array.

---

## License

No license is currently specified for this repository. Add a `LICENSE` file (e.g., MIT or Apache-2.0) before distributing or accepting external contributions.

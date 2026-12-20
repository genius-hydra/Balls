// Core world dimensions: 3200 x 3200 = 10,240,000 individual mineable pixel blocks!
export const WORLD_W = 3200;
export const WORLD_H = 3200;
export const TOTAL_PIXELS = WORLD_W * WORLD_H; // 10,240,000

export const CHUNK_SIZE = 128;
export const CHUNKS_X = WORLD_W / CHUNK_SIZE; // 25
export const CHUNKS_Y = WORLD_H / CHUNK_SIZE; // 25
export const TOTAL_CHUNKS = CHUNKS_X * CHUNKS_Y; // 625

export const FOG_CELL = 16;
export const FOG_W = WORLD_W / FOG_CELL; // 200
export const FOG_H = WORLD_H / FOG_CELL; // 200

export const MAX_BALLS = 5000;
export const GRID_CELL = 32;
export const GRID_W = WORLD_W / GRID_CELL; // 100
export const GRID_H = WORLD_H / GRID_CELL; // 100

// Colour-coded block materials — every block's colour directly communicates its hits-to-break HP!
export const MAT = {
  AIR: 0,
  TIER_1: 1,       // Ash Stone — 1 hit
  TIER_2: 2,       // Olive Shale — 2 hits
  TIER_3: 3,       // Rust Clay — 3 hits
  TIER_4: 4,       // Brick Red — 5 hits
  TIER_5: 5,       // Bright Emerald — 8 hits
  TIER_6: 6,       // Deep Cobalt — 14 hits
  TIER_7: 7,       // Bright Cyan — 22 hits
  TIER_8: 8,       // Royal Violet — 36 hits
  TIER_9: 9,       // Hot Magenta — 55 hits
  TIER_10: 10,     // Bright Gold — 85 hits
  TIER_11: 11,     // Hard White — 140 hits
  UPGRADE: 12,     // Special Upgrade Block (grants Upgrade Points!)
  RELIC: 13,       // Handcrafted hidden relic pixel
  BORDER: 14,      // Indestructible outer frame
  GOLDEN: 15,      // THE ONE Golden Pixel
  SILVER: 16,      // Indestructible Silver Mystery Statue pixel
};

// Backwards-compatible aliases used across modules
MAT.LOAM = MAT.TIER_1;
MAT.SANDSTONE = MAT.TIER_2;
MAT.MOSS = MAT.TIER_5;
MAT.COBALT = MAT.TIER_6;
MAT.BASALT = MAT.TIER_4;
MAT.AMETHYST = MAT.TIER_8;
MAT.OBSIDIAN = MAT.TIER_9;
MAT.REINFORCED = MAT.TIER_11;
MAT.RARE_CRYSTAL = MAT.TIER_7;
MAT.AMBER_VEIN = MAT.TIER_10;

export const MATERIAL_META = {
  [MAT.AIR]:     { hp: 0,     value: 0,       xp: 0,   mineable: false, name: 'Empty' },
  [MAT.TIER_1]:  { hp: 1,     value: 1,       xp: 1,   mineable: true,  name: '1-Hit Block' },
  [MAT.TIER_2]:  { hp: 2,     value: 2,       xp: 2,   mineable: true,  name: '2-Hit Block' },
  [MAT.TIER_3]:  { hp: 3,     value: 4,       xp: 3,   mineable: true,  name: '3-Hit Block' },
  [MAT.TIER_4]:  { hp: 5,     value: 7,       xp: 5,   mineable: true,  name: '5-Hit Block' },
  [MAT.TIER_5]:  { hp: 8,     value: 12,      xp: 8,   mineable: true,  name: '8-Hit Block' },
  [MAT.TIER_6]:  { hp: 14,    value: 20,      xp: 14,  mineable: true,  name: '14-Hit Block' },
  [MAT.TIER_7]:  { hp: 22,    value: 34,      xp: 22,  mineable: true,  name: '22-Hit Block' },
  [MAT.TIER_8]:  { hp: 36,    value: 55,      xp: 36,  mineable: true,  name: '36-Hit Block' },
  [MAT.TIER_9]:  { hp: 55,    value: 90,      xp: 55,  mineable: true,  name: '55-Hit Block' },
  [MAT.TIER_10]: { hp: 85,    value: 145,     xp: 85,  mineable: true,  name: '85-Hit Block' },
  [MAT.TIER_11]: { hp: 140,   value: 240,     xp: 140, mineable: true,  name: '140-Hit Block' },
  [MAT.UPGRADE]: { hp: 6,     value: 180,     xp: 120, mineable: true,  name: 'Shard Block' },
  [MAT.RELIC]:   { hp: 10,    value: 60,      xp: 40,  mineable: true,  name: 'Relic Block' },
  [MAT.BORDER]:  { hp: 65535, value: 0,       xp: 0,   mineable: false, name: 'Frame' },
  [MAT.GOLDEN]:  { hp: 10,    value: 1000000, xp: 50000, mineable: true, name: 'Golden Pixel' },
  [MAT.SILVER]:  { hp: 65535, value: 0,       xp: 0,   mineable: false, name: 'Silver Monolith' },
};

// Balanced, non-glaring colour per hit-count tier (matching game reference palette)
export const MAT_COLORS = {
  [MAT.AIR]:     [3, 10, 12],
  [MAT.TIER_1]:  [30, 168, 66],    // 1 hit  — rich emerald
  [MAT.TIER_2]:  [16, 166, 192],   // 2 hits — crisp cyan
  [MAT.TIER_3]:  [196, 172, 24],   // 3 hits — warm gold
  [MAT.TIER_4]:  [202, 100, 22],   // 5 hits — deep orange
  [MAT.TIER_5]:  [194, 34, 50],    // 8 hits — crimson red
  [MAT.TIER_6]:  [42, 86, 202],    // 14 hits — cobalt blue
  [MAT.TIER_7]:  [136, 46, 202],   // 22 hits — royal violet
  [MAT.TIER_8]:  [196, 36, 156],   // 36 hits — deep magenta
  [MAT.TIER_9]:  [200, 72, 118],   // 55 hits — muted rose
  [MAT.TIER_10]: [140, 192, 42],   // 85 hits — chartreuse
  [MAT.TIER_11]: [196, 206, 216],  // 140 hits — soft white
  [MAT.UPGRADE]: [188, 56, 224],   // pulsing star shard
  [MAT.RELIC]:   [206, 186, 132],
  [MAT.BORDER]:  [16, 20, 26],
  [MAT.GOLDEN]:  [236, 198, 38],
  [MAT.SILVER]:  [172, 180, 192],
};

// Flags byte layout
export const FLAG_POISONED = 1 << 0;
export const FLAG_DAMAGED = 1 << 1;
export const FLAG_SPECIAL_COLOR = 1 << 2;
export const FLAG_REVEALED_EDGE = 1 << 3;

export const RELIC_PALETTE = [
  [244, 232, 193], [201, 180, 134], [138, 118, 82],  [245, 194, 66],
  [196, 138, 34],  [76, 218, 235],  [44, 134, 178],  [235, 94, 126],
  [124, 224, 146], [186, 128, 245], [248, 250, 252], [78, 88, 108],
  [154, 166, 184], [255, 136, 56],  [54, 60, 76],    [255, 234, 122],
];

// 7 Unique Ball Types — NO color words in names!
export const BALL_TYPE = {
  STANDARD: 0,
  DIRECTIONAL: 1,
  SMASH: 2,
  POISON: 3,
  BOMB: 4,
  LASER: 5,
  MAGNET: 6,
  GUIDING: 7,
};

export const BALL_DEFS = [
  {
    id: BALL_TYPE.STANDARD,
    key: 'striker',
    name: 'Striker',
    short: 'Striker',
    color: [228, 234, 242],
    hex: '#d8dee8',
    radius: 0.27,
    mass: 1.0,
    baseSpeed: 54,
    baseDamage: 1.5,
    baseCost: 15,
    costScale: 1.18,
    unlockCost: 0,
    desc: 'Predictable bouncing miner.',
    upgrades: [
      { id: 'damage', name: 'Impact', desc: '+Hit power', max: 30, baseCost: 25, scale: 1.48 },
      { id: 'speed', name: 'Velocity', desc: '+Speed', max: 20, baseCost: 30, scale: 1.52 },
      { id: 'crit', name: 'Critical', desc: 'Chance for 3x hit', max: 15, baseCost: 60, scale: 1.65 },
      { id: 'value', name: 'Yield', desc: '+Block payout', max: 20, baseCost: 50, scale: 1.60 },
    ],
  },
  {
    id: BALL_TYPE.DIRECTIONAL,
    key: 'borer',
    name: 'Borer',
    short: 'Borer',
    color: [0, 214, 255],
    hex: '#00d6ff',
    radius: 0.28,
    mass: 1.4,
    baseSpeed: 76,
    baseDamage: 3.2,
    baseCost: 120,
    costScale: 1.23,
    unlockCost: 0, // Available right away just like reference!
    desc: 'Drills straight horizontal or vertical shafts.',
    upgrades: [
      { id: 'damage', name: 'Edge', desc: '+Line damage', max: 30, baseCost: 120, scale: 1.52 },
      { id: 'speed', name: 'Rail', desc: '+Linear speed', max: 20, baseCost: 150, scale: 1.58 },
      { id: 'pierce', name: 'Width', desc: '+Shaft width', max: 10, baseCost: 260, scale: 1.85 },
      { id: 'value', name: 'Yield', desc: '+Block payout', max: 20, baseCost: 180, scale: 1.62 },
    ],
  },
  {
    id: BALL_TYPE.SMASH,
    key: 'crusher',
    name: 'Crusher',
    short: 'Crusher',
    color: [255, 130, 20],
    hex: '#ff8214',
    radius: 0.31,
    mass: 3.4,
    baseSpeed: 50,
    baseDamage: 4.5,
    baseCost: 74,
    costScale: 1.24,
    unlockCost: 0, // Available right away on left bar just like reference!
    desc: 'Heavy shockwave impact across nearby blocks.',
    upgrades: [
      { id: 'damage', name: 'Seismic', desc: '+AoE damage', max: 30, baseCost: 110, scale: 1.55 },
      { id: 'radius', name: 'Radius', desc: '+Shockwave size', max: 14, baseCost: 180, scale: 1.75 },
      { id: 'speed', name: 'Momentum', desc: '+Speed', max: 18, baseCost: 140, scale: 1.58 },
      { id: 'value', name: 'Yield', desc: '+Block payout', max: 20, baseCost: 160, scale: 1.62 },
    ],
  },
  {
    id: BALL_TYPE.POISON,
    key: 'blight',
    name: 'Blight',
    short: 'Blight',
    color: [32, 238, 60],
    hex: '#20ee3c',
    radius: 0.285,
    mass: 1.1,
    baseSpeed: 52,
    baseDamage: 2.2,
    baseCost: 160,
    costScale: 1.26,
    unlockCost: 0, // Available right away just like reference!
    desc: 'Spreads corrosive erosion across touching blocks.',
    upgrades: [
      { id: 'damage', name: 'Potency', desc: '+Erosion DPS', max: 30, baseCost: 220, scale: 1.55 },
      { id: 'spread', name: 'Reach', desc: '+Spread distance', max: 14, baseCost: 340, scale: 1.75 },
      { id: 'duration', name: 'Linger', desc: '+Duration & cap', max: 16, baseCost: 300, scale: 1.68 },
      { id: 'value', name: 'Yield', desc: '+Block payout', max: 20, baseCost: 360, scale: 1.65 },
    ],
  },
  {
    id: BALL_TYPE.BOMB,
    key: 'nova',
    name: 'Nova',
    short: 'Nova',
    color: [240, 40, 52],
    hex: '#f02834',
    radius: 0.30,
    mass: 2.3,
    baseSpeed: 56,
    baseDamage: 12.0,
    baseCost: 2700,
    costScale: 1.30,
    unlockCost: 5200,
    desc: 'Detonates in chain-reaction blasts after bounces.',
    upgrades: [
      { id: 'damage', name: 'Charge', desc: '+Blast damage', max: 30, baseCost: 3000, scale: 1.60 },
      { id: 'radius', name: 'Blast', desc: '+Blast radius', max: 12, baseCost: 3600, scale: 1.82 },
      { id: 'fuse', name: 'Trigger', desc: 'Faster detonation', max: 10, baseCost: 3200, scale: 1.78 },
      { id: 'chain', name: 'Chain', desc: '+Chain spark', max: 15, baseCost: 3800, scale: 1.72 },
    ],
  },
  {
    id: BALL_TYPE.LASER,
    key: 'beam',
    name: 'Beam',
    short: 'Beam',
    color: [248, 232, 24],
    hex: '#f8e818',
    radius: 0.285,
    mass: 0.9,
    baseSpeed: 62,
    baseDamage: 8.0,
    baseCost: 1450,
    costScale: 1.30,
    unlockCost: 2600,
    desc: 'Fires piercing energy rays across distant blocks.',
    upgrades: [
      { id: 'damage', name: 'Output', desc: '+Beam damage', max: 30, baseCost: 1800, scale: 1.60 },
      { id: 'length', name: 'Range', desc: '+Beam length', max: 16, baseCost: 2200, scale: 1.72 },
      { id: 'rate', name: 'Cadence', desc: '+Fire rate', max: 15, baseCost: 2400, scale: 1.74 },
      { id: 'rays', name: 'Split', desc: '+Extra rays', max: 4, baseCost: 9000, scale: 3.1 },
    ],
  },
  {
    id: BALL_TYPE.MAGNET,
    key: 'vortex',
    name: 'Vortex',
    short: 'Vortex',
    color: [224, 38, 255],
    hex: '#e026ff',
    radius: 0.29,
    mass: 1.5,
    baseSpeed: 60,
    baseDamage: 5.0,
    baseCost: 390,
    costScale: 1.28,
    unlockCost: 900,
    desc: 'Gravitational pulse, loot multiplier & rare seeker.',
    upgrades: [
      { id: 'damage', name: 'Flux', desc: '+Field damage', max: 28, baseCost: 500, scale: 1.58 },
      { id: 'field', name: 'Reach', desc: '+Field radius', max: 14, baseCost: 650, scale: 1.74 },
      { id: 'mult', name: 'Siphon', desc: '+Loot multiplier', max: 20, baseCost: 700, scale: 1.68 },
      { id: 'seek', name: 'Attune', desc: '+Rare seeking', max: 12, baseCost: 850, scale: 1.70 },
    ],
  },
  {
    id: BALL_TYPE.GUIDING,
    key: 'seeker',
    name: 'Compass',
    short: 'Compass',
    color: [216, 236, 248],
    hex: '#d8ecf8',
    radius: 0.285,
    mass: 1.0,
    baseSpeed: 72,
    baseDamage: 0,
    baseCost: 0,
    costScale: 1.0,
    unlockCost: 0,
    desc: 'Guides toward Golden & White pixels. Earned from purple blocks.',
    upgrades: [],
  },
];

// Ordering shown in left-side vertical square dock (matches crisp screenshot layout!)
export const DOCK_ORDER = [
  BALL_TYPE.SMASH,       // Orange square — Crusher
  BALL_TYPE.DIRECTIONAL, // Cyan square — Borer
  BALL_TYPE.POISON,      // Green square — Blight
  BALL_TYPE.STANDARD,    // Grey/White square — Striker
  BALL_TYPE.MAGNET,      // Magenta square — Vortex
  BALL_TYPE.LASER,       // Yellow square — Beam
  BALL_TYPE.BOMB,        // Red square — Nova
];

export const GLOBAL_UPGRADES = [
  { id: 'valueMult', name: 'Alchemy', desc: '+25% value for destroyed blocks', max: 40, baseCost: 120, scale: 1.62 },
  { id: 'ballCap', name: 'Capacity', desc: '+150 max active balls', max: 30, baseCost: 300, scale: 1.72 },
  { id: 'clickPower', name: 'Pulse', desc: 'Stronger click break power', max: 20, baseCost: 40, scale: 1.50 },
  { id: 'globalSpeed', name: 'Velocity', desc: '+10% speed for all balls', max: 20, baseCost: 650, scale: 1.68 },
  { id: 'globalDamage', name: 'Overdrive', desc: '+20% damage for all balls', max: 30, baseCost: 800, scale: 1.66 },
  { id: 'poisonCap', name: 'Contagion', desc: '+2500 max poisoned blocks', max: 12, baseCost: 1200, scale: 1.78 },
  { id: 'sonar', name: 'Resonance', desc: 'Subtle warm/cold signal toward the Golden Pixel', max: 5, baseCost: 15000, scale: 2.8 },
];

export const ACHIEVEMENTS = [
  { id: 'first_blood', name: 'First Chip', desc: 'Break 100 blocks.', target: 100, stat: 'destroyed' },
  { id: 'miner_10k', name: 'Shaft Maker', desc: 'Break 10,000 blocks.', target: 10000, stat: 'destroyed' },
  { id: 'miner_100k', name: 'Excavator', desc: 'Break 100,000 blocks.', target: 100000, stat: 'destroyed' },
  { id: 'miner_1m', name: 'Millionth Block', desc: 'Break 1,000,000 blocks.', target: 1000000, stat: 'destroyed' },
  { id: 'swarm_50', name: 'Momentum', desc: 'Control 50 active balls.', target: 50, stat: 'balls' },
  { id: 'swarm_250', name: 'Cascade', desc: 'Control 250 active balls.', target: 250, stat: 'balls' },
  { id: 'swarm_1000', name: 'Swarm', desc: 'Control 1,000 active balls.', target: 1000, stat: 'balls' },
  { id: 'upgrade_1', name: 'First Shard', desc: 'Find 1 Upgrade Block.', target: 1, stat: 'upgradesFound' },
  { id: 'upgrade_15', name: 'Shard Seeker', desc: 'Find 15 Upgrade Blocks.', target: 15, stat: 'upgradesFound' },
  { id: 'relic_1', name: 'Ancient Trace', desc: 'Uncover 1 Relic.', target: 1, stat: 'relicsFound' },
  { id: 'relic_10', name: 'Archivist', desc: 'Uncover 10 Relics.', target: 10, stat: 'relicsFound' },
  { id: 'relic_all', name: 'Complete Archive', desc: 'Uncover all 28 Relics.', target: 28, stat: 'relicsFound' },
  { id: 'all_balls', name: 'Full Roster', desc: 'Unlock all 7 ball types.', target: 7, stat: 'unlockedTypes' },
  { id: 'explore_25', name: 'Surveyor', desc: 'Explore 25% of the world.', target: 25, stat: 'explorePct' },
  { id: 'explore_75', name: 'Voyager', desc: 'Explore 75% of the world.', target: 75, stat: 'explorePct' },
  { id: 'golden_pixel', name: 'The Golden Pixel', desc: 'Discover the one hidden Golden Pixel.', target: 1, stat: 'goldenFound' },
];

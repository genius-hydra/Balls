// Grid-Aligned Cluster Skill Tree — 1:1 visual recreation of the reference screenshot!
// Arranged in tight orthogonal clusters by colour (each matching a ball type or global mastery):
//   Orange (Crusher), Grey/White (Striker), Cyan (Borer), Green (Blight),
//   Magenta (Vortex), Yellow (Beam), Red (Nova), Purple (Core / Discovery).
// ZERO colour words in ball or node names!
// Nodes spend Upgrade Points (♦ earned from Leveling Up & Upgrade Shard Blocks).

export const SKILL_BRANCHES = {
  crusher:   { label: 'Crusher',   color: '#ff8214' }, // Orange
  striker:   { label: 'Striker',   color: '#c8d2de' }, // Grey/White
  borer:     { label: 'Borer',     color: '#00d6ff' }, // Cyan
  blight:    { label: 'Blight',    color: '#20ee3c' }, // Green
  vortex:    { label: 'Vortex',    color: '#e026ff' }, // Magenta
  beam:      { label: 'Beam',      color: '#f8e818' }, // Yellow
  nova:      { label: 'Nova',      color: '#f02834' }, // Red
  discovery: { label: 'Mastery',   color: '#a855f7' }, // Purple
};

// Crisp minimal pixel-inspired SVG icons (centered at 0,0)
export const SKILL_ICONS = {
  sword:  '<path d="M-7 7 L5 -5 M2 -7 L7 -7 L7 -2 M-4 1 L-1 4 M-7 7 L-5 5" stroke-width="2.2" />',
  speed:  '<circle cx="4" cy="4" r="3.4" fill="currentColor" stroke="none" /><path d="M-8 -6 L-1 0 M-8 -1 L-3 3 M-4 -8 L2 -3" stroke-width="1.9" />',
  plus:   '<circle cx="-1" cy="1" r="4.8" fill="currentColor" stroke="none" /><path d="M6 -7 V-2 M3.5 -4.5 H8.5" stroke-width="2" />',
  count:  '<path d="M-6 -2 A6.5 6.5 0 1 1 -1 6" stroke-width="1.9" /><path d="M-8 -3 L-5.5 0 L-3 -3.5" stroke-width="1.7" /><circle cx="-1" cy="3" r="1.4" fill="currentColor" stroke="none" /><circle cx="2.5" cy="3" r="1.4" fill="currentColor" stroke="none" /><circle cx="0.7" cy="0" r="1.4" fill="currentColor" stroke="none" />',
  repeat: '<path d="M-6 -1 A6.2 6.2 0 1 1 -1 6" stroke-width="2" /><path d="M-8 -2 L-5.5 1 L-3 -2.5" stroke-width="1.8" />',
  timer:  '<path d="M-5 -6 H5 M-5 6 H5 M-4 -6 L4 6 M4 -6 L-4 6" stroke-width="1.8" />',
  blast:  '<circle r="2.8" fill="currentColor" stroke="none" /><path d="M0 -9 V-5 M0 5 V9 M-9 0 H-5 M5 0 H9 M-6.5 -6.5 L-3.8 -3.8 M6.5 -6.5 L3.8 -3.8 M-6.5 6.5 L-3.8 3.8 M6.5 6.5 L3.8 3.8" stroke-width="1.8" />',
  skull:  '<circle cy="-1.5" r="5" /><path d="M-3 5 V7 M0 5 V7 M3 5 V7" /><circle cx="-2" cy="-1.5" r="1.2" fill="currentColor" stroke="none" /><circle cx="2" cy="-1.5" r="1.2" fill="currentColor" stroke="none" />',
  bolt:   '<path d="M1 -8 L-5 1 H0 L-1 8 L5 -1 H0 Z" fill="currentColor" stroke="none" />',
  up:     '<path d="M0 -7 L6 -1 H2.5 V7 H-2.5 V-1 H-6 Z" fill="currentColor" stroke="none" />',
  star:   '<path d="M0 -8 L2.4 -2.4 L8 0 L2.4 2.4 L0 8 L-2.4 2.4 L-8 0 L-2.4 -2.4 Z" fill="currentColor" stroke="none" />',
  radar:  '<circle r="6.8" /><circle r="3.2" /><path d="M0 0 L4.5 -4.5" stroke-width="1.8" />',
};

// Grid step size = 62px. Every node sits cleanly on integer (gx, gy) coordinates
// so clusters pack densely with razor-sharp orthogonal dotted connectors & hub dots!
export const GRID_STEP = 62;

// Hub anchor dots (tiny concentric circles at branch endpoints/splits, matching screenshot!)
export const SKILL_HUBS = [
  { x: -6, y: 1, branch: 'blight' },
  { x: -5, y: 0, branch: 'borer' },
  { x: 1, y: 0, branch: 'borer' },
  { x: -5, y: -3, branch: 'crusher' },
  { x: -2, y: -4, branch: 'striker' },
  { x: 0, y: -3, branch: 'nova' },
  { x: 5, y: -1, branch: 'beam' },
  { x: 1, y: 1, branch: 'vortex' },
  { x: -2, y: 3, branch: 'borer' },
  { x: -5, y: 2, branch: 'blight' },
];

// Each node: { id, name, branch, shape ('square'|'circle'), gx, gy, prereqs, icon, max, cost, effectDesc, stat }
export const SKILL_NODES = [
  // ═══ PURPLE CLUSTER — MASTERY & DISCOVERY (Top-Left) ═══
  { id: 'm_value_1', name: 'Block Yield I', branch: 'discovery', shape: 'square', icon: 'up', gx: -3, gy: -4, prereqs: ['s_dmg_1'], max: 1, cost: 1, desc: '+30% currency from every block', stat: { globalVal: 0.30 } },
  { id: 'm_value_2', name: 'Block Yield II', branch: 'discovery', shape: 'square', icon: 'up', gx: -3, gy: -5, prereqs: ['m_value_1'], max: 1, cost: 2, desc: '+45% currency from every block', stat: { globalVal: 0.45 } },
  { id: 'm_xp', name: 'Insight Flow', branch: 'discovery', shape: 'circle', icon: 'speed', gx: -4, gy: -5, prereqs: ['m_value_2'], max: 1, cost: 2, desc: '+40% Level XP gained per break', stat: { xpMult: 0.40 } },
  { id: 'm_cap_1', name: 'Swarm Slot', branch: 'discovery', shape: 'circle', icon: 'repeat', gx: -2, gy: -4, prereqs: ['m_value_1'], max: 1, cost: 2, desc: '+200 max active balls', stat: { ballCap: 200 } },
  { id: 'm_relic', name: 'Archive Sense', branch: 'discovery', shape: 'square', icon: 'plus', gx: -3, gy: -3, prereqs: ['s_dmg_1'], max: 1, cost: 1, desc: '+50% Relic & Shard payouts', stat: { relicMult: 0.50 } },
  { id: 'm_sonar', name: 'Resonance', branch: 'discovery', shape: 'circle', icon: 'radar', gx: -2, gy: -5, prereqs: ['m_cap_1'], max: 1, cost: 3, desc: 'Warm/cold Golden Pixel signal', stat: { sonar: 1 } },

  // ═══ GREY/WHITE CLUSTER — STRIKER (Center-Left) ═══
  { id: 's_dmg_1', name: 'Striker Power I', branch: 'striker', shape: 'square', icon: 'sword', gx: -1, gy: -3, prereqs: [], max: 1, cost: 1, desc: '+35% Striker damage', stat: { ballDmg: [0, 0.35] } },
  { id: 's_dmg_2', name: 'Striker Power II', branch: 'striker', shape: 'square', icon: 'sword', gx: -1, gy: -2, prereqs: ['s_dmg_1'], max: 1, cost: 1, desc: '+45% Striker damage', stat: { ballDmg: [0, 0.45] } },
  { id: 's_dmg_3', name: 'Striker Edge', branch: 'striker', shape: 'square', icon: 'sword', gx: -1, gy: -1, prereqs: ['s_dmg_2'], max: 1, cost: 2, desc: '+65% Striker damage', stat: { ballDmg: [0, 0.65] } },
  { id: 's_spd_1', name: 'Striker Pace', branch: 'striker', shape: 'circle', icon: 'speed', gx: -2, gy: -2, prereqs: ['s_dmg_2'], max: 1, cost: 1, desc: '+18% Striker speed', stat: { ballSpd: [0, 0.18] } },
  { id: 's_spd_2', name: 'Striker Burst', branch: 'striker', shape: 'circle', icon: 'speed', gx: -1, gy: -4, prereqs: ['s_dmg_1'], max: 1, cost: 2, desc: '+22% Striker speed', stat: { ballSpd: [0, 0.22] } },
  { id: 's_plus', name: 'Striker Spawn', branch: 'striker', shape: 'square', icon: 'plus', gx: -2, gy: -1, prereqs: ['s_spd_1'], max: 1, cost: 2, desc: '+20% Striker value yield', stat: { ballVal: [0, 0.20] } },
  { id: 's_crit', name: 'Striker Cycle', branch: 'striker', shape: 'circle', icon: 'repeat', gx: 0, gy: -1, prereqs: ['s_dmg_3'], max: 1, cost: 2, desc: '+15% global crit chance', stat: { crit: 0.15 } },

  // ═══ ORANGE CLUSTER — CRUSHER (Middle Left) ═══
  { id: 'c_dmg_1', name: 'Crusher Impact I', branch: 'crusher', shape: 'square', icon: 'sword', gx: -3, gy: -2, prereqs: [], max: 1, cost: 1, desc: '+40% Crusher damage', stat: { ballDmg: [2, 0.40] } },
  { id: 'c_dmg_2', name: 'Crusher Impact II', branch: 'crusher', shape: 'square', icon: 'sword', gx: -4, gy: -2, prereqs: ['c_dmg_1'], max: 1, cost: 1, desc: '+50% Crusher damage', stat: { ballDmg: [2, 0.50] } },
  { id: 'c_dmg_3', name: 'Crusher Core', branch: 'crusher', shape: 'circle', icon: 'sword', gx: -4, gy: -3, prereqs: ['c_dmg_2'], max: 1, cost: 2, desc: '+60% Crusher damage', stat: { ballDmg: [2, 0.60] } },
  { id: 'c_rad_1', name: 'Crusher Area I', branch: 'crusher', shape: 'square', icon: 'sword', gx: -3, gy: -1, prereqs: ['c_dmg_1'], max: 1, cost: 1, desc: '+25% Crusher smash radius', stat: { smashRad: 0.25 } },
  { id: 'c_rad_2', name: 'Crusher Area II', branch: 'crusher', shape: 'circle', icon: 'repeat', gx: -4, gy: -1, prereqs: ['c_rad_1'], max: 1, cost: 2, desc: '+30% Crusher smash radius', stat: { smashRad: 0.30 } },
  { id: 'c_spd', name: 'Crusher Drive', branch: 'crusher', shape: 'circle', icon: 'speed', gx: -3, gy: -3, prereqs: ['c_dmg_1'], max: 1, cost: 2, desc: '+20% Crusher speed', stat: { ballSpd: [2, 0.20] } },
  { id: 'c_swarm', name: 'Crusher Trio', branch: 'crusher', shape: 'circle', icon: 'count', gx: -4, gy: -1, prereqs: ['c_rad_1'], max: 1, cost: 2, desc: '+150 max balls & +25% AoE', stat: { ballCap: 150 }, hidden: true },

  // ═══ CYAN CLUSTER — BORER (Horizontal Spine Across Center!) ═══
  { id: 'b_dmg_1', name: 'Borer Edge I', branch: 'borer', shape: 'circle', icon: 'sword', gx: -4, gy: 0, prereqs: [], max: 1, cost: 1, desc: '+40% Borer damage', stat: { ballDmg: [1, 0.40] } },
  { id: 'b_dmg_2', name: 'Borer Edge II', branch: 'borer', shape: 'square', icon: 'sword', gx: -3, gy: 0, prereqs: ['b_dmg_1'], max: 1, cost: 1, desc: '+50% Borer damage', stat: { ballDmg: [1, 0.50] } },
  { id: 'b_plus', name: 'Borer Shaft', branch: 'borer', shape: 'square', icon: 'plus', gx: -2, gy: 0, prereqs: ['b_dmg_2'], max: 1, cost: 2, desc: '+1 Borer shaft width', stat: { dirWidth: 1 } },
  { id: 'b_spd_1', name: 'Borer Rail I', branch: 'borer', shape: 'square', icon: 'speed', gx: -1, gy: 0, prereqs: ['b_plus'], max: 1, cost: 1, desc: '+16% Borer speed', stat: { ballSpd: [1, 0.16] } },
  { id: 'b_spd_2', name: 'Borer Rail II', branch: 'borer', shape: 'square', icon: 'speed', gx: 0, gy: 0, prereqs: ['b_spd_1'], max: 1, cost: 2, desc: '+20% Borer speed', stat: { ballSpd: [1, 0.20] } },
  { id: 'b_spd_3', name: 'Borer Overclock', branch: 'borer', shape: 'circle', icon: 'speed', gx: 1, gy: 0, prereqs: ['b_spd_2'], max: 1, cost: 2, desc: '+25% Borer speed', stat: { ballSpd: [1, 0.25] } },
  { id: 'b_val_1', name: 'Borer Yield', branch: 'borer', shape: 'circle', icon: 'repeat', gx: -2, gy: 1, prereqs: ['b_plus'], max: 1, cost: 2, desc: '+35% Borer block payout', stat: { ballVal: [1, 0.35] } },
  { id: 'b_cap', name: 'Borer Reserve', branch: 'borer', shape: 'square', icon: 'count', gx: -2, gy: 2, prereqs: ['b_val_1'], max: 1, cost: 2, desc: '+200 max active balls', stat: { ballCap: 200 } },
  { id: 'b_timer', name: 'Borer Echo', branch: 'borer', shape: 'square', icon: 'timer', gx: -1, gy: 1, prereqs: ['b_spd_1'], max: 1, cost: 2, desc: '+45% Borer damage', stat: { ballDmg: [1, 0.45] } },

  // ═══ GREEN CLUSTER — BLIGHT (Lower Left) ═══
  { id: 'p_root', name: 'Blight Spore', branch: 'blight', shape: 'circle', icon: 'blast', gx: -5, gy: 1, prereqs: [], max: 1, cost: 1, desc: '+40% Blight erosion DPS', stat: { ballDmg: [3, 0.40] } },
  { id: 'p_tox_1', name: 'Toxin Edge', branch: 'blight', shape: 'square', icon: 'skull', gx: -4, gy: 1, prereqs: ['p_root'], max: 1, cost: 1, desc: '+50% Blight DPS', stat: { ballDmg: [3, 0.50] } },
  { id: 'p_tox_2', name: 'Deep Acid', branch: 'blight', shape: 'square', icon: 'skull', gx: -3, gy: 1, prereqs: ['p_tox_1'], max: 1, cost: 2, desc: '+1 spread radius', stat: { poisonSpread: 1 } },
  { id: 'p_dur_1', name: 'Linger I', branch: 'blight', shape: 'circle', icon: 'skull', gx: -4, gy: 2, prereqs: ['p_root'], max: 1, cost: 1, desc: '+2.5s poison duration', stat: { poisonDur: 2.5 } },
  { id: 'p_dur_2', name: 'Linger II', branch: 'blight', shape: 'circle', icon: 'timer', gx: -3, gy: 2, prereqs: ['p_dur_1'], max: 1, cost: 2, desc: '+6000 max poison cap', stat: { poisonCap: 6000 } },
  { id: 'p_spd', name: 'Blight Flow', branch: 'blight', shape: 'circle', icon: 'speed', gx: -3, gy: 3, prereqs: ['p_dur_2'], max: 1, cost: 2, desc: '+22% Blight speed', stat: { ballSpd: [3, 0.22] } },

  // ═══ MAGENTA CLUSTER — VORTEX (Lower Center) ═══
  { id: 'v_unlock', name: 'Unlock Vortex', branch: 'vortex', shape: 'square', icon: 'plus', gx: 0, gy: 1, prereqs: ['b_spd_2'], max: 1, cost: 2, desc: 'Unlocks Vortex gravity ball +1 free', stat: { unlockBall: 6 } },
  { id: 'v_dmg_1', name: 'Vortex Pulse', branch: 'vortex', shape: 'square', icon: 'sword', gx: 1, gy: 1, prereqs: ['v_unlock'], max: 1, cost: 2, desc: '+50% Vortex damage', stat: { ballDmg: [6, 0.50] } },
  { id: 'v_dmg_2', name: 'Vortex Core', branch: 'vortex', shape: 'circle', icon: 'sword', gx: 2, gy: 1, prereqs: ['v_dmg_1'], max: 1, cost: 3, desc: '+70% Vortex damage', stat: { ballDmg: [6, 0.70] } },
  { id: 'v_spd', name: 'Vortex Drift', branch: 'vortex', shape: 'circle', icon: 'speed', gx: 0, gy: 2, prereqs: ['v_unlock'], max: 1, cost: 2, desc: '+24% Vortex speed', stat: { ballSpd: [6, 0.24] } },
  { id: 'v_rad', name: 'Vortex Pull', branch: 'vortex', shape: 'circle', icon: 'repeat', gx: 1, gy: 2, prereqs: ['v_dmg_1'], max: 1, cost: 2, desc: '+45% Vortex payout mult', stat: { ballVal: [6, 0.45] } },
  { id: 'v_siphon', name: 'Vortex Halo', branch: 'vortex', shape: 'circle', icon: 'count', gx: 2, gy: 2, prereqs: ['v_rad'], max: 1, cost: 3, desc: '+60% global value yield', stat: { globalVal: 0.60 } },

  // ═══ RED CLUSTER — NOVA (Upper/Middle Right) ═══
  { id: 'n_unlock', name: 'Unlock Nova', branch: 'nova', shape: 'square', icon: 'plus', gx: 1, gy: -1, prereqs: ['s_crit'], max: 1, cost: 3, desc: 'Unlocks Nova explosive ball +1 free', stat: { unlockBall: 4 } },
  { id: 'n_dmg_1', name: 'Nova Charge I', branch: 'nova', shape: 'square', icon: 'sword', gx: 1, gy: -2, prereqs: ['n_unlock'], max: 1, cost: 2, desc: '+50% Nova damage', stat: { ballDmg: [4, 0.50] } },
  { id: 'n_dmg_2', name: 'Nova Charge II', branch: 'nova', shape: 'square', icon: 'sword', gx: 1, gy: -3, prereqs: ['n_dmg_1'], max: 1, cost: 2, desc: '+65% Nova damage', stat: { ballDmg: [4, 0.65] } },
  { id: 'n_dmg_3', name: 'Nova Fury', branch: 'nova', shape: 'circle', icon: 'sword', gx: 1, gy: -4, prereqs: ['n_dmg_2'], max: 1, cost: 3, desc: '+90% Nova damage', stat: { ballDmg: [4, 0.90] } },
  { id: 'n_rad_1', name: 'Nova Blast I', branch: 'nova', shape: 'square', icon: 'blast', gx: 2, gy: -2, prereqs: ['n_dmg_1'], max: 1, cost: 2, desc: '+25% Nova explosion radius', stat: { bombRad: 0.25 } },
  { id: 'n_rad_2', name: 'Nova Blast II', branch: 'nova', shape: 'square', icon: 'blast', gx: 2, gy: -3, prereqs: ['n_rad_1'], max: 1, cost: 3, desc: '+30% Nova explosion radius', stat: { bombRad: 0.30 } },
  { id: 'n_rad_3', name: 'Supernova', branch: 'nova', shape: 'circle', icon: 'blast', gx: 2, gy: -4, prereqs: ['n_rad_2'], max: 1, cost: 4, desc: '+40% blast radius & chain', stat: { bombRad: 0.40 } },
  { id: 'n_spd', name: 'Nova Spark', branch: 'nova', shape: 'circle', icon: 'speed', gx: 0, gy: -3, prereqs: ['n_dmg_2'], max: 1, cost: 2, desc: '+25% Nova speed', stat: { ballSpd: [4, 0.25] } },
  { id: 'n_chain', name: 'Chain Spark', branch: 'nova', shape: 'circle', icon: 'repeat', gx: 2, gy: -1, prereqs: ['n_unlock'], max: 1, cost: 2, desc: '+50% chain trigger power', stat: { chainBonus: 0.50 } },
  { id: 'n_fuse', name: 'Quick Fuse', branch: 'nova', shape: 'circle', icon: 'timer', gx: 2, gy: 0, prereqs: ['n_chain'], max: 1, cost: 3, desc: '-1 bounce to detonate', stat: { fuseCut: 1 } },

  // ═══ YELLOW CLUSTER — BEAM (Far Right!) ═══
  { id: 'l_unlock', name: 'Unlock Beam', branch: 'beam', shape: 'square', icon: 'plus', gx: 3, gy: -1, prereqs: ['n_chain'], max: 1, cost: 3, desc: 'Unlocks Beam laser ball +1 free', stat: { unlockBall: 5 } },
  { id: 'l_rate_1', name: 'Pulse Rate I', branch: 'beam', shape: 'square', icon: 'bolt', gx: 4, gy: -1, prereqs: ['l_unlock'], max: 1, cost: 2, desc: '+25% Beam fire rate', stat: { laserRate: 0.25 } },
  { id: 'l_rate_2', name: 'Pulse Rate II', branch: 'beam', shape: 'square', icon: 'bolt', gx: 4, gy: 0, prereqs: ['l_rate_1'], max: 1, cost: 2, desc: '+30% Beam fire rate', stat: { laserRate: 0.30 } },
  { id: 'l_rate_3', name: 'Pulse Surge', branch: 'beam', shape: 'circle', icon: 'bolt', gx: 4, gy: 1, prereqs: ['l_rate_2'], max: 1, cost: 3, desc: '+35% Beam fire rate', stat: { laserRate: 0.35 } },
  { id: 'l_len_1', name: 'Focal Reach I', branch: 'beam', shape: 'circle', icon: 'speed', gx: 5, gy: -1, prereqs: ['l_rate_1'], max: 1, cost: 2, desc: '+40% Beam length', stat: { laserLen: 0.40 } },
  { id: 'l_len_2', name: 'Focal Reach II', branch: 'beam', shape: 'circle', icon: 'speed', gx: 5, gy: 0, prereqs: ['l_len_1'], max: 1, cost: 3, desc: '+50% Beam length', stat: { laserLen: 0.50 } },
  { id: 'l_dmg', name: 'Prism Output', branch: 'beam', shape: 'circle', icon: 'sword', gx: 6, gy: -1, prereqs: ['l_len_1'], max: 1, cost: 3, desc: '+75% Beam damage', stat: { ballDmg: [5, 0.75] } },
  { id: 'l_split', name: 'Extra Ray', branch: 'beam', shape: 'square', icon: 'count', gx: 3, gy: -2, prereqs: ['l_unlock'], max: 1, cost: 3, desc: '+1 simultaneous laser ray', stat: { laserRays: 1 } },
  { id: 'l_split_2', name: 'Star Array', branch: 'beam', shape: 'circle', icon: 'repeat', gx: 3, gy: -3, prereqs: ['l_split'], max: 1, cost: 4, desc: '+1 extra laser ray', stat: { laserRays: 1 } },
  { id: 'l_gold', name: 'Golden Sight', branch: 'beam', shape: 'circle', icon: 'star', gx: 5, gy: 1, prereqs: ['l_len_2'], max: 1, cost: 4, desc: '+80% global pixel yield', stat: { globalVal: 0.80 } },
].filter((n) => !n.hidden);

export const SKILL_NODE_MAP = new Map(SKILL_NODES.map((n) => [n.id, n]));

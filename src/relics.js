// 28 handcrafted pixel-art relics hidden across the 10M-pixel world.
// Each character maps to a RELIC_PALETTE index ('.' = leave world rock, '0'-'f' = palette index).

const CHAR_TO_PAL = {
  '0': 0, '1': 1, '2': 2, '3': 3, '4': 4, '5': 5, '6': 6, '7': 7,
  '8': 8, '9': 9, 'a': 10, 'b': 11, 'c': 12, 'd': 13, 'e': 14, 'f': 15,
};

function makeSprite(rows) {
  const h = rows.length;
  const w = rows[0].length;
  const pixels = [];
  for (let y = 0; y < h; y++) {
    const row = rows[y];
    for (let x = 0; x < w; x++) {
      const ch = row[x];
      if (ch && ch !== '.' && ch !== ' ') {
        pixels.push([x, y, CHAR_TO_PAL[ch] ?? 0]);
      }
    }
  }
  return { w, h, pixels };
}

const TEMPLATES = [
  {
    id: 'compass',
    name: 'Ancient Compass Rose',
    lore: 'Its iron needle still trembles toward something buried deep.',
    reward: 250,
    minR: 0.08, maxR: 0.35,
    sprite: makeSprite([
      '.....5.....',
      '....5a5....',
      '...e111e...',
      '..e13331e..',
      '.513f5f315.',
      '5a135a531a5',
      '.513f5f315.',
      '..e13331e..',
      '...e111e...',
      '....5a5....',
      '.....5.....',
    ]),
  },
  {
    id: 'ammonite',
    name: 'Fossilized Ammonite',
    lore: 'A spiraled ocean shell sealed inside stone millennia ago.',
    reward: 300,
    minR: 0.08, maxR: 0.38,
    sprite: makeSprite([
      '...01110...',
      '..0122210..',
      '.012011210.',
      '01202221210',
      '01202011210',
      '01202021210',
      '01202222210',
      '.012000120.',
      '..0122210..',
      '...01110...',
    ]),
  },
  {
    id: 'crown',
    name: 'Sunken Crown',
    lore: 'Forged for a sovereign who ruled before the great burying.',
    reward: 600,
    minR: 0.14, maxR: 0.45,
    sprite: makeSprite([
      '3...3f3...3',
      '33..3a3..33',
      '343.373.343',
      '34333433343',
      '35443f34453',
      '34444444443',
      '43f33733f34',
      '44444444444',
    ]),
  },
  {
    id: 'key',
    name: 'Cryptic Key',
    lore: 'No lock remains, yet the teeth still catch the light.',
    reward: 420,
    minR: 0.10, maxR: 0.42,
    sprite: makeSprite([
      '..333..',
      '.3f.f3.',
      '.3.5.3.',
      '.3f.f3.',
      '..343..',
      '...4...',
      '...433.',
      '...4...',
      '...4333',
      '...4...',
      '...43..',
    ]),
  },
  {
    id: 'crystal_heart',
    name: 'Crystal Heart',
    lore: 'It hums softly when struck by wandering spheres.',
    reward: 750,
    minR: 0.16, maxR: 0.50,
    sprite: makeSprite([
      '..77...77..',
      '.7aa7.7777.',
      '7a777777777',
      '77777777777',
      '77777777777',
      '.777777777.',
      '..7777777..',
      '...77777...',
      '....777....',
      '.....7.....',
    ]),
  },
  {
    id: 'gear',
    name: 'Clockwork Gear',
    lore: 'Part of a colossal subterranean engine lost to time.',
    reward: 500,
    minR: 0.12, maxR: 0.46,
    sprite: makeSprite([
      '....ccc....',
      '.cc.cbc.cc.',
      '.ccccbcccc.',
      '..ccbbbcc..',
      'ccbbeeebbcc',
      'ccbbeaeebcc',
      'ccbbeeebbcc',
      '..ccbbbcc..',
      '.ccccbcccc.',
      '.cc.cbc.cc.',
      '....ccc....',
    ]),
  },
  {
    id: 'helmet',
    name: 'Lost Explorer Helm',
    lore: 'The visor reflects an unbroken horizon of stone.',
    reward: 900,
    minR: 0.22, maxR: 0.58,
    sprite: makeSprite([
      '..0000000..',
      '.0aaaaaa00.',
      '0a666665aa0',
      '06655a56660',
      '06656666660',
      '06666666660',
      '00666666600',
      '.0ccbbbbc0.',
      '.0c33333c0.',
      '..0ccccc0..',
    ]),
  },
  {
    id: 'chalice',
    name: 'Gilded Chalice (Decoy)',
    lore: 'Bright gold, yes—but not the singular pixel you seek.',
    reward: 1100,
    minR: 0.25, maxR: 0.65,
    sprite: makeSprite([
      '3f333333f3',
      '34f3333f43',
      '.34333343.',
      '..343343..',
      '...3443...',
      '....44....',
      '....44....',
      '...3443...',
      '..3f44f3..',
      '.44444444.',
    ]),
  },
  {
    id: 'monolith',
    name: 'Runic Monolith',
    lore: 'Seven glowing glyphs carved along a basalt pillar.',
    reward: 850,
    minR: 0.20, maxR: 0.60,
    sprite: makeSprite([
      '..eee..',
      '.e555e.',
      '.e5e5e.',
      '.eeeee.',
      '.e8e8e.',
      '.e888e.',
      '.eeeee.',
      '.e9e9e.',
      '.e999e.',
      '.eeeee.',
      'eecccee',
    ]),
  },
  {
    id: 'anchor',
    name: 'Iron Anchor',
    lore: 'How did a ship’s anchor sink into solid bedrock?',
    reward: 580,
    minR: 0.14, maxR: 0.50,
    sprite: makeSprite([
      '....ccc....',
      '....c.c....',
      '...ccccc...',
      '....cbc....',
      '.cc.cbc.cc.',
      '....cbc....',
      'c...cbc...c',
      'cc..cbc..cc',
      '.cc.cbc.cc.',
      '..ccccccc..',
      '...bbbbb...',
    ]),
  },
  {
    id: 'beetle',
    name: 'Emerald Scarab',
    lore: 'Carved from translucent jade with golden wing seams.',
    reward: 950,
    minR: 0.26, maxR: 0.66,
    sprite: makeSprite([
      '..3...3..',
      '...888...',
      '.838a838.',
      '888383888',
      '.8838388.',
      '888383888',
      '.8838388.',
      '..83f38..',
      '...3.3...',
    ]),
  },
  {
    id: 'eye',
    name: 'Forgotten Eye',
    lore: 'A stone iris that seems to watch your progress.',
    reward: 1300,
    minR: 0.30, maxR: 0.72,
    sprite: makeSprite([
      '...eeeee...',
      '.ee00000ee.',
      'e000666000e',
      'e0065a5600e',
      'e0065e5600e',
      'e000666000e',
      '.ee00000ee.',
      '...eeeee...',
    ]),
  },
  {
    id: 'pyramid',
    name: 'Sun Pyramid',
    lore: 'A tiny monument crowned with an eternal capstone.',
    reward: 1400,
    minR: 0.30, maxR: 0.75,
    sprite: makeSprite([
      '.....f.....',
      '....3f3....',
      '...11111...',
      '..1221221..',
      '.121222121.',
      '12221112221',
      '11222222211',
      '22222222222',
    ]),
  },
  {
    id: 'meteor',
    name: 'Starlight Meteor',
    lore: 'Fell into the world before the outer obsidian hardened.',
    reward: 1800,
    minR: 0.40, maxR: 0.84,
    sprite: makeSprite([
      '....d..a..',
      '...dd55...',
      '..d559a5..',
      '.e59aa95e.',
      'e595aa955e',
      'ee599995ee',
      '.ee5555ee.',
      '..eeeeee..',
    ]),
  },
  {
    id: 'hourglass',
    name: 'Eternal Hourglass',
    lore: 'The sand inside stopped moving ages ago.',
    reward: 1200,
    minR: 0.28, maxR: 0.70,
    sprite: makeSprite([
      '333333333',
      '.4ccccc4.',
      '.4a111a4.',
      '..4a1a4..',
      '...434...',
      '...434...',
      '..4c3c4..',
      '.4c333c4.',
      '.4333334.',
      '333333333',
    ]),
  },
  {
    id: 'lantern',
    name: 'Subterranean Lantern',
    lore: 'Still warm to the touch after countless silent years.',
    reward: 700,
    minR: 0.16, maxR: 0.54,
    sprite: makeSprite([
      '...bbb...',
      '..b...b..',
      '.ccccccc.',
      '..cfffc..',
      '.cfaafc..',
      '.cfaa3c..',
      '.cf333c..',
      '..ccccc..',
      '.bbbbbbb.',
    ]),
  },
  {
    id: 'feather',
    name: 'Phoenix Feather',
    lore: 'Crystallized flame suspended inside cool mineral strata.',
    reward: 1500,
    minR: 0.34, maxR: 0.76,
    sprite: makeSprite([
      '......dd.',
      '.....dffd',
      '....d7afd',
      '...d7fa7.',
      '..d77f7..',
      '..d7f7...',
      '.d7f7....',
      '.df7.....',
      '3f.......',
      '3........',
    ]),
  },
  {
    id: 'ring',
    name: 'Orbiting Signet',
    lore: 'A band of star-steel inlaid with amethyst.',
    reward: 1050,
    minR: 0.25, maxR: 0.68,
    sprite: makeSprite([
      '...999...',
      '..9aaa9..',
      '..99999..',
      '.cc3f3cc.',
      'cc.....cc',
      'c.......c',
      'cc.....cc',
      '.ccccccc.',
      '..bbbbb..',
    ]),
  },
  {
    id: 'cube',
    name: 'Hyper Cube',
    lore: 'Its inner angles fold cleanly into another dimension.',
    reward: 2200,
    minR: 0.45, maxR: 0.88,
    sprite: makeSprite([
      '.555555555.',
      '5e...5...e5',
      '5.e.5a5.e.5',
      '5..e5a5e..5',
      '5555aaa5555',
      '5..e5a5e..5',
      '5.e.5a5.e.5',
      '5e...5...e5',
      '.555555555.',
    ]),
  },
  {
    id: 'spiral',
    name: 'Astral Spiral',
    lore: 'Marks the confluence of ancient mining ley-lines.',
    reward: 1650,
    minR: 0.38, maxR: 0.80,
    sprite: makeSprite([
      '..999999..',
      '.9......9.',
      '9..5555..9',
      '9.5....5.9',
      '9.5.aa.5.9',
      '9.5.a..5.9',
      '9.555555.9',
      '.99999999.',
    ]),
  },
  {
    id: 'sword',
    name: 'Shattered Blade',
    lore: 'Only the hilt and half the steel survived the ages.',
    reward: 1250,
    minR: 0.28, maxR: 0.72,
    sprite: makeSprite([
      '....a....',
      '...aca...',
      '...aca...',
      '...aca...',
      '...cbc...',
      '.3334333.',
      '...434...',
      '....4....',
      '...3f3...',
    ]),
  },
  {
    id: 'totem',
    name: 'Stone Totem',
    lore: 'Carved guardian of the deep amethyst veins.',
    reward: 1750,
    minR: 0.40, maxR: 0.82,
    sprite: makeSprite([
      '..21112..',
      '.2151512.',
      '.2111112.',
      '211222112',
      '.211a112.',
      '.2122212.',
      '.2181812.',
      '..21112..',
      '.2222222.',
    ]),
  },
  {
    id: 'comet',
    name: 'Frozen Comet',
    lore: 'Pure ice and cobalt dust locked inside volcanic stone.',
    reward: 2000,
    minR: 0.42, maxR: 0.86,
    sprite: makeSprite([
      '5......aaa',
      '.55...aa5a',
      '..55.a55aa',
      '...5555a5.',
      '..555555..',
      '.e55555...',
      '..eeee....',
    ]),
  },
  {
    id: 'tablet',
    name: 'Obsidian Tablet',
    lore: 'Etched warning: "Seek the single bright speck at the edge of patience."',
    reward: 2400,
    minR: 0.48, maxR: 0.90,
    sprite: makeSprite([
      '.eeeeeee.',
      'e3e333e3e',
      'eeeeeeeee',
      'e55e5e55e',
      'eeeeeeeee',
      'e333e333e',
      'eeeeeeeee',
      'e9e999e9e',
      '.eeeeeee.',
    ]),
  },
  {
    id: 'mushroom',
    name: 'Luminous Sporecap',
    lore: 'Glows faintly without sun, air, or soil.',
    reward: 650,
    minR: 0.14, maxR: 0.48,
    sprite: makeSprite([
      '..88888..',
      '.8a888a8.',
      '8888a8888',
      '88a8888a8',
      '.8888888.',
      '...000...',
      '...010...',
      '...010...',
      '..00100..',
    ]),
  },
  {
    id: 'diamond',
    name: 'Imperial Prism',
    lore: 'Refracts every stray spark into seven hues.',
    reward: 2600,
    minR: 0.50, maxR: 0.90,
    sprite: makeSprite([
      '....a....',
      '...5a5...',
      '..5aaa5..',
      '.5a5a5a5.',
      '5a5aaa5a5',
      '.5a5a5a5.',
      '..5aaa5..',
      '...5a5...',
      '....a....',
    ]),
  },
  {
    id: 'bell',
    name: 'Resonance Bell',
    lore: 'If rung in the right cavern, echoes travel for miles.',
    reward: 1900,
    minR: 0.42, maxR: 0.85,
    sprite: makeSprite([
      '....3....',
      '...3f3...',
      '..34443..',
      '..34f43..',
      '.344f443.',
      '.3444443.',
      '344444443',
      '3333f3333',
      '....4....',
    ]),
  },
  {
    id: 'seal',
    name: 'Seal of Pixellith',
    lore: 'The final emblem of the ancients who hid the Golden Pixel.',
    reward: 3500,
    minR: 0.58, maxR: 0.92,
    sprite: makeSprite([
      '...33333...',
      '..3fffff3..',
      '.3f55555f3.',
      '3f5e3a3e5f3',
      '3f53aaa35f3',
      '3f5e3a3e5f3',
      '.3f55555f3.',
      '..3fffff3..',
      '...33333...',
    ]),
  },
];

export function getRelicTemplates() {
  return TEMPLATES;
}

export const RELIC_COUNT = TEMPLATES.length; // 28

// Large, high-definition indestructible silver mystery statues (48x56 up to 96x78).
// Value in pixel buffer: 0=empty, 1=deep interior (70), 2=mid metallic (115), 3=bright silver (160), 4=gleaming outline (205).
function buildStatue(w, h, painter) {
  const grid = new Uint8Array(w * h);
  const set = (x, y, v) => {
    const ix = Math.round(x);
    const iy = Math.round(y);
    if (ix >= 0 && iy >= 0 && ix < w && iy < h) {
      if (v > grid[iy * w + ix]) grid[iy * w + ix] = v;
    }
  };
  const disc = (cx, cy, r, v) => {
    const r2 = r * r;
    for (let dy = -Math.ceil(r); dy <= Math.ceil(r); dy++) {
      for (let dx = -Math.ceil(r); dx <= Math.ceil(r); dx++) {
        if (dx * dx + dy * dy <= r2) set(cx + dx, cy + dy, v);
      }
    }
  };
  const line = (x0, y0, x1, y1, r, v) => {
    const steps = Math.max(1, Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 1.5));
    for (let i = 0; i <= steps; i++) {
      const t = i / steps;
      disc(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, r, v);
    }
  };
  const figure = (cx, cy, ang, scale = 1) => {
    const c = Math.cos(ang), s = Math.sin(ang);
    const rot = (lx, ly) => [cx + (lx * c - ly * s) * scale, cy + (lx * s + ly * c) * scale];
    const [hx, hy] = rot(0, -6);
    disc(hx, hy, 1.5 * scale, 4);
    const [tx, ty] = rot(0, 2);
    line(hx, hy, tx, ty, 1.1 * scale, 4);
    const [alx, aly] = rot(-5, -3);
    const [arx, ary] = rot(5, -3);
    const [ax0, ay0] = rot(0, -3);
    line(ax0, ay0, alx, aly, 0.8 * scale, 4);
    line(ax0, ay0, arx, ary, 0.8 * scale, 4);
    const [llx, lly] = rot(-4, 8);
    const [lrx, lry] = rot(4, 8);
    line(tx, ty, llx, lly, 0.9 * scale, 4);
    line(tx, ty, lrx, lry, 0.9 * scale, 4);
  };

  painter({ w, h, set, disc, line, figure, grid });

  // Add crisp gleaming outline around solid interior pixels
  const out = new Uint8Array(grid);
  for (let y = 1; y < h - 1; y++) {
    for (let x = 1; x < w - 1; x++) {
      const i = y * w + x;
      if (grid[i] === 0) continue;
      if (grid[i - 1] === 0 || grid[i + 1] === 0 || grid[i - w] === 0 || grid[i + w] === 0) {
        out[i] = 4;
      }
    }
  }

  const pixels = [];
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const v = out[y * w + x];
      if (v > 0) pixels.push([x, y, v]);
    }
  }
  return { w, h, pixels };
}

const SILVER_STATUES = [
  {
    id: 'leviathan_maw',
    name: 'Abyssal Maw & Falling Souls',
    minR: 0.042, maxR: 0.078,
    sprite: buildStatue(96, 76, ({ w, h, set, disc, line, figure }) => {
      // Base jaw / horned maw silhouette
      for (let x = 6; x < w - 6; x++) {
        const nx = (x - w * 0.5) / (w * 0.42);
        const topY = 46 + Math.pow(Math.abs(nx), 1.4) * -14 + Math.cos(nx * 2.2) * 8;
        for (let y = Math.round(topY); y < h - 4; y++) {
          set(x, y, y > h - 8 ? 3 : 1);
        }
        // Jagged teeth along upper rim
        if (x % 4 === 0 && Math.abs(nx) < 0.88) {
          line(x, topY, x + (nx < 0 ? 1 : -1), topY - 4, 0.7, 4);
        }
      }
      // Circular eye socket
      disc(62, 62, 6, 4);
      disc(62, 62, 4, 1);
      disc(62, 62, 1.3, 4);
      // 3 falling figures descending into the maw
      figure(42, 10, 0.5, 1.0);
      figure(48, 22, -0.4, 1.0);
      figure(44, 34, 0.2, 1.0);
    }),
  },
  {
    id: 'winged_seraph',
    name: 'Colossal Winged Seraph',
    minR: 0.11, maxR: 0.26,
    sprite: buildStatue(86, 72, ({ w, h, disc, line }) => {
      const cx = w >> 1;
      // Halo
      disc(cx, 13, 8, 4);
      disc(cx, 13, 6, 1);
      // Head & robed torso
      disc(cx, 15, 4, 3);
      line(cx, 19, cx, 64, 5, 2);
      line(cx - 8, 65, cx + 8, 65, 2, 3);
      // Sweeping feathered wings (left & right)
      for (let f = 0; f < 6; f++) {
        line(cx - 5, 24 + f * 3, 6 + f * 3, 10 + f * 7, 1.6, 3);
        line(cx + 5, 24 + f * 3, w - 6 - f * 3, 10 + f * 7, 1.6, 3);
      }
    }),
  },
  {
    id: 'horned_titan',
    name: 'Ancient Horned Titan',
    minR: 0.17, maxR: 0.36,
    sprite: buildStatue(74, 76, ({ w, disc, line }) => {
      const cx = w >> 1;
      // Great curved horns
      line(cx - 10, 22, 10, 6, 2.5, 3);
      line(cx + 10, 22, w - 10, 6, 2.5, 3);
      // Helmet & armored shoulders
      disc(cx, 28, 13, 2);
      line(cx - 24, 58, cx + 24, 58, 9, 2);
      line(cx, 40, cx, 68, 12, 1);
      // Glowing eye slits
      line(cx - 8, 27, cx - 3, 28, 1.2, 4);
      line(cx + 3, 28, cx + 8, 27, 1.2, 4);
    }),
  },
  {
    id: 'astral_arch',
    name: 'Twin Astral Pillars',
    minR: 0.24, maxR: 0.48,
    sprite: buildStatue(70, 78, ({ w, h, disc, line }) => {
      // Twin pillars
      line(16, 16, 16, h - 6, 4.5, 2);
      line(w - 16, 16, w - 16, h - 6, 4.5, 2);
      line(8, h - 6, w - 8, h - 6, 3, 3);
      // Floating crescent arch
      disc(w >> 1, 20, 18, 3);
      disc(w >> 1, 24, 14, 0);
      disc(w >> 1, 14, 3, 4);
    }),
  },
  {
    id: 'dragon_skull',
    name: 'Abyssal Dragon Skull',
    minR: 0.33, maxR: 0.58,
    sprite: buildStatue(82, 60, ({ disc, line }) => {
      disc(26, 28, 14, 2);
      line(26, 26, 72, 34, 6, 2);
      line(18, 16, 6, 6, 2.2, 3);
      line(22, 14, 14, 4, 1.8, 3);
      // Eye socket & jaw
      disc(30, 26, 4.5, 0);
      line(34, 42, 68, 44, 2.5, 2);
      for (let x = 40; x <= 68; x += 5) {
        line(x, 38, x + 1, 42, 0.8, 4);
      }
    }),
  },
  {
    id: 'cathedral_spire',
    name: 'Sunken Cathedral Spire',
    minR: 0.44, maxR: 0.72,
    sprite: buildStatue(64, 84, ({ w, h, disc, line }) => {
      const cx = w >> 1;
      line(cx, 6, cx - 20, h - 6, 3, 2);
      line(cx, 6, cx + 20, h - 6, 3, 2);
      line(cx, 6, cx, h - 6, 5, 1);
      line(10, h - 6, w - 10, h - 6, 3, 3);
      disc(cx, 44, 8, 4);
      disc(cx, 44, 5.5, 0);
    }),
  },
  {
    id: 'deep_oracle',
    name: 'Oracle of the Deep',
    minR: 0.55, maxR: 0.84,
    sprite: buildStatue(66, 74, ({ w, h, disc, line }) => {
      const cx = w >> 1;
      disc(cx, 18, 9, 2);
      disc(cx, 19, 5, 0);
      disc(cx - 2, 18, 1, 4);
      disc(cx + 2, 18, 1, 4);
      line(cx, 28, cx - 16, h - 6, 5, 1);
      line(cx, 28, cx + 16, h - 6, 5, 1);
      line(cx, 28, cx, h - 6, 8, 1);
      disc(cx, 38, 4, 4);
    }),
  },
  {
    id: 'compass_monolith',
    name: 'Celestial Compass Monolith',
    minR: 0.66, maxR: 0.90,
    sprite: buildStatue(76, 76, ({ w, h, disc, line }) => {
      const cx = w >> 1;
      const cy = h >> 1;
      disc(cx, cy, 22, 2);
      disc(cx, cy, 17, 0);
      disc(cx, cy, 6, 3);
      line(cx, 4, cx, h - 4, 1.5, 3);
      line(4, cy, w - 4, cy, 1.5, 3);
      line(12, 12, w - 12, h - 12, 1.1, 3);
      line(w - 12, 12, 12, h - 12, 1.1, 3);
    }),
  },
];

export function getSilverStatues() {
  return SILVER_STATUES;
}

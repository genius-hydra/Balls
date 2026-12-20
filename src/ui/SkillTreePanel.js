// Fullscreen Grid-Cluster Skill Tree — 1:1 visual match to reference screenshot!
// Translucent over live game canvas, dense colour-coded square & circular tiles,
// dotted connectors + concentric hub circles (⊙), purple [X] close button,
// and bottom-center "Points available ♦ N" display.

import { SKILL_NODES, SKILL_BRANCHES, SKILL_ICONS, SKILL_NODE_MAP, SKILL_HUBS, GRID_STEP } from '../skillTree.js';

const SVG_NS = 'http://www.w3.org/2000/svg';

function el(tag, attrs = {}, parent = null) {
  const node = document.createElementNS(SVG_NS, tag);
  for (const [k, v] of Object.entries(attrs)) node.setAttribute(k, String(v));
  if (parent) parent.appendChild(node);
  return node;
}

export class SkillTreePanel {
  constructor(economy, { onPurchase, onClose }) {
    this.economy = economy;
    this.onPurchase = onPurchase;
    this.onClose = onClose;

    this.root = null;
    this.svg = null;
    this.worldG = null;
    this.edgesG = null;
    this.nodesG = null;
    this.tooltip = null;
    this.pointsEl = null;

    this.panX = 0;
    this.panY = 0;
    this.zoom = 1.0;
    this.dragging = false;
    this.dragMoved = false;
    this.lastX = 0;
    this.lastY = 0;
    this.hoveredId = null;

    this.nodeEls = new Map();
    this.edgeEls = [];
    this._onWinMove = null;
    this._onWinUp = null;
  }

  _cleanup() {
    if (this._onWinMove) {
      window.removeEventListener('pointermove', this._onWinMove);
      this._onWinMove = null;
    }
    if (this._onWinUp) {
      window.removeEventListener('pointerup', this._onWinUp);
      this._onWinUp = null;
    }
  }

  mount(container) {
    this._cleanup();
    container.innerHTML = '';

    const wrap = document.createElement('div');
    wrap.className = 'st-fullscreen';

    // Top-right crisp purple square [X] close button (exact reference match!)
    const closeBtn = document.createElement('button');
    closeBtn.className = 'st-close-box';
    closeBtn.textContent = 'X';
    closeBtn.title = 'Close Skill Tree (Esc / U)';
    closeBtn.addEventListener('click', () => {
      if (this.onClose) this.onClose();
    });
    wrap.appendChild(closeBtn);

    // Interactive SVG canvas directly over dimmed live world
    const svg = el('svg', { class: 'st-svg' });
    const defs = el('defs', {}, svg);
    const glow = el('filter', { id: 'stNodeGlow', x: '-60%', y: '-60%', width: '220%', height: '220%' }, defs);
    el('feGaussianBlur', { stdDeviation: '2.6', result: 'blur' }, glow);
    const merge = el('feMerge', {}, glow);
    el('feMergeNode', { in: 'blur' }, merge);
    el('feMergeNode', { in: 'SourceGraphic' }, merge);

    const worldG = el('g', {}, svg);
    const edgesG = el('g', { class: 'st-edges' }, worldG);
    const hubsG = el('g', { class: 'st-hubs' }, worldG);
    const nodesG = el('g', { class: 'st-nodes' }, worldG);
    wrap.appendChild(svg);

    // Bottom-center "Points available ♦ N" (exact reference match!)
    const foot = document.createElement('div');
    foot.className = 'st-points-footer';
    foot.innerHTML = `<div class="st-pf-label">Points available</div><div class="st-pf-val"><span class="st-pf-gem">◆</span> <span id="stPointsNum">${this.economy.skillPoints}</span></div>`;
    wrap.appendChild(foot);

    // Crisp floating tooltip on hover
    const tooltip = document.createElement('div');
    tooltip.className = 'st-tooltip hidden';
    wrap.appendChild(tooltip);

    container.appendChild(wrap);

    this.root = wrap;
    this.svg = svg;
    this.worldG = worldG;
    this.edgesG = edgesG;
    this.hubsG = hubsG;
    this.nodesG = nodesG;
    this.tooltip = tooltip;
    this.pointsEl = foot.querySelector('#stPointsNum');

    this._buildGraph();
    this._bindInteractions();
    this.fit();
    this.updateStates();
  }

  _buildGraph() {
    this.edgesG.innerHTML = '';
    this.hubsG.innerHTML = '';
    this.nodesG.innerHTML = '';
    this.nodeEls.clear();
    this.edgeEls = [];

    // Dotted prerequisite connectors
    for (const node of SKILL_NODES) {
      const nx = node.gx * GRID_STEP;
      const ny = node.gy * GRID_STEP;
      for (const preId of node.prereqs) {
        const pre = SKILL_NODE_MAP.get(preId);
        if (!pre) continue;
        const line = el('line', {
          x1: pre.gx * GRID_STEP,
          y1: pre.gy * GRID_STEP,
          x2: nx,
          y2: ny,
          class: 'st-edge',
          'stroke-dasharray': '2 5',
          'stroke-linecap': 'round',
        }, this.edgesG);
        this.edgeEls.push({ line, from: preId, to: node.id, branch: node.branch });
      }
    }

    // Small concentric hub dots (⊙) at branch endpoints/splits (signature detail from screenshot!)
    for (const h of SKILL_HUBS) {
      const col = SKILL_BRANCHES[h.branch]?.color || '#64748b';
      const hx = h.x * GRID_STEP;
      const hy = h.y * GRID_STEP;
      const hg = el('g', { transform: `translate(${hx}, ${hy})`, opacity: '0.55' }, this.hubsG);
      el('circle', { r: 7, fill: 'none', stroke: col, 'stroke-width': '1.2', 'stroke-dasharray': '2 2' }, hg);
      el('circle', { r: 2.2, fill: col }, hg);
    }

    // Grid-aligned square & circular nodes with bold crisp icons
    for (const node of SKILL_NODES) {
      const color = SKILL_BRANCHES[node.branch]?.color || '#c8d2de';
      const x = node.gx * GRID_STEP;
      const y = node.gy * GRID_STEP;
      const g = el('g', {
        class: `st-node st-${node.shape}`,
        transform: `translate(${x}, ${y})`,
        style: `--bc:${color}`,
        'data-id': node.id,
      }, this.nodesG);

      if (node.shape === 'circle') {
        el('circle', { r: 21, class: 'st-body' }, g);
      } else {
        el('rect', { x: -21, y: -21, width: 42, height: 42, rx: 4, class: 'st-body' }, g);
      }

      const iconG = el('g', {
        class: 'st-icon',
        fill: 'none',
        stroke: 'currentColor',
        'stroke-width': '1.9',
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round',
        transform: 'scale(1.18)',
      }, g);
      iconG.innerHTML = SKILL_ICONS[node.icon] || SKILL_ICONS.sword;

      g.addEventListener('pointerenter', (e) => {
        this.hoveredId = node.id;
        this._showTooltip(node, e);
      });
      g.addEventListener('pointermove', (e) => {
        if (this.hoveredId === node.id) this._positionTooltip(e);
      });
      g.addEventListener('pointerleave', () => {
        if (this.hoveredId === node.id) {
          this.hoveredId = null;
          this.tooltip.classList.add('hidden');
        }
      });
      g.addEventListener('click', (e) => {
        e.stopPropagation();
        if (this.dragMoved) return;
        if (this.economy.buySkillNode(node.id)) {
          this.updateStates();
          this._showTooltip(node, e);
          if (this.onPurchase) this.onPurchase(node);
        } else {
          g.classList.remove('st-deny');
          void g.offsetWidth;
          g.classList.add('st-deny');
        }
      });

      this.nodeEls.set(node.id, { g, node });
    }
  }

  _bindInteractions() {
    this.svg.addEventListener('pointerdown', (e) => {
      this.dragging = true;
      this.dragMoved = false;
      this.lastX = e.clientX;
      this.lastY = e.clientY;
    });
    this._onWinMove = (e) => {
      if (!this.dragging) return;
      const dx = e.clientX - this.lastX;
      const dy = e.clientY - this.lastY;
      this.lastX = e.clientX;
      this.lastY = e.clientY;
      if (Math.abs(dx) + Math.abs(dy) > 2) this.dragMoved = true;
      this.panX += dx;
      this.panY += dy;
      this._applyTransform();
    };
    this._onWinUp = () => {
      this.dragging = false;
      setTimeout(() => { this.dragMoved = false; }, 30);
    };
    window.addEventListener('pointermove', this._onWinMove);
    window.addEventListener('pointerup', this._onWinUp);

    this.svg.addEventListener('wheel', (e) => {
      e.preventDefault();
      const factor = e.deltaY < 0 ? 1.12 : 1 / 1.12;
      this.zoom = Math.max(0.5, Math.min(2.0, this.zoom * factor));
      this._applyTransform();
    }, { passive: false });
  }

  fit() {
    const w = window.innerWidth;
    const h = window.innerHeight;
    const treeW = 13 * GRID_STEP;
    const treeH = 9.8 * GRID_STEP;
    this.zoom = Math.max(0.72, Math.min(1.45, Math.min((w - 80) / treeW, (h - 140) / treeH)));
    this.panX = -16;
    this.panY = 48;
    this._applyTransform();
  }

  _applyTransform() {
    if (!this.worldG) return;
    const cx = window.innerWidth * 0.5 + this.panX;
    const cy = window.innerHeight * 0.5 + this.panY;
    this.worldG.setAttribute('transform', `translate(${cx}, ${cy}) scale(${this.zoom})`);
  }

  updateStates() {
    if (!this.root) return;
    if (this.pointsEl) this.pointsEl.textContent = this.economy.skillPoints.toLocaleString();

    for (const edge of this.edgeEls) {
      const fromPurchased = this.economy.getSkillLevel(edge.from) > 0;
      const toState = this.economy.getSkillState(edge.to);
      const col = SKILL_BRANCHES[edge.branch]?.color || '#64748b';
      edge.line.style.stroke = col;
      edge.line.setAttribute('data-state', toState === 'maxed' ? 'active' : fromPurchased ? 'ready' : 'locked');
    }

    for (const [id, { g, node }] of this.nodeEls) {
      const state = this.economy.getSkillState(id);
      const cost = this.economy.getSkillCost(id);
      const canAfford = state === 'available' && this.economy.skillPoints >= cost;
      g.setAttribute('data-state', state);
      g.classList.toggle('can-afford', canAfford);
    }

    if (this.hoveredId) {
      const entry = this.nodeEls.get(this.hoveredId);
      if (entry) this._fillTooltip(entry.node);
    }
  }

  _fillTooltip(node) {
    const branch = SKILL_BRANCHES[node.branch];
    const state = this.economy.getSkillState(node.id);
    const cost = this.economy.getSkillCost(node.id);
    const afford = this.economy.skillPoints >= cost;

    let reqHtml = '';
    if (state === 'locked') {
      const missing = node.prereqs.filter((p) => this.economy.getSkillLevel(p) < 1).map((p) => SKILL_NODE_MAP.get(p)?.name || p);
      reqHtml = `<div class="st-tt-req">Requires: ${missing.join(' or ')}</div>`;
    }

    const status = state === 'maxed' ? 'UNLOCKED' : state === 'locked' ? 'LOCKED' : `COST: ${cost} ◆`;
    this.tooltip.style.borderColor = branch.color;
    this.tooltip.innerHTML = `
      <div class="st-tt-name" style="color:${branch.color}">${node.name}</div>
      <div class="st-tt-branch">${branch.label}</div>
      <div class="st-tt-desc">${node.desc}</div>
      <div class="st-tt-cost ${state === 'maxed' ? 'owned' : afford && state === 'available' ? 'ok' : 'bad'}">${status}</div>
      ${reqHtml}
    `;
  }

  _showTooltip(node, e) {
    this._fillTooltip(node);
    this.tooltip.classList.remove('hidden');
    this._positionTooltip(e);
  }

  _positionTooltip(e) {
    const tr = this.tooltip.getBoundingClientRect();
    let x = e.clientX + 16;
    let y = e.clientY + 16;
    if (x + tr.width > window.innerWidth - 10) x = e.clientX - tr.width - 16;
    if (y + tr.height > window.innerHeight - 10) y = e.clientY - tr.height - 16;
    this.tooltip.style.left = `${Math.max(8, x)}px`;
    this.tooltip.style.top = `${Math.max(8, y)}px`;
  }
}

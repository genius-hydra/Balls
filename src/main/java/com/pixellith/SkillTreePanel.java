package com.pixellith;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.pixellith.SkillTree.*;

/**
 * Fullscreen Grid-Cluster Skill Tree overlay.
 * 1:1 port of src/ui/SkillTreePanel.js.
 */
@SuppressWarnings("serial")
public final class SkillTreePanel extends JPanel {
    private final Economy economy;
    private final Consumer<SkillNode> onPurchase;
    private final Runnable onClose;

    private double panX = 0;
    private double panY = 0;
    private double zoom = 1.0;
    private boolean dragging = false;
    private boolean dragMoved = false;
    private int lastX = 0;
    private int lastY = 0;
    private String hoveredId = null;
    private int mouseX = 0;
    private int mouseY = 0;

    private static final Color BACKDROP = new Color(3, 6, 9, 204);
    private static final Color CLOSE_BG = new Color(8, 10, 14, 230);
    private static final Color CLOSE_HOVER_BG = new Color(168, 40, 240, 56);
    private static final Color CLOSE_BORDER = new Color(0xa8, 0x28, 0xf0);
    private static final Font MONO_TITLE = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Font MONO_SMALL = new Font(Font.MONOSPACED, Font.PLAIN, 10);
    private static final Font MONO_DESC = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final Font MONO_FOOTER_LABEL = new Font(Font.MONOSPACED, Font.PLAIN, 16);
    private static final Font MONO_FOOTER_VAL = new Font(Font.MONOSPACED, Font.BOLD, 22);
    private static final Font MONO_CLOSE = new Font(Font.MONOSPACED, Font.PLAIN, 24);

    public SkillTreePanel(Economy economy, Consumer<SkillNode> onPurchase, Runnable onClose) {
        this.economy = economy;
        this.onPurchase = onPurchase;
        this.onClose = onClose;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bindEvents();
    }

    public void fit() {
        int w = Math.max(400, getWidth() > 0 ? getWidth() : 1280);
        int h = Math.max(300, getHeight() > 0 ? getHeight() : 800);
        double treeW = 13.0 * GRID_STEP;
        double treeH = 9.8 * GRID_STEP;
        zoom = Math.max(0.72, Math.min(1.45, Math.min((w - 80.0) / treeW, (h - 140.0) / treeH)));
        panX = -16;
        panY = 48;
        repaint();
    }

    private Rectangle2D closeRect() {
        return new Rectangle2D.Double(getWidth() - 20 - 48, 18, 48, 48);
    }

    private SkillNode hitTestNode(int sx, int sy) {
        double cx = getWidth() * 0.5 + panX;
        double cy = getHeight() * 0.5 + panY;
        double wx = (sx - cx) / zoom;
        double wy = (sy - cy) / zoom;
        for (SkillNode node : SKILL_NODES) {
            double nx = node.gx * GRID_STEP;
            double ny = node.gy * GRID_STEP;
            if ("circle".equals(node.shape)) {
                if (Math.hypot(wx - nx, wy - ny) <= 21.0) return node;
            } else {
                if (Math.abs(wx - nx) <= 21.0 && Math.abs(wy - ny) <= 21.0) return node;
            }
        }
        return null;
    }

    private void bindEvents() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (closeRect().contains(e.getPoint())) {
                    if (onClose != null) onClose.run();
                    return;
                }
                dragging = true;
                dragMoved = false;
                lastX = e.getX();
                lastY = e.getY();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                boolean wasMoved = dragMoved;
                dragging = false;
                dragMoved = false;
                if (!wasMoved && !closeRect().contains(e.getPoint())) {
                    SkillNode hit = hitTestNode(e.getX(), e.getY());
                    if (hit != null && economy.buySkillNode(hit.id)) {
                        if (onPurchase != null) onPurchase.accept(hit);
                        repaint();
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                if (!dragging) return;
                int dx = e.getX() - lastX;
                int dy = e.getY() - lastY;
                lastX = e.getX();
                lastY = e.getY();
                if (Math.abs(dx) + Math.abs(dy) > 2) dragMoved = true;
                panX += dx;
                panY += dy;
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                SkillNode hit = hitTestNode(mouseX, mouseY);
                String nextHover = hit != null ? hit.id : null;
                if ((hoveredId == null && nextHover != null) || (hoveredId != null && !hoveredId.equals(nextHover)) || nextHover != null) {
                    hoveredId = nextHover;
                    repaint();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = e.getWheelRotation() < 0 ? 1.12 : 1.0 / 1.12;
                zoom = Math.max(0.5, Math.min(2.0, zoom * factor));
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Translucent dark backdrop
        g.setColor(BACKDROP);
        g.fillRect(0, 0, w, h);

        AffineTransform saved = g.getTransform();
        g.translate(w * 0.5 + panX, h * 0.5 + panY);
        g.scale(zoom, zoom);

        // 1. Dotted prerequisite connectors
        Stroke dashedNormal = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[] {2f, 5f}, 0f);
        Stroke dashedActive = new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[] {2f, 5f}, 0f);
        for (SkillNode node : SKILL_NODES) {
            double nx = node.gx * GRID_STEP;
            double ny = node.gy * GRID_STEP;
            BranchInfo br = SKILL_BRANCHES.get(node.branch);
            Color baseCol = br != null ? br.color : Color.GRAY;
            String toState = economy.getSkillState(node.id);
            for (String preId : node.prereqs) {
                SkillNode pre = SKILL_NODE_MAP.get(preId);
                if (pre == null) continue;
                boolean fromPurchased = economy.getSkillLevel(preId) > 0;
                float alpha = "maxed".equals(toState) ? 0.95f : fromPurchased ? 0.65f : 0.35f;
                g.setColor(withAlpha(baseCol, alpha));
                g.setStroke("maxed".equals(toState) ? dashedActive : dashedNormal);
                g.draw(new Line2D.Double(pre.gx * GRID_STEP, pre.gy * GRID_STEP, nx, ny));
            }
        }

        // 2. Hub anchor dots
        Stroke hubDash = new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {2f, 2f}, 0f);
        for (SkillHub hub : SKILL_HUBS) {
            BranchInfo br = SKILL_BRANCHES.get(hub.branch);
            Color col = withAlpha(br != null ? br.color : Color.GRAY, 0.55f);
            double hx = hub.x * GRID_STEP;
            double hy = hub.y * GRID_STEP;
            g.setColor(col);
            g.setStroke(hubDash);
            g.draw(new Ellipse2D.Double(hx - 7, hy - 7, 14, 14));
            g.fill(new Ellipse2D.Double(hx - 2.2, hy - 2.2, 4.4, 4.4));
        }

        // 3. Nodes
        for (SkillNode node : SKILL_NODES) {
            BranchInfo br = SKILL_BRANCHES.get(node.branch);
            Color col = br != null ? br.color : Color.LIGHT_GRAY;
            String state = economy.getSkillState(node.id);
            double cost = economy.getSkillCost(node.id);
            boolean canAfford = "available".equals(state) && economy.skillPoints >= cost;
            boolean hovered = node.id.equals(hoveredId);

            double x = node.gx * GRID_STEP;
            double y = node.gy * GRID_STEP;

            float nodeOpacity = "locked".equals(state) ? 0.36f : 1.0f;
            Color fillCol;
            if ("locked".equals(state)) {
                fillCol = new Color(6, 8, 12, (int) (0.95 * 255 * nodeOpacity));
            } else if ("maxed".equals(state)) {
                fillCol = blendColor(col, new Color(5, 8, 11), 0.42f, 255);
            } else if (canAfford) {
                fillCol = blendColor(col, new Color(5, 8, 11), 0.32f, 255);
            } else {
                fillCol = blendColor(col, new Color(5, 8, 11), 0.16f, 255);
            }

            // Subtle outer glow for maxed or can-afford
            if ("maxed".equals(state) || canAfford) {
                g.setColor(withAlpha(col, "maxed".equals(state) ? 0.25f : 0.16f));
                g.setStroke(new BasicStroke(5.5f));
                if ("circle".equals(node.shape)) {
                    g.draw(new Ellipse2D.Double(x - 21, y - 21, 42, 42));
                } else {
                    g.draw(new RoundRectangle2D.Double(x - 21, y - 21, 42, 42, 8, 8));
                }
            }

            g.setColor(fillCol);
            if ("circle".equals(node.shape)) {
                g.fill(new Ellipse2D.Double(x - 21, y - 21, 42, 42));
            } else {
                g.fill(new RoundRectangle2D.Double(x - 21, y - 21, 42, 42, 8, 8));
            }

            float strokeW = hovered ? 2.6f : "maxed".equals(state) ? 2.3f : 1.8f;
            g.setColor(withAlpha(col, nodeOpacity));
            g.setStroke(new BasicStroke(strokeW));
            if ("circle".equals(node.shape)) {
                g.draw(new Ellipse2D.Double(x - 21, y - 21, 42, 42));
            } else {
                g.draw(new RoundRectangle2D.Double(x - 21, y - 21, 42, 42, 8, 8));
            }

            Color iconCol = "maxed".equals(state) ? Color.WHITE : withAlpha(col, nodeOpacity);
            AffineTransform nt = g.getTransform();
            g.translate(x, y);
            g.scale(1.18, 1.18);
            drawSkillIcon(g, node.icon, iconCol);
            g.setTransform(nt);
        }

        g.setTransform(saved);

        // 4. Top-right purple [X] close button
        Rectangle2D cr = closeRect();
        boolean crHover = cr.contains(mouseX, mouseY);
        g.setColor(crHover ? CLOSE_HOVER_BG : CLOSE_BG);
        g.fill(cr);
        g.setColor(CLOSE_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.draw(cr);
        g.setColor(new Color(0xe8, 0xe8, 0xff));
        g.setFont(MONO_CLOSE);
        FontMetrics cfm = g.getFontMetrics();
        String xStr = "X";
        g.drawString(xStr, (int) (cr.getCenterX() - cfm.stringWidth(xStr) / 2.0),
            (int) (cr.getCenterY() + cfm.getAscent() * 0.36));

        // 5. Bottom-center Points available ♦ N
        g.setFont(MONO_FOOTER_LABEL);
        FontMetrics flm = g.getFontMetrics();
        String lbl = "Points available";
        int lblW = flm.stringWidth(lbl);
        g.setColor(new Color(0, 0, 0, 210));
        g.drawString(lbl, w / 2 - lblW / 2 + 1, h - 46 + 1);
        g.setColor(new Color(0xf0, 0xf4, 0xf8));
        g.drawString(lbl, w / 2 - lblW / 2, h - 46);

        g.setFont(MONO_FOOTER_VAL);
        FontMetrics fvm = g.getFontMetrics();
        String gem = "◆";
        String pts = " " + String.format("%,d", economy.skillPoints);
        int totalW = fvm.stringWidth(gem + pts);
        int startX = w / 2 - totalW / 2;
        g.setColor(new Color(0xd8, 0x3c, 0xff));
        g.drawString(gem, startX, h - 20);
        g.setColor(Color.WHITE);
        g.drawString(pts, startX + fvm.stringWidth(gem), h - 20);

        // 6. Tooltip
        if (hoveredId != null) {
            SkillNode node = SKILL_NODE_MAP.get(hoveredId);
            if (node != null) drawTooltip(g, node, w, h);
        }

        g.dispose();
    }

    private void drawTooltip(Graphics2D g, SkillNode node, int viewW, int viewH) {
        BranchInfo br = SKILL_BRANCHES.get(node.branch);
        String state = economy.getSkillState(node.id);
        double cost = economy.getSkillCost(node.id);
        boolean afford = economy.skillPoints >= cost;

        String title = node.name.toUpperCase();
        String branchLine = br.label.toUpperCase();
        String desc = node.desc;
        String status = "maxed".equals(state) ? "UNLOCKED" : "locked".equals(state) ? "LOCKED" : "COST: " + (int) cost + " ◆";
        String reqLine = null;
        if ("locked".equals(state)) {
            List<String> missing = new ArrayList<>();
            for (String p : node.prereqs) {
                if (economy.getSkillLevel(p) < 1) {
                    SkillNode pn = SKILL_NODE_MAP.get(p);
                    missing.add(pn != null ? pn.name : p);
                }
            }
            reqLine = "Requires: " + String.join(" or ", missing);
        }

        g.setFont(MONO_TITLE);
        int maxW = Math.max(170, g.getFontMetrics().stringWidth(title) + 22);
        g.setFont(MONO_DESC);
        maxW = Math.max(maxW, g.getFontMetrics().stringWidth(desc) + 22);
        if (reqLine != null) {
            g.setFont(MONO_SMALL);
            maxW = Math.max(maxW, g.getFontMetrics().stringWidth(reqLine) + 22);
        }

        int boxH = reqLine != null ? 92 : 76;
        int tx = mouseX + 16;
        int ty = mouseY + 16;
        if (tx + maxW > viewW - 10) tx = mouseX - maxW - 16;
        if (ty + boxH > viewH - 10) ty = mouseY - boxH - 16;
        tx = Math.max(8, tx);
        ty = Math.max(8, ty);

        g.setColor(new Color(6, 9, 13, 245));
        g.fillRect(tx, ty, maxW, boxH);
        g.setColor(br.color);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(tx, ty, maxW, boxH);

        int y = ty + 17;
        g.setFont(MONO_TITLE);
        g.setColor(br.color);
        g.drawString(title, tx + 10, y);
        y += 13;

        g.setFont(MONO_SMALL);
        g.setColor(new Color(0x7d, 0x8b, 0x99));
        g.drawString(branchLine, tx + 10, y);
        y += 16;

        g.setFont(MONO_DESC);
        g.setColor(new Color(0xdb, 0xe4, 0xec));
        g.drawString(desc, tx + 10, y);
        y += 17;

        g.setFont(MONO_TITLE);
        Color statusCol = "maxed".equals(state)
            ? new Color(0x20, 0xee, 0x3c)
            : (afford && "available".equals(state) ? new Color(0xd8, 0x5a, 0xff) : new Color(0xf0, 0x48, 0x48));
        g.setColor(statusCol);
        g.drawString(status, tx + 10, y);

        if (reqLine != null) {
            y += 15;
            g.setFont(MONO_SMALL);
            g.setColor(new Color(0xf0, 0x48, 0x48));
            g.drawString(reqLine, tx + 10, y);
        }
    }

    private static void drawSkillIcon(Graphics2D g, String icon, Color col) {
        g.setColor(col);
        Stroke s19 = new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke s22 = new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke s18 = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke s17 = new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke s20 = new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

        switch (icon) {
            case "sword" -> {
                g.setStroke(s22);
                g.draw(new Line2D.Double(-7, 7, 5, -5));
                Path2D tip = new Path2D.Double();
                tip.moveTo(2, -7); tip.lineTo(7, -7); tip.lineTo(7, -2);
                g.draw(tip);
                g.draw(new Line2D.Double(-4, 1, -1, 4));
                g.draw(new Line2D.Double(-7, 7, -5, 5));
            }
            case "speed" -> {
                g.fill(new Ellipse2D.Double(4 - 3.4, 4 - 3.4, 6.8, 6.8));
                g.setStroke(s19);
                g.draw(new Line2D.Double(-8, -6, -1, 0));
                g.draw(new Line2D.Double(-8, -1, -3, 3));
                g.draw(new Line2D.Double(-4, -8, 2, -3));
            }
            case "plus" -> {
                g.fill(new Ellipse2D.Double(-1 - 4.8, 1 - 4.8, 9.6, 9.6));
                g.setStroke(s20);
                g.draw(new Line2D.Double(6, -7, 6, -2));
                g.draw(new Line2D.Double(3.5, -4.5, 8.5, -4.5));
            }
            case "count" -> {
                g.setStroke(s19);
                g.draw(new Arc2D.Double(-6.5, -6.5, 13, 13, 165, -245, Arc2D.OPEN));
                g.setStroke(s17);
                Path2D arr = new Path2D.Double();
                arr.moveTo(-8, -3); arr.lineTo(-5.5, 0); arr.lineTo(-3, -3.5);
                g.draw(arr);
                g.fill(new Ellipse2D.Double(-1 - 1.4, 3 - 1.4, 2.8, 2.8));
                g.fill(new Ellipse2D.Double(2.5 - 1.4, 3 - 1.4, 2.8, 2.8));
                g.fill(new Ellipse2D.Double(0.7 - 1.4, 0 - 1.4, 2.8, 2.8));
            }
            case "repeat" -> {
                g.setStroke(s20);
                g.draw(new Arc2D.Double(-6.2, -6.2, 12.4, 12.4, 170, -250, Arc2D.OPEN));
                g.setStroke(s18);
                Path2D arr = new Path2D.Double();
                arr.moveTo(-8, -2); arr.lineTo(-5.5, 1); arr.lineTo(-3, -2.5);
                g.draw(arr);
            }
            case "timer" -> {
                g.setStroke(s18);
                g.draw(new Line2D.Double(-5, -6, 5, -6));
                g.draw(new Line2D.Double(-5, 6, 5, 6));
                g.draw(new Line2D.Double(-4, -6, 4, 6));
                g.draw(new Line2D.Double(4, -6, -4, 6));
            }
            case "blast" -> {
                g.fill(new Ellipse2D.Double(-2.8, -2.8, 5.6, 5.6));
                g.setStroke(s18);
                g.draw(new Line2D.Double(0, -9, 0, -5));
                g.draw(new Line2D.Double(0, 5, 0, 9));
                g.draw(new Line2D.Double(-9, 0, -5, 0));
                g.draw(new Line2D.Double(5, 0, 9, 0));
                g.draw(new Line2D.Double(-6.5, -6.5, -3.8, -3.8));
                g.draw(new Line2D.Double(6.5, -6.5, 3.8, -3.8));
                g.draw(new Line2D.Double(-6.5, 6.5, -3.8, 3.8));
                g.draw(new Line2D.Double(6.5, 6.5, 3.8, 3.8));
            }
            case "skull" -> {
                g.setStroke(s19);
                g.draw(new Ellipse2D.Double(-5, -6.5, 10, 10));
                g.draw(new Line2D.Double(-3, 5, -3, 7));
                g.draw(new Line2D.Double(0, 5, 0, 7));
                g.draw(new Line2D.Double(3, 5, 3, 7));
                g.fill(new Ellipse2D.Double(-2 - 1.2, -1.5 - 1.2, 2.4, 2.4));
                g.fill(new Ellipse2D.Double(2 - 1.2, -1.5 - 1.2, 2.4, 2.4));
            }
            case "bolt" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(1, -8); p.lineTo(-5, 1); p.lineTo(0, 1);
                p.lineTo(-1, 8); p.lineTo(5, -1); p.lineTo(0, -1); p.closePath();
                g.fill(p);
            }
            case "up" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(0, -7); p.lineTo(6, -1); p.lineTo(2.5, -1);
                p.lineTo(2.5, 7); p.lineTo(-2.5, 7); p.lineTo(-2.5, -1); p.lineTo(-6, -1); p.closePath();
                g.fill(p);
            }
            case "star" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(0, -8); p.lineTo(2.4, -2.4); p.lineTo(8, 0); p.lineTo(2.4, 2.4);
                p.lineTo(0, 8); p.lineTo(-2.4, 2.4); p.lineTo(-8, 0); p.lineTo(-2.4, -2.4); p.closePath();
                g.fill(p);
            }
            case "radar" -> {
                g.setStroke(s18);
                g.draw(new Ellipse2D.Double(-6.8, -6.8, 13.6, 13.6));
                g.draw(new Ellipse2D.Double(-3.2, -3.2, 6.4, 6.4));
                g.draw(new Line2D.Double(0, 0, 4.5, -4.5));
            }
            default -> {
                g.setStroke(s22);
                g.draw(new Line2D.Double(-7, 7, 5, -5));
            }
        }
    }

    private static Color withAlpha(Color c, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static Color blendColor(Color fg, Color bg, float fgWeight, int alpha) {
        float w = Math.max(0f, Math.min(1f, fgWeight));
        int r = Math.round(fg.getRed() * w + bg.getRed() * (1f - w));
        int g = Math.round(fg.getGreen() * w + bg.getGreen() * (1f - w));
        int b = Math.round(fg.getBlue() * w + bg.getBlue() * (1f - w));
        return new Color(r, g, b, alpha);
    }
}

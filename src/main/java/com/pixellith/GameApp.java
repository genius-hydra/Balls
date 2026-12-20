package com.pixellith;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import static com.pixellith.Constants.*;

/**
 * Main Swing Desktop Application & Game Loop.
 * 1:1 port of src/main.js + index.html + styles.css.
 */
public final class GameApp {
    private static final Color VOID_COLOR = new Color(0x03, 0x0a, 0x0c);
    private static final Color CURRENCY_BG = new Color(12, 16, 20, 235);
    private static final Color CURRENCY_BORDER = new Color(0x9a, 0xa6, 0xb4);
    private static final Color ORANGE = new Color(0xff, 0x82, 0x14);
    private static final Color PURPLE = new Color(0xc0, 0x28, 0xff);
    private static final Color GOLD = new Color(0xff, 0xd8, 0x30);
    private static final Color TEXT_MAIN = new Color(0xf0, 0xf4, 0xf8);

    private static final Font FONT_CURRENCY = new Font(Font.MONOSPACED, Font.BOLD, 24);
    private static final Font FONT_DOT = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Font FONT_XP = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final Font FONT_STAR = new Font(Font.MONOSPACED, Font.PLAIN, 24);
    private static final Font FONT_STAR_NUM = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Font FONT_COST = new Font(Font.MONOSPACED, Font.BOLD, 10);
    private static final Font FONT_MICRO = new Font(Font.MONOSPACED, Font.BOLD, 9);
    private static final Font FONT_TOAST = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Font FONT_TIP = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final Font FONT_TIP_BOLD = new Font(Font.MONOSPACED, Font.BOLD, 12);

    private static final class ToastItem {
        final String kind; // "info", "relic", "upgrade"
        final String text;
        double age = 0;

        ToastItem(String kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private static final class AimState {
        boolean active;
        double startX;
        double startY;
        double curX;
        double curY;
        int ballType = BALL_TYPE.STANDARD;
        boolean valid;
        boolean canAfford;
    }

    private static final class DockSlotHit {
        final Rectangle2D rect;
        final int ballType;
        final boolean isLeft;

        DockSlotHit(Rectangle2D rect, int ballType, boolean isLeft) {
            this.rect = rect;
            this.ballType = ballType;
            this.isLeft = isLeft;
        }
    }

    private static final class MicroHit {
        final Rectangle2D rect;
        final String id;

        MicroHit(Rectangle2D rect, String id) {
            this.rect = rect;
            this.id = id;
        }
    }

    private final JFrame frame;
    private final JLayeredPane layeredPane;
    private final GameCanvasPanel canvasPanel;
    private final SkillTreePanel skillTreePanel;
    private final JPanel welcomePanel;
    private final JButton btnContinue;

    private final AudioEngine audio = new AudioEngine();
    private final Economy economy = new Economy();
    private ParticlePool particles = new ParticlePool();
    private final AchievementManager achievements;
    private World world;
    private PhysicsSystem physics;
    private final Renderer renderer;

    private int seed;
    private double camX = WORLD_W * 0.5;
    private double camY = WORLD_H * 0.5;
    private double zoom = 18.0;
    private double targetZoom = 18.0;

    private boolean started = true;
    private boolean paused = false;
    private boolean skillTreeOpen = false;
    private boolean minimapOpen = false;
    private boolean muted = false;
    private double masterVol = 0.7;
    private double musicVol = 0.35;
    private double sfxVol = 0.6;

    private int selectedBall = BALL_TYPE.STANDARD;
    private double playTime = 0;
    private double saveTimer = 0;
    private long lastNano;

    private final Set<Integer> keys = new HashSet<>();
    private boolean draggingPan = false;
    private boolean draggingMinimap = false;
    private int lastPX = 0;
    private int lastPY = 0;
    private int mouseSX = 0;
    private int mouseSY = 0;
    private final AimState aim = new AimState();

    private final List<ToastItem> toasts = new ArrayList<>();
    private final List<DockSlotHit> dockHits = new ArrayList<>();
    private final List<MicroHit> microHits = new ArrayList<>();
    private Rectangle2D purpleStarRect = new Rectangle2D.Double();
    private Rectangle2D whiteStarRect = new Rectangle2D.Double();
    private Rectangle2D minimapBoxRect = new Rectangle2D.Double();
    private Rectangle2D minimapCanvasRect = new Rectangle2D.Double();
    private Rectangle2D minimapCloseRect = new Rectangle2D.Double();
    private Rectangle2D microBarRect = new Rectangle2D.Double();
    private DockSlotHit hoveredDock = null;

    private SaveManager.SavePayload pendingSave = null;

    public GameApp() {
        achievements = new AchievementManager(ach -> {
            toast("info", "★ " + ach.name);
            audio.playDiscovery(false);
        });

        seed = Rng.hashSeed(ThreadLocalRandom.current().nextInt(1_000_000_000));
        world = new World(seed);
        physics = new PhysicsSystem(world, particles, economy, audio);
        renderer = new Renderer(world);
        bindWorldCallbacks();
        physics.syncCountsToEconomy(camX, camY);

        frame = new JFrame("10M");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1280, 800);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(VOID_COLOR);
        frame.setFocusTraversalKeysEnabled(false);

        layeredPane = new JLayeredPane();
        layeredPane.setBackground(VOID_COLOR);
        frame.setContentPane(layeredPane);

        canvasPanel = new GameCanvasPanel();
        canvasPanel.setFocusTraversalKeysEnabled(false);
        layeredPane.add(canvasPanel, JLayeredPane.DEFAULT_LAYER);

        skillTreePanel = new SkillTreePanel(
            economy,
            node -> {
                audio.unlock();
                audio.playBuy();
                toast("upgrade", node.name);
            },
            () -> toggleSkillTree(false)
        );
        skillTreePanel.setVisible(false);
        layeredPane.add(skillTreePanel, JLayeredPane.PALETTE_LAYER);

        btnContinue = createFlatButton("RESUME", false);
        btnContinue.setVisible(false);
        welcomePanel = buildWelcomeOverlay();
        welcomePanel.setVisible(false);
        layeredPane.add(welcomePanel, JLayeredPane.MODAL_LAYER);

        pendingSave = SaveManager.loadGameState();
        if (pendingSave != null && pendingSave.seed != 0) {
            btnContinue.setVisible(true);
        }

        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutLayers();
            }
        });

        bindInputs();
        layoutLayers();

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (started) saveNow(true);
                audio.shutdown();
            }
        });

        lastNano = System.nanoTime();
        Timer timer = new Timer(16, e -> loop());
        timer.start();
    }

    public void show() {
        frame.setVisible(true);
        canvasPanel.requestFocusInWindow();
    }

    private void layoutLayers() {
        int w = layeredPane.getWidth();
        int h = layeredPane.getHeight();
        canvasPanel.setBounds(0, 0, w, h);
        skillTreePanel.setBounds(0, 0, w, h);
        welcomePanel.setBounds(0, 0, w, h);
        skillTreePanel.revalidate();
        welcomePanel.revalidate();
        if (skillTreeOpen) skillTreePanel.fit();
    }

    private JPanel buildWelcomeOverlay() {
        JPanel overlay = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(2, 6, 8, 92));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        overlay.setOpaque(false);

        JPanel box = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(6, 10, 14, 240));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(new Color(0xc8, 0xd2, 0xde));
                ((Graphics2D) g).setStroke(new BasicStroke(1.5f));
                g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            }
        };
        box.setOpaque(false);
        box.setLayout(new java.awt.GridBagLayout());
        box.setPreferredSize(new Dimension(380, 210));
        box.setSize(380, 210);

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new javax.swing.BoxLayout(inner, javax.swing.BoxLayout.Y_AXIS));

        JPanel sq = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(new Color(255, 255, 255, 70));
                g2.fillRect(getWidth() / 2 - 14, 2, 28, 28);
                g2.setColor(Color.WHITE);
                g2.fillRect(getWidth() / 2 - 11, 5, 22, 22);
            }
        };
        sq.setOpaque(false);
        sq.setPreferredSize(new Dimension(40, 34));
        sq.setMaximumSize(new Dimension(400, 34));
        sq.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("10M PIXELS");
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("10,240,000 blocks · 1 Golden Pixel");
        sub.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        sub.setForeground(new Color(0x8c, 0x9a, 0xa8));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        JButton btnPlay = createFlatButton("PLAY", true);
        btnPlay.addActionListener(e -> {
            audio.unlock();
            started = true;
            welcomePanel.setVisible(false);
            canvasPanel.requestFocusInWindow();
        });
        btnContinue.addActionListener(e -> {
            audio.unlock();
            if (pendingSave != null) applyLoadedSave(pendingSave);
            started = true;
            welcomePanel.setVisible(false);
            canvasPanel.requestFocusInWindow();
        });
        actions.add(btnPlay);
        actions.add(btnContinue);

        inner.add(sq);
        inner.add(javax.swing.Box.createVerticalStrut(10));
        inner.add(title);
        inner.add(javax.swing.Box.createVerticalStrut(6));
        inner.add(sub);
        inner.add(javax.swing.Box.createVerticalStrut(18));
        inner.add(actions);
        box.add(inner);

        overlay.setLayout(new java.awt.GridBagLayout());
        overlay.add(box);
        return overlay;
    }

    private static JButton createFlatButton(String label, boolean primary) {
        JButton b = new JButton(label);
        b.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (primary) {
            b.setBackground(Color.WHITE);
            b.setForeground(new Color(0x05, 0x0a, 0x0e));
            b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE, 1),
                BorderFactory.createEmptyBorder(7, 16, 7, 16)
            ));
        } else {
            b.setBackground(new Color(6, 10, 14));
            b.setForeground(new Color(0xe2, 0xe8, 0xf0));
            b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x9a, 0xa6, 0xb4), 1),
                BorderFactory.createEmptyBorder(7, 16, 7, 16)
            ));
        }
        b.setOpaque(true);
        return b;
    }

    private void bindWorldCallbacks() {
        economy.onMilestone = pts -> {
            audio.playDiscovery(false);
            toast("upgrade", "+" + pts + " ✦");
            if (skillTreeOpen) skillTreePanel.repaint();
        };
        economy.onBallUnlocked = tid -> {
            BallDef def = BALL_DEFS[tid];
            physics.spawnBall(tid, WORLD_W * 0.5, WORLD_H * 0.5);
            toast("upgrade", "Unlocked " + def.name);
        };
        world.onPixelDestroyed = (x, y, mat, baseVal, src, silent, xp) -> {
            double rareBoost = (mat >= MAT.TIER_7 && mat <= MAT.TIER_11) ? economy.getRareValueMult() : 1.0;
            economy.addPixels(baseVal * rareBoost);
            economy.checkMilestone(world.destroyedCount);
            double revealMult = economy.getFogRevealMult();
            if (revealMult > 1.05 && (world.destroyedCount & 7) == 0) {
                world.revealCircle(x, y, 28.0 * revealMult);
            }
            if (!silent && ThreadLocalRandom.current().nextDouble() < 0.65) {
                int[] c = MAT_COLORS[mat];
                particles.spawnBurst(x, y, mat >= MAT.TIER_6 ? 4 : 2, 46, c[0], c[1], c[2], 0.55, 0.28);
            }
        };
        world.onUpgradePixel = up -> {
            int beforeGuide = economy.guidingBalls;
            economy.applyUpgradePixelBonus(up);
            particles.spawnRing(up.x, up.y, 26, 0.55, 216, 90, 255);
            particles.spawnBurst(up.x, up.y, 16, 75, 224, 90, 255, 0.8, 0.5);
            particles.addShake(1.8);
            audio.playDiscovery(true);
            toast("upgrade", economy.guidingBalls > beforeGuide ? "Shard Block (+2 ✦, +1 Compass)" : "Shard Block (+2 ✦)");
            if (skillTreeOpen) skillTreePanel.repaint();
        };
        world.onRelicDiscovered = relic -> {
            economy.relicsFound++;
            economy.relicStars++;
            int reward = (int) Math.round(relic.reward * economy.getRelicRewardMult());
            economy.addRawBonus(reward);
            particles.spawnRing(relic.cx, relic.cy, 38, 0.75, 255, 216, 48);
            particles.spawnBurst(relic.cx, relic.cy, 24, 90, 255, 216, 48, 0.9, 0.7);
            audio.playDiscovery(true);
            toast("relic", relic.name + " (+" + Economy.formatNum(reward) + ")");
        };
        world.onGoldenPixel = (x, y) -> {
            economy.addRawBonus(1_000_000);
            particles.spawnRing(x, y, 160, 2.0, 255, 216, 48);
            particles.spawnBurst(x, y, 150, 180, 255, 216, 48, 1.4, 2.2);
            particles.addShake(8);
            audio.playGoldenFinale();
            camX = x;
            camY = y;
            targetZoom = 12.0;
            saveNow(true);
            SwingUtilities.invokeLater(this::showGoldenFinale);
        };
    }

    private void toast(String kind, String text) {
        synchronized (toasts) {
            toasts.add(new ToastItem(kind, text));
        }
    }

    private void toggleSkillTree(Boolean force) {
        skillTreeOpen = force != null ? force : !skillTreeOpen;
        skillTreePanel.setVisible(skillTreeOpen);
        if (skillTreeOpen) {
            skillTreePanel.fit();
            skillTreePanel.repaint();
        }
        canvasPanel.requestFocusInWindow();
    }

    private void togglePause() {
        paused = !paused;
    }

    private double[] screenToWorld(double sx, double sy) {
        int w = canvasPanel.getWidth();
        int h = canvasPanel.getHeight();
        return new double[] {
            (sx - w * 0.5) / zoom + camX,
            (sy - h * 0.5) / zoom + camY
        };
    }

    private double[] worldToScreen(double wx, double wy) {
        int w = canvasPanel.getWidth();
        int h = canvasPanel.getHeight();
        return new double[] {
            (wx - camX) * zoom + w * 0.5,
            (wy - camY) * zoom + h * 0.5
        };
    }

    private void bindInputs() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                canvasPanel.requestFocusInWindow();
                audio.unlock();
                mouseSX = e.getX();
                mouseSY = e.getY();
                lastPX = e.getX();
                lastPY = e.getY();

                if (e.getButton() == MouseEvent.BUTTON1) {
                    // Check HUD clicks first
                    if (purpleStarRect.contains(e.getPoint())) {
                        toggleSkillTree(null);
                        return;
                    }
                    if (whiteStarRect.contains(e.getPoint())) {
                        showCodexDialog();
                        return;
                    }
                    for (DockSlotHit hit : dockHits) {
                        if (hit.rect.contains(e.getPoint())) {
                            selectedBall = hit.ballType;
                            return;
                        }
                    }
                    for (MicroHit mh : microHits) {
                        if (mh.rect.contains(e.getPoint())) {
                            handleMicroButton(mh.id);
                            return;
                        }
                    }
                    if (minimapOpen) {
                        if (minimapCloseRect.contains(e.getPoint())) {
                            minimapOpen = false;
                            return;
                        }
                        if (minimapCanvasRect.contains(e.getPoint())) {
                            draggingMinimap = true;
                            jumpFromMinimap(e.getX(), e.getY());
                            return;
                        }
                    }
                }

                double[] wpt = screenToWorld(e.getX(), e.getY());
                double wx = wpt[0];
                double wy = wpt[1];

                if (SwingUtilities.isMiddleMouseButton(e) || SwingUtilities.isRightMouseButton(e) || e.isShiftDown()) {
                    draggingPan = true;
                } else if (SwingUtilities.isLeftMouseButton(e) && started && !skillTreeOpen) {
                    int ballType = selectedBall;
                    boolean canAfford = ballType == BALL_TYPE.GUIDING
                        ? economy.guidingBalls > 0
                        : economy.pixels >= economy.getBallCost(ballType, 1);
                    boolean inOpenAir = wx >= 8 && wy >= 8 && wx < WORLD_W - 8 && wy < WORLD_H - 8 && !world.isSolid(wx, wy);
                    aim.active = true;
                    aim.startX = wx;
                    aim.startY = wy;
                    aim.curX = wx;
                    aim.curY = wy;
                    aim.ballType = ballType;
                    aim.valid = canAfford && inOpenAir;
                    aim.canAfford = canAfford;
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastPX;
                int dy = e.getY() - lastPY;
                lastPX = e.getX();
                lastPY = e.getY();
                mouseSX = e.getX();
                mouseSY = e.getY();
                double[] wpt = screenToWorld(e.getX(), e.getY());
                if (aim.active) {
                    aim.curX = wpt[0];
                    aim.curY = wpt[1];
                }
                if (draggingPan) {
                    camX = Math.max(0, Math.min(WORLD_W, camX - dx / zoom));
                    camY = Math.max(0, Math.min(WORLD_H, camY - dy / zoom));
                }
                if (draggingMinimap) {
                    jumpFromMinimap(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (aim.active) {
                    if (aim.valid) throwBallFromAim();
                    aim.active = false;
                }
                draggingPan = false;
                draggingMinimap = false;
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseSX = e.getX();
                mouseSY = e.getY();
                hoveredDock = null;
                for (DockSlotHit hit : dockHits) {
                    if (hit.rect.contains(e.getPoint())) {
                        hoveredDock = hit;
                        break;
                    }
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = e.getWheelRotation() < 0 ? 1.18 : 1.0 / 1.18;
                targetZoom = Math.max(0.28, Math.min(26.0, targetZoom * factor));
            }
        };
        canvasPanel.addMouseListener(ma);
        canvasPanel.addMouseMotionListener(ma);
        canvasPanel.addMouseWheelListener(ma);

        canvasPanel.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                keys.add(code);
                if (code == KeyEvent.VK_U || code == KeyEvent.VK_TAB) {
                    e.consume();
                    toggleSkillTree(null);
                } else if (code == KeyEvent.VK_ESCAPE) {
                    if (skillTreeOpen) toggleSkillTree(false);
                } else if (code == KeyEvent.VK_C) {
                    showCodexDialog();
                } else if (code == KeyEvent.VK_M) {
                    minimapOpen = !minimapOpen;
                } else if (code == KeyEvent.VK_H) {
                    camX = WORLD_W * 0.5;
                    camY = WORLD_H * 0.5;
                } else if (code == KeyEvent.VK_SPACE) {
                    e.consume();
                    togglePause();
                } else if (code == KeyEvent.VK_S && (e.isControlDown() || e.isMetaDown())) {
                    saveNow(false);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                keys.remove(e.getKeyCode());
            }
        });
    }

    private void handleMicroButton(String id) {
        switch (id) {
            case "map" -> minimapOpen = !minimapOpen;
            case "pause" -> togglePause();
            case "mute" -> {
                audio.unlock();
                muted = !muted;
                audio.setVolumes(null, null, null, muted);
            }
            case "save" -> saveNow(false);
            case "cfg" -> showSettingsDialog();
            default -> {}
        }
    }

    private void jumpFromMinimap(int sx, int sy) {
        double nx = Math.max(0.0, Math.min(1.0, (sx - minimapCanvasRect.getX()) / minimapCanvasRect.getWidth()));
        double ny = Math.max(0.0, Math.min(1.0, (sy - minimapCanvasRect.getY()) / minimapCanvasRect.getHeight()));
        camX = nx * WORLD_W;
        camY = ny * WORLD_H;
    }

    private void throwBallFromAim() {
        if (aim.ballType == BALL_TYPE.GUIDING) {
            if (economy.guidingBalls <= 0) return;
            economy.guidingBalls--;
        } else {
            int added = economy.buyBall(aim.ballType, 1);
            if (added <= 0) return;
        }

        double dx = aim.startX - aim.curX;
        double dy = aim.startY - aim.curY;
        double dist = Math.hypot(dx, dy);
        double baseSpeed = economy.getBallSpeed(aim.ballType);
        double forceMult = dist < 0.35 ? 1.0 : Math.min(2.4, 0.55 + dist / 6.5);
        double speed = baseSpeed * forceMult;

        double vx, vy;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (aim.ballType == BALL_TYPE.DIRECTIONAL) {
            if (dist < 0.35) {
                int axis = rng.nextInt(4);
                vx = axis == 0 ? speed : axis == 2 ? -speed : 0;
                vy = axis == 1 ? speed : axis == 3 ? -speed : 0;
            } else if (Math.abs(dx) >= Math.abs(dy)) {
                vx = (dx >= 0 ? 1 : -1) * speed;
                vy = 0;
            } else {
                vx = 0;
                vy = (dy >= 0 ? 1 : -1) * speed;
            }
        } else if (dist < 0.35) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            vx = Math.cos(ang) * speed;
            vy = Math.sin(ang) * speed;
        } else {
            vx = (dx / dist) * speed;
            vy = (dy / dist) * speed;
        }

        int idx = physics.spawnBall(aim.ballType, aim.startX, aim.startY, vx, vy);
        if (idx >= 0) {
            physics.vx[idx] = (float) vx;
            physics.vy[idx] = (float) vy;
        }
        audio.playBuy();
    }

    private void loadNewSeed(int newSeed) {
        this.seed = newSeed;
        this.world = new World(this.seed);
        bindWorldCallbacks();
        this.economy.reset();
        this.particles = new ParticlePool();
        this.physics = new PhysicsSystem(this.world, this.particles, this.economy, this.audio);
        this.renderer.setWorld(this.world);
        this.achievements.deserialize(List.of());
        this.playTime = 0;
        this.camX = WORLD_W * 0.5;
        this.camY = WORLD_H * 0.5;
        this.zoom = 11.5;
        this.targetZoom = 11.5;
        this.physics.syncCountsToEconomy(camX, camY);
    }

    private void applyLoadedSave(SaveManager.SavePayload saved) {
        this.seed = saved.seed;
        this.world = new World(this.seed);
        bindWorldCallbacks();
        this.world.applyModifiedChunks(saved.chunks, saved.fog);
        this.world.goldenFound = saved.goldenFound;
        if (saved.relicsDiscovered != null) {
            Set<String> rSet = new HashSet<>(saved.relicsDiscovered);
            for (World.RelicInstance r : world.relics) {
                if (rSet.contains(r.id)) r.discovered = true;
            }
        }
        if (saved.upgradesCollected != null) {
            Set<Integer> uSet = new HashSet<>(saved.upgradesCollected);
            for (World.UpgradePixel u : world.upgradePixels) {
                if (uSet.contains(u.idx)) u.collected = true;
            }
        }
        SaveManager.deserializeEconomy(this.economy, saved.economy);
        this.achievements.deserialize(saved.achievements);
        this.playTime = saved.playTime;
        this.particles = new ParticlePool();
        this.physics = new PhysicsSystem(this.world, this.particles, this.economy, this.audio);
        this.renderer.setWorld(this.world);
        this.camX = saved.camX;
        this.camY = saved.camY;
        this.zoom = saved.zoom;
        this.targetZoom = this.zoom;
        if (saved.balls != null) {
            for (int[] b : saved.balls) {
                this.physics.spawnBall(b[0], b[1], b[2]);
            }
        }
        this.physics.syncCountsToEconomy(WORLD_W * 0.5, WORLD_H * 0.5);
    }

    private SaveManager.SavePayload buildSavePayload() {
        SaveManager.SavePayload p = new SaveManager.SavePayload();
        p.version = 2;
        p.seed = this.seed;
        p.playTime = this.playTime;
        p.camX = this.camX;
        p.camY = this.camY;
        p.zoom = this.zoom;
        p.goldenFound = this.world.goldenFound;
        p.economy = SaveManager.serializeEconomy(this.economy);
        p.achievements = this.achievements.serialize();

        List<String> rels = new ArrayList<>();
        for (World.RelicInstance r : world.relics) {
            if (r.discovered) rels.add(r.id);
        }
        p.relicsDiscovered = rels;

        List<Integer> ups = new ArrayList<>();
        for (World.UpgradePixel u : world.upgradePixels) {
            if (u.collected) ups.add(u.idx);
        }
        p.upgradesCollected = ups;

        p.fog = world.fog;
        p.chunks = world.exportModifiedChunks();

        List<int[]> balls = new ArrayList<>();
        int lim = Math.min(physics.count, 1500);
        for (int i = 0; i < lim; i++) {
            balls.add(new int[] {physics.type[i] & 0xFF, Math.round(physics.x[i]), Math.round(physics.y[i])});
        }
        p.balls = balls;
        p.savedAt = System.currentTimeMillis();
        return p;
    }

    private void saveNow(boolean silent) {
        boolean ok = SaveManager.saveGameState(buildSavePayload());
        if (!silent && ok) toast("info", "Saved");
    }

    private void loop() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, Math.max(0.001, (now - lastNano) / 1_000_000_000.0));
        lastNano = now;

        if (!skillTreeOpen) {
            double panSpeed = 520.0 / Math.max(0.3, zoom);
            if (keys.contains(KeyEvent.VK_W) || keys.contains(KeyEvent.VK_UP)) camY -= panSpeed * dt;
            if (keys.contains(KeyEvent.VK_S) || keys.contains(KeyEvent.VK_DOWN)) camY += panSpeed * dt;
            if (keys.contains(KeyEvent.VK_A) || keys.contains(KeyEvent.VK_LEFT)) camX -= panSpeed * dt;
            if (keys.contains(KeyEvent.VK_D) || keys.contains(KeyEvent.VK_RIGHT)) camX += panSpeed * dt;
            camX = Math.max(0, Math.min(WORLD_W, camX));
            camY = Math.max(0, Math.min(WORLD_H, camY));
            zoom += (targetZoom - zoom) * Math.min(1.0, dt * 12.0);
        }

        if (!paused) {
            double hw = canvasPanel.getWidth() / (2.0 * zoom);
            double hh = canvasPanel.getHeight() / (2.0 * zoom);
            physics.update(dt, camX, camY, hw, hh);
            world.updatePoison(dt, economy.getBallValueMult(BALL_TYPE.POISON));
            particles.update(dt);
            economy.tickPPS(dt);
            if (started) {
                playTime += dt;
                Map<String, Double> stats = new HashMap<>();
                stats.put("destroyed", (double) world.destroyedCount);
                stats.put("balls", (double) physics.count);
                stats.put("upgradesFound", (double) economy.upgradesFound);
                stats.put("relicsFound", (double) economy.relicsFound);
                stats.put("unlockedTypes", (double) economy.getUnlockedCount());
                stats.put("explorePct", world.getExplorePercent());
                stats.put("goldenFound", world.goldenFound ? 1.0 : 0.0);
                achievements.check(dt, stats);
            }
        }

        if (minimapOpen) {
            renderer.renderMinimap(dt, camX, camY, zoom, canvasPanel.getWidth(), canvasPanel.getHeight());
        }

        synchronized (toasts) {
            Iterator<ToastItem> it = toasts.iterator();
            while (it.hasNext()) {
                ToastItem t = it.next();
                t.age += dt;
                if (t.age >= 3.12) it.remove();
            }
        }

        if (started) {
            saveTimer += dt;
            if (saveTimer >= 30.0) {
                saveTimer = 0;
                saveNow(true);
            }
        }

        canvasPanel.repaint();
        if (skillTreeOpen) skillTreePanel.repaint();
    }

    // ── Modal Dialogs (Archive/Codex, Settings, Golden Finale) ──

    private void showCodexDialog() {
        JDialog dlg = new JDialog(frame, "ARCHIVE & STATS", true);
        dlg.setSize(460, 580);
        dlg.setLocationRelativeTo(frame);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(new Color(6, 10, 14));
        root.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xc8, 0xd2, 0xde), 1),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x2b, 0x36, 0x42)));
        JLabel title = new JLabel("ARCHIVE & STATS");
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
        title.setForeground(TEXT_MAIN);
        JButton close = createSmallX(() -> dlg.dispose());
        head.add(title, BorderLayout.WEST);
        head.add(close, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setBackground(new Color(6, 10, 14));
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));

        int[] comp = economy.getSkillCompletion();
        boolean sonarOn = economy.getSkillBonus("sonar") > 0 && !world.goldenFound;
        String sonarLine = "Locked (Unlock in Skill Tree)";
        if (world.goldenFound) sonarLine = "DISCOVERED";
        else if (sonarOn) {
            double d = Math.hypot(camX - world.goldenX, camY - world.goldenY);
            int pct = Math.max(0, Math.min(100, (int) Math.round((1.0 - d / (WORLD_W * 0.72)) * 100.0)));
            sonarLine = pct + "% (" + (pct > 80 ? "SCORCHING" : pct > 55 ? "WARM" : "COLD") + ")";
        }

        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);
        addStatRow(list, "Blocks Destroyed", nf.format(world.destroyedCount) + " / " + nf.format(TOTAL_PIXELS));
        addStatRow(list, "Explored", String.format(Locale.US, "%.2f%%", world.getExplorePercent()));
        addStatRow(list, "Pixels / Sec", Economy.formatNum(economy.pps) + "/s");
        addStatRow(list, "Active Balls", String.valueOf(physics.count));
        addStatRow(list, "Skill Nodes", comp[0] + " / " + comp[1]);
        addStatRow(list, "Resonance", sonarLine);
        addStatRow(list, "Seed", Rng.formatSeed(seed));

        addSectionHeader(list, "BALLS");
        for (BallDef def : BALL_DEFS) {
            boolean u = economy.unlocked[def.id] != 0;
            Color c = u ? Color.decode(def.hex) : new Color(0x55, 0x62, 0x70);
            String val = u ? String.format(Locale.US, "DMG %.1f · x%d", economy.getBallDamage(def.id), economy.owned[def.id]) : "Locked";
            addCodexRow(list, u ? def.name : "???", val, c, u);
        }

        addSectionHeader(list, "RELICS (" + economy.relicsFound + " / " + world.relics.size() + ")");
        for (World.RelicInstance r : world.relics) {
            addCodexRow(list, r.discovered ? r.name : "???", r.discovered ? "Found" : "Hidden",
                r.discovered ? TEXT_MAIN : new Color(0x7d, 0x8b, 0x99), r.discovered);
        }

        addSectionHeader(list, "ACHIEVEMENTS (" + achievements.unlocked.size() + " / " + ACHIEVEMENTS.size() + ")");
        for (AchievementDef a : ACHIEVEMENTS) {
            boolean done = achievements.unlocked.contains(a.id);
            addCodexRow(list, (done ? "★ " : "") + a.name, a.desc,
                done ? TEXT_MAIN : new Color(0x7d, 0x8b, 0x99), done);
        }

        JScrollPane sp = new JScrollPane(list);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);

        root.add(head, BorderLayout.NORTH);
        root.add(sp, BorderLayout.CENTER);
        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private static void addStatRow(JPanel parent, String k, String v) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x22, 0x2d, 0x38)));
        JLabel lk = new JLabel(k);
        lk.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        lk.setForeground(new Color(0x9a, 0xa6, 0xb4));
        JLabel lv = new JLabel(v);
        lv.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        lv.setForeground(TEXT_MAIN);
        row.add(lk, BorderLayout.WEST);
        row.add(lv, BorderLayout.EAST);
        parent.add(row);
    }

    private static void addSectionHeader(JPanel parent, String title) {
        JLabel l = new JLabel(title);
        l.setFont(new Font(Font.MONOSPACED, Font.BOLD, 10));
        l.setForeground(ORANGE);
        l.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(l);
    }

    private static void addCodexRow(JPanel parent, String left, String right, Color leftCol, boolean found) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        JLabel ll = new JLabel(left);
        ll.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        ll.setForeground(leftCol);
        JLabel lr = new JLabel(right);
        lr.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        lr.setForeground(found ? TEXT_MAIN : new Color(0x7d, 0x8b, 0x99));
        row.add(ll, BorderLayout.WEST);
        row.add(lr, BorderLayout.EAST);
        parent.add(row);
    }

    private void showSettingsDialog() {
        JDialog dlg = new JDialog(frame, "SETTINGS", true);
        dlg.setSize(420, 340);
        dlg.setLocationRelativeTo(frame);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(new Color(6, 10, 14));
        root.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xc8, 0xd2, 0xde), 1),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x2b, 0x36, 0x42)));
        JLabel title = new JLabel("SETTINGS");
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
        title.setForeground(TEXT_MAIN);
        head.add(title, BorderLayout.WEST);
        head.add(createSmallX(dlg::dispose), BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(4, 2, 10, 10));
        grid.setOpaque(false);

        JSlider sMaster = new JSlider(0, 100, (int) Math.round(masterVol * 100));
        JSlider sMusic = new JSlider(0, 100, (int) Math.round(musicVol * 100));
        JSlider sSfx = new JSlider(0, 100, (int) Math.round(sfxVol * 100));
        for (JSlider s : new JSlider[] {sMaster, sMusic, sSfx}) {
            s.setOpaque(false);
            s.addChangeListener(ev -> {
                audio.unlock();
                masterVol = sMaster.getValue() / 100.0;
                musicVol = sMusic.getValue() / 100.0;
                sfxVol = sSfx.getValue() / 100.0;
                audio.setVolumes(masterVol, musicVol, sfxVol, null);
            });
        }

        JTextField seedField = new JTextField(Rng.formatSeed(seed), 16);
        seedField.setBackground(VOID_COLOR);
        seedField.setForeground(Color.WHITE);
        seedField.setCaretColor(Color.WHITE);
        seedField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        seedField.setBorder(BorderFactory.createLineBorder(new Color(0x55, 0x62, 0x70)));

        grid.add(makeSettingLabel("Master")); grid.add(sMaster);
        grid.add(makeSettingLabel("Music")); grid.add(sMusic);
        grid.add(makeSettingLabel("SFX")); grid.add(sSfx);
        grid.add(makeSettingLabel("Seed")); grid.add(seedField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton btnSeed = createFlatButton("New Seed", false);
        btnSeed.addActionListener(e -> {
            SaveManager.clearGameState();
            String txt = seedField.getText().trim();
            int nextSeed = txt.isEmpty()
                ? Rng.hashSeed(ThreadLocalRandom.current().nextInt(1_000_000_000))
                : Rng.hashSeed(txt);
            loadNewSeed(nextSeed);
            dlg.dispose();
            toast("info", "Seed " + Rng.formatSeed(seed));
        });

        JButton btnExport = createFlatButton("Export", false);
        btnExport.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File("10m-" + Rng.formatSeed(seed) + ".json"));
            if (fc.showSaveDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.writeString(fc.getSelectedFile().toPath(), SaveManager.exportSaveJSON(buildSavePayload()), StandardCharsets.UTF_8);
                    toast("info", "Exported");
                } catch (Exception ex) {
                    toast("info", ex.getMessage());
                }
            }
        });

        JButton btnImport = createFlatButton("Import", false);
        btnImport.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new FileNameExtensionFilter("JSON Saves", "json"));
            if (fc.showOpenDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                try {
                    String json = Files.readString(fc.getSelectedFile().toPath(), StandardCharsets.UTF_8);
                    applyLoadedSave(SaveManager.importSaveJSON(json));
                    dlg.dispose();
                    toast("info", "Imported");
                } catch (Exception ex) {
                    toast("info", ex.getMessage());
                }
            }
        });

        actions.add(btnSeed);
        actions.add(btnExport);
        actions.add(btnImport);

        JLabel hint = new JLabel("<html>Drag: Place &amp; Throw Ball · Scroll: Zoom · Right-Drag / WASD: Pan · U: Tree · M: Map · H: Center</html>");
        hint.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        hint.setForeground(new Color(0x6e, 0x7d, 0x8a));

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(grid, BorderLayout.NORTH);
        center.add(actions, BorderLayout.CENTER);
        center.add(hint, BorderLayout.SOUTH);

        root.add(head, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private static JLabel makeSettingLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        l.setForeground(TEXT_MAIN);
        return l;
    }

    private static JButton createSmallX(Runnable action) {
        JButton b = new JButton("X");
        b.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        b.setForeground(Color.WHITE);
        b.setBackground(new Color(6, 10, 14));
        b.setBorder(BorderFactory.createLineBorder(new Color(0x7d, 0x8b, 0x99)));
        b.setPreferredSize(new Dimension(24, 24));
        b.setFocusPainted(false);
        b.addActionListener((ActionEvent e) -> action.run());
        return b;
    }

    private void showGoldenFinale() {
        JDialog dlg = new JDialog(frame, "GOLDEN PIXEL FOUND", true);
        dlg.setSize(420, 310);
        dlg.setLocationRelativeTo(frame);

        JPanel root = new JPanel();
        root.setBackground(new Color(6, 10, 14));
        root.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GOLD, 2),
            BorderFactory.createEmptyBorder(22, 24, 22, 24)
        ));
        root.setLayout(new javax.swing.BoxLayout(root, javax.swing.BoxLayout.Y_AXIS));

        JPanel sq = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(255, 216, 48, 80));
                g.fillRect(getWidth() / 2 - 14, 2, 28, 28);
                g.setColor(GOLD);
                g.fillRect(getWidth() / 2 - 11, 5, 22, 22);
            }
        };
        sq.setOpaque(false);
        sq.setPreferredSize(new Dimension(40, 34));
        sq.setMaximumSize(new Dimension(400, 34));

        JLabel title = new JLabel("GOLDEN PIXEL FOUND");
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        title.setForeground(GOLD);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        int mins = (int) (playTime / 60.0);
        int secs = (int) (playTime % 60.0);
        JPanel statsGrid = new JPanel(new GridLayout(2, 2, 6, 6));
        statsGrid.setOpaque(false);
        statsGrid.add(makeGoldStat("SEED", Rng.formatSeed(seed)));
        statsGrid.add(makeGoldStat("TIME", mins + "m " + secs + "s"));
        statsGrid.add(makeGoldStat("BLOCKS", Economy.formatNum(world.destroyedCount)));
        statsGrid.add(makeGoldStat("BALLS", String.valueOf(physics.count)));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        JButton btnCont = createFlatButton("CONTINUE", true);
        btnCont.addActionListener(e -> dlg.dispose());
        JButton btnNew = createFlatButton("NEW SEED", false);
        btnNew.addActionListener(e -> {
            dlg.dispose();
            loadNewSeed(Rng.hashSeed(ThreadLocalRandom.current().nextInt(1_000_000_000)));
        });
        actions.add(btnCont);
        actions.add(btnNew);

        root.add(sq);
        root.add(javax.swing.Box.createVerticalStrut(10));
        root.add(title);
        root.add(javax.swing.Box.createVerticalStrut(14));
        root.add(statsGrid);
        root.add(javax.swing.Box.createVerticalStrut(14));
        root.add(actions);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private static JPanel makeGoldStat(String label, String val) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x3c, 0x48, 0x54)),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        JLabel l = new JLabel(label);
        l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        l.setForeground(new Color(0x8c, 0x9a, 0xa8));
        JLabel v = new JLabel(val);
        v.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        v.setForeground(GOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    // ── Canvas + HUD + Aim Preview + Minimap + Toasts ──

    @SuppressWarnings("serial")
    private final class GameCanvasPanel extends JPanel {
        GameCanvasPanel() {
            setBackground(VOID_COLOR);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            int w = getWidth();
            int h = getHeight();

            // 1. World, balls, particles, rings, beams
            renderer.render(g, w, h, camX, camY, zoom, physics, particles);

            // 2. Aim Preview
            renderAimPreview(g);

            // 3. HUD & Docks
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            renderHUD(g, w, h);

            g.dispose();
        }
    }

    private void renderAimPreview(Graphics2D g) {
        if (!aim.active || skillTreeOpen) return;
        double[] p0 = worldToScreen(aim.startX, aim.startY);
        double[] p1 = worldToScreen(aim.curX, aim.curY);
        double sx0 = p0[0], sy0 = p0[1];
        double sx1 = p1[0], sy1 = p1[1];
        BallDef def = BALL_DEFS[aim.ballType];
        Color col = aim.valid ? Color.decode(def.hex) : new Color(0xf0, 0x48, 0x48);
        double rad = Math.max(4.0, def.radius * zoom);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), aim.valid ? 140 : 90));
        g.fill(new Ellipse2D.Double(sx0 - rad, sy0 - rad, rad * 2.0, rad * 2.0));
        g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 230));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Double(sx0 - rad, sy0 - rad, rad * 2.0, rad * 2.0));

        double pullDx = sx1 - sx0;
        double pullDy = sy1 - sy0;
        double len = Math.hypot(pullDx, pullDy);
        if (aim.valid && len > 6.0) {
            Stroke savedS = g.getStroke();
            g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 97));
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {3f, 4f}, 0f));
            g.draw(new Line2D.Double(sx0, sy0, sx1, sy1));

            g.setStroke(savedS);
            g.setColor(col);
            double tx = sx0 - pullDx;
            double ty = sy0 - pullDy;
            double ux = -pullDx / len;
            double uy = -pullDy / len;
            g.draw(new Line2D.Double(sx0, sy0, tx, ty));

            double head = 8.0;
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(tx, ty);
            arrow.lineTo(tx - ux * head - uy * (head * 0.55), ty - uy * head + ux * (head * 0.55));
            arrow.lineTo(tx - ux * head + uy * (head * 0.55), ty - uy * head - ux * (head * 0.55));
            arrow.closePath();
            g.fill(arrow);
        }
    }

    private void renderHUD(Graphics2D g, int w, int h) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);

        // ── Top-Left Currency Box ──
        String pxStr = nf.format((long) Math.floor(economy.pixels));
        g.setFont(FONT_CURRENCY);
        FontMetrics cfm = g.getFontMetrics();
        int cw = 12 + cfm.stringWidth(pxStr) + 6 + 10 + 14;
        int ch = 40;
        g.setColor(CURRENCY_BG);
        g.fillRect(0, 0, cw, ch);
        g.setColor(CURRENCY_BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawLine(cw, 0, cw, ch);
        g.drawLine(0, ch, cw, ch);
        g.setColor(TEXT_MAIN);
        g.drawString(pxStr, 12, 28);
        g.setFont(FONT_DOT);
        g.setColor(Color.WHITE);
        g.drawString("♦", 12 + cfm.stringWidth(pxStr) + 6, 26);

        // ── Top-Right Cluster ──
        int rightPad = 16;
        int topY = 14;
        whiteStarRect = new Rectangle2D.Double(w - rightPad - 52, topY, 52, 52);
        purpleStarRect = new Rectangle2D.Double(whiteStarRect.getX() - 14 - 52, topY, 52, 52);

        double levelX = purpleStarRect.getX() - 14 - 210;
        double levelW = 210;
        double pct = Math.min(1.0, world.destroyedCount / 10_000_000.0);
        g.setColor(new Color(255, 255, 255, 36));
        g.fillRect((int) levelX, topY + 6, (int) levelW, 3);
        g.setColor(ORANGE);
        g.fillRect((int) levelX, topY + 6, (int) Math.round(levelW * pct), 3);

        g.setFont(FONT_XP);
        FontMetrics xfm = g.getFontMetrics();
        String xpText = nf.format(world.destroyedCount) + " / 10,000,000";
        g.setColor(new Color(0xdb, 0xe4, 0xec));
        g.drawString(xpText, (int) (levelX + levelW - xfm.stringWidth(xpText)), topY + 23);

        drawStarBox(g, purpleStarRect, PURPLE, new Color(0xd8, 0x5a, 0xff), String.valueOf(economy.skillPoints));
        drawStarBox(g, whiteStarRect, new Color(0xd8, 0xe2, 0xec), new Color(0xe8, 0xf0, 0xf8), String.valueOf(economy.relicStars));

        // ── Left & Right Docks ──
        dockHits.clear();
        double ly = 108;
        for (int tid : DOCK_ORDER) {
            BallDef def = BALL_DEFS[tid];
            boolean unlocked = economy.unlocked[tid] != 0;
            if (!unlocked) {
                g.setColor(new Color(0x3c, 0x46, 0x4f, 166));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(16 + 16, ly + 12, 16, 16));
                g.fill(new Ellipse2D.Double(16 + 21, ly + 17, 6, 6));
                ly += 40;
                continue;
            }
            Rectangle2D rect = new Rectangle2D.Double(16, ly, 48, 48);
            dockHits.add(new DockSlotHit(rect, tid, true));
            double cost = economy.getBallCost(tid, 1);
            boolean afford = economy.pixels >= cost;
            boolean sel = selectedBall == tid;
            Color sc = Color.decode(def.hex);
            float alpha = afford ? 1.0f : 0.48f;

            g.setColor(new Color(6, 10, 14, Math.round(230 * alpha)));
            g.fill(rect);
            g.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.round(255 * alpha)));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(rect);

            // Orb
            g.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.round(230 * alpha)));
            g.fill(new Ellipse2D.Double(16 + 15, ly + 10, 18, 18));

            // Cost
            String cText = Economy.formatNum(cost);
            g.setFont(FONT_COST);
            FontMetrics cOfm = g.getFontMetrics();
            int tw = cOfm.stringWidth(cText + "♦");
            int tx = (int) (16 + 24 - tw / 2.0);
            g.setColor(new Color(255, 255, 255, Math.round(255 * alpha)));
            g.drawString(cText, tx, (int) (ly + 43));
            g.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.round(255 * alpha)));
            g.drawString("♦", tx + cOfm.stringWidth(cText), (int) (ly + 43));

            if (sel) drawCornerBrackets(g, rect);
            ly += 58;
        }

        // Right Dock (bottom-up at right: 18, bottom: 86)
        List<Integer> rightIds = new ArrayList<>();
        for (int tid : DOCK_ORDER) {
            if (economy.owned[tid] > 0 || tid == selectedBall) rightIds.add(tid);
        }
        rightIds.add(BALL_TYPE.GUIDING);

        double ry = h - 86 - rightIds.size() * 48 - Math.max(0, rightIds.size() - 1) * 12;
        for (int tid : rightIds) {
            BallDef def = BALL_DEFS[tid];
            int count = tid == BALL_TYPE.GUIDING ? economy.guidingBalls : economy.owned[tid];
            boolean dim = tid == BALL_TYPE.GUIDING && count <= 0;
            float alpha = dim ? 0.48f : 1.0f;
            Rectangle2D rect = new Rectangle2D.Double(w - 18 - 48, ry, 48, 48);
            dockHits.add(new DockSlotHit(rect, tid, false));
            Color sc = Color.decode(def.hex);

            g.setColor(new Color(6, 10, 14, Math.round(230 * alpha)));
            g.fill(rect);
            g.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.round(255 * alpha)));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(rect);

            g.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.round(230 * alpha)));
            g.fill(new Ellipse2D.Double(rect.getX() + 15, ry + 15, 18, 18));

            g.setFont(FONT_COST);
            g.setColor(new Color(255, 255, 255, Math.round(255 * alpha)));
            g.drawString(String.valueOf(count), (int) rect.getX() + 4, (int) ry + 12);

            if (selectedBall == tid) drawCornerBrackets(g, rect);
            ry += 60;
        }

        // ── Micro Controls (bottom-left) ──
        microHits.clear();
        String[][] btns = {
            {"map", "MAP"},
            {"pause", paused ? ">" : "II"},
            {"mute", "SFX"},
            {"save", "SAV"},
            {"cfg", "CFG"},
        };
        double mx = 12;
        double my = h - 28;
        g.setFont(FONT_MICRO);
        FontMetrics mfm = g.getFontMetrics();
        double barStart = mx;
        for (String[] b : btns) {
            int bw = mfm.stringWidth(b[1]) + 12;
            Rectangle2D br = new Rectangle2D.Double(mx, my, bw, 18);
            microHits.add(new MicroHit(br, b[0]));
            mx += bw + 4;
        }
        microBarRect = new Rectangle2D.Double(barStart - 4, my - 4, mx - barStart + 4, 26);
        float microAlpha = microBarRect.contains(mouseSX, mouseSY) ? 1.0f : 0.42f;
        for (int i = 0; i < btns.length; i++) {
            String id = btns[i][0];
            String label = btns[i][1];
            Rectangle2D br = microHits.get(i).rect;
            boolean active = ("pause".equals(id) && paused) || ("mute".equals(id) && muted);
            g.setColor(new Color(6, 10, 14, Math.round(216 * microAlpha)));
            g.fill(br);
            Color bc = active ? ORANGE : (br.contains(mouseSX, mouseSY) ? Color.WHITE : new Color(0x3c, 0x48, 0x54));
            g.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), Math.round(255 * microAlpha)));
            g.setStroke(new BasicStroke(1f));
            g.draw(br);
            Color tc = active ? ORANGE : (br.contains(mouseSX, mouseSY) ? Color.WHITE : new Color(0xcb, 0xd5, 0xe1));
            g.setColor(new Color(tc.getRed(), tc.getGreen(), tc.getBlue(), Math.round(255 * microAlpha)));
            g.drawString(label, (int) br.getX() + 6, (int) br.getY() + 12);
        }

        // ── Popup Minimap ──
        if (minimapOpen) {
            double mapX = 12;
            double mapY = h - 38 - 208;
            minimapBoxRect = new Rectangle2D.Double(mapX, mapY, 190, 208);
            minimapCloseRect = new Rectangle2D.Double(mapX + 190 - 22, mapY + 4, 17, 15);
            minimapCanvasRect = new Rectangle2D.Double(mapX + 5, mapY + 23, 180, 180);

            g.setColor(new Color(6, 10, 14, 240));
            g.fill(minimapBoxRect);
            g.setColor(new Color(0x7d, 0x8b, 0x99));
            g.draw(minimapBoxRect);

            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
            g.setColor(new Color(0xcb, 0xd5, 0xe1));
            g.drawString(Math.round(camX) + ", " + Math.round(camY), (int) mapX + 6, (int) mapY + 15);

            g.setColor(new Color(0x55, 0x62, 0x70));
            g.draw(minimapCloseRect);
            g.setColor(new Color(0xcb, 0xd5, 0xe1));
            g.drawString("X", (int) minimapCloseRect.getX() + 5, (int) minimapCloseRect.getY() + 11);

            g.drawImage(renderer.minimapImage, (int) minimapCanvasRect.getX(), (int) minimapCanvasRect.getY(), null);
        }

        // ── Toasts ──
        synchronized (toasts) {
            int ty = 52;
            g.setFont(FONT_TOAST);
            FontMetrics tfm = g.getFontMetrics();
            for (ToastItem t : toasts) {
                float alpha = t.age > 2.8 ? (float) Math.max(0.0, 1.0 - (t.age - 2.8) / 0.32) : 1.0f;
                int tw = tfm.stringWidth(t.text) + 20;
                g.setColor(new Color(6, 10, 14, Math.round(235 * alpha)));
                g.fillRect(78, ty, tw, 24);
                Color barCol = switch (t.kind) {
                    case "relic" -> GOLD;
                    case "upgrade" -> new Color(0xd8, 0x5a, 0xff);
                    default -> new Color(0x00, 0xd6, 0xff);
                };
                g.setColor(new Color(barCol.getRed(), barCol.getGreen(), barCol.getBlue(), Math.round(255 * alpha)));
                g.fillRect(78, ty, 3, 24);
                Color textCol = switch (t.kind) {
                    case "relic" -> new Color(0xfe, 0xf0, 0x8a);
                    case "upgrade" -> new Color(0xf5, 0xd0, 0xfe);
                    default -> TEXT_MAIN;
                };
                g.setColor(new Color(textCol.getRed(), textCol.getGreen(), textCol.getBlue(), Math.round(255 * alpha)));
                g.drawString(t.text, 88, ty + 16);
                ty += 29;
            }
        }

        // ── Dock Tooltip ──
        if (hoveredDock != null && !skillTreeOpen) {
            BallDef def = BALL_DEFS[hoveredDock.ballType];
            String l1 = def.name;
            String l2 = def.desc;
            String l3 = hoveredDock.ballType == BALL_TYPE.GUIDING
                ? "Stock: " + economy.guidingBalls + " / " + economy.maxGuidingBalls
                : String.format(Locale.US, "Owned: %d · DMG: %.1f", economy.owned[def.id], economy.getBallDamage(def.id));
            g.setFont(FONT_TIP_BOLD);
            int maxW = g.getFontMetrics().stringWidth(l1);
            g.setFont(FONT_TIP);
            maxW = Math.max(maxW, g.getFontMetrics().stringWidth(l2));
            maxW = Math.max(maxW, g.getFontMetrics().stringWidth(l3));
            int bw = maxW + 16;
            int bh = 54;
            int tx = hoveredDock.isLeft ? mouseSX + 16 : mouseSX - bw - 16;
            int ty = Math.max(8, Math.min(h - bh - 8, mouseSY - 6));

            g.setColor(new Color(6, 10, 14, 245));
            g.fillRect(tx, ty, bw, bh);
            g.setColor(new Color(0xc8, 0xd2, 0xde));
            g.drawRect(tx, ty, bw, bh);

            g.setFont(FONT_TIP_BOLD);
            g.setColor(Color.decode(def.hex));
            g.drawString(l1, tx + 8, ty + 16);
            g.setFont(FONT_TIP);
            g.setColor(new Color(0xe8, 0xf0, 0xf8));
            g.drawString(l2, tx + 8, ty + 32);
            g.drawString(l3, tx + 8, ty + 47);
        }
    }

    private static void drawStarBox(Graphics2D g, Rectangle2D rect, Color border, Color glyphCol, String countText) {
        g.setColor(new Color(border.getRed(), border.getGreen(), border.getBlue(), 55));
        g.setStroke(new BasicStroke(5f));
        g.draw(rect);

        g.setColor(new Color(8, 10, 14, 224));
        g.fill(rect);
        g.setColor(border);
        g.setStroke(new BasicStroke(2f));
        g.draw(rect);

        g.setFont(FONT_STAR);
        FontMetrics fm = g.getFontMetrics();
        String glyph = "✦";
        g.setColor(glyphCol);
        g.drawString(glyph, (int) (rect.getCenterX() - fm.stringWidth(glyph) / 2.0),
            (int) (rect.getCenterY() + fm.getAscent() * 0.36));

        g.setFont(FONT_STAR_NUM);
        FontMetrics nfm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(countText, (int) (rect.getMaxX() - 4 - nfm.stringWidth(countText)),
            (int) (rect.getMaxY() - 4));
    }

    private static void drawCornerBrackets(Graphics2D g, Rectangle2D r) {
        double x0 = r.getX() - 6;
        double y0 = r.getY() - 6;
        double x1 = r.getMaxX() + 6;
        double y1 = r.getMaxY() + 6;
        double len = 9;
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.draw(new Line2D.Double(x0, y0, x0 + len, y0));
        g.draw(new Line2D.Double(x0, y0, x0, y0 + len));
        g.draw(new Line2D.Double(x1 - len, y0, x1, y0));
        g.draw(new Line2D.Double(x1, y0, x1, y0 + len));
        g.draw(new Line2D.Double(x0, y1, x0 + len, y1));
        g.draw(new Line2D.Double(x0, y1 - len, x0, y1));
        g.draw(new Line2D.Double(x1 - len, y1, x1, y1));
        g.draw(new Line2D.Double(x1, y1 - len, x1, y1));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GameApp().show());
    }
}

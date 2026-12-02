package br.unirv.ed2.cfs.ui;

import br.unirv.ed2.cfs.model.ProcessInfo;
import br.unirv.ed2.cfs.structure.NodeColor;
import br.unirv.ed2.cfs.structure.RBNode;
import br.unirv.ed2.cfs.structure.RedBlackTree;
import br.unirv.ed2.cfs.structure.RedBlackTree.SearchResult;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class TreeVisualizationPanel extends JPanel {

    private static class NodePosition {
        final RBNode node;
        final boolean isNilLeaf;
        final double x;
        final double y;

        NodePosition(RBNode node, boolean isNilLeaf, double x, double y) {
            this.node = node;
            this.isNilLeaf = isNilLeaf;
            this.x = x;
            this.y = y;
        }
    }

    private static final Color BG_COLOR = new Color(248, 250, 252);
    private static final Color GRID_COLOR = new Color(226, 232, 240);
    private static final Color RED_NODE_COLOR = new Color(211, 47, 47);
    private static final Color BLACK_NODE_COLOR = new Color(30, 41, 59);
    private static final Color NIL_NODE_COLOR = new Color(71, 85, 105);
    private static final Color EDGE_COLOR = new Color(100, 116, 139);
    private static final Color MIN_HALO_COLOR = new Color(16, 185, 129);
    private static final Color SEARCH_PATH_COLOR = new Color(14, 165, 233);
    private static final Color SEARCH_TARGET_COLOR = new Color(245, 158, 11);

    private static final int NODE_RADIUS = 27;
    private static final int NIL_WIDTH = 34;
    private static final int NIL_HEIGHT = 20;
    private static final int LEVEL_HEIGHT = 96;
    private static final int HORIZONTAL_SLOT = 86;
    private static final int NIL_HORIZONTAL_SLOT = 48;

    private RedBlackTree tree;
    private SearchResult searchResult;
    private boolean showNilNodes = false;
    private double zoom = 1.0;
    private double panX = 0;
    private double panY = 0;
    private Point lastDragPoint;

    private final List<NodePosition> renderedNodes = new ArrayList<>();
    private final Map<RBNode, NodePosition> realNodePositions = new IdentityHashMap<>();
    private final Map<RBNode, Integer> inOrderSlot = new IdentityHashMap<>();
    private int slotCounter = 0;

    private Consumer<ProcessInfo> onNodeClicked;

    public TreeVisualizationPanel(RedBlackTree tree) {
        this.tree = tree;
        setBackground(BG_COLOR);
        setOpaque(true);
        setLayout(new BorderLayout());

        JPanel toolbar = buildOverlayToolbar();
        add(toolbar, BorderLayout.NORTH);

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastDragPoint = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastDragPoint != null) {
                    panX += e.getX() - lastDragPoint.x;
                    panY += e.getY() - lastDragPoint.y;
                    lastDragPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleNodeClick(e.getPoint());
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = (e.getWheelRotation() < 0) ? 1.1 : 0.9;
                setZoom(zoom * factor);
            }
        };

        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
        addMouseWheelListener(mouseHandler);
    }

    private JPanel buildOverlayToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        bar.setOpaque(false);

        JCheckBox chkNil = new JCheckBox("Exibir folhas NIL", showNilNodes);
        chkNil.setOpaque(true);
        chkNil.setBackground(new Color(255, 255, 255, 230));
        chkNil.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chkNil.addActionListener(e -> {
            this.showNilNodes = chkNil.isSelected();
            repaint();
        });

        JButton btnZoomIn = createMiniButton("+ Zoom");
        btnZoomIn.addActionListener(e -> setZoom(zoom * 1.15));

        JButton btnZoomOut = createMiniButton("- Zoom");
        btnZoomOut.addActionListener(e -> setZoom(zoom / 1.15));

        JButton btnReset = createMiniButton("Centralizar");
        btnReset.addActionListener(e -> resetView());

        bar.add(chkNil);
        bar.add(btnZoomOut);
        bar.add(btnZoomIn);
        bar.add(btnReset);
        return bar;
    }

    private JButton createMiniButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBackground(Color.WHITE);
        btn.setMargin(new Insets(3, 8, 3, 8));
        return btn;
    }

    public void setOnNodeClicked(Consumer<ProcessInfo> onNodeClicked) {
        this.onNodeClicked = onNodeClicked;
    }

    public void setTree(RedBlackTree tree) {
        this.tree = tree;
        repaint();
    }

    public void setSearchResult(SearchResult searchResult) {
        this.searchResult = searchResult;
        repaint();
    }

    public void setZoom(double newZoom) {
        this.zoom = Math.max(0.35, Math.min(2.2, newZoom));
        repaint();
    }

    public void resetView() {
        this.zoom = 1.0;
        this.panX = 0;
        this.panY = 0;
        repaint();
    }

    private void handleNodeClick(Point clickPoint) {
        if (onNodeClicked == null || renderedNodes.isEmpty()) {
            return;
        }
        double worldX = (clickPoint.x - panX) / zoom;
        double worldY = (clickPoint.y - panY) / zoom;

        for (NodePosition pos : renderedNodes) {
            if (!pos.isNilLeaf && pos.node != null && pos.node.getProcess() != null) {
                double dx = worldX - pos.x;
                double dy = worldY - pos.y;
                if (dx * dx + dy * dy <= NODE_RADIUS * NODE_RADIUS) {
                    onNodeClicked.accept(pos.node.getProcess());
                    return;
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawBackgroundGrid(g2);

        if (tree == null || tree.isEmpty()) {
            drawEmptyState(g2);
            drawLegend(g2);
            g2.dispose();
            return;
        }

        computeLayout();

        Graphics2D worldG = (Graphics2D) g2.create();
        worldG.translate(panX, panY);
        worldG.scale(zoom, zoom);

        drawEdges(worldG);
        drawNodes(worldG);
        worldG.dispose();

        drawLegend(g2);
        g2.dispose();
    }

    private void drawBackgroundGrid(Graphics2D g2) {
        g2.setColor(GRID_COLOR);
        int step = 32;
        for (int x = 0; x < getWidth(); x += step) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += step) {
            g2.drawLine(0, y, getWidth(), y);
        }
    }

    private void drawEmptyState(Graphics2D g2) {
        String title = "Árvore Rubro-Negra Vazia (root = NIL)";
        String subtitle = "Crie um processo à esquerda ou carregue um cenário de demonstração.";
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        FontMetrics fm1 = g2.getFontMetrics();
        g2.setColor(new Color(71, 85, 105));
        g2.drawString(title, (getWidth() - fm1.stringWidth(title)) / 2, getHeight() / 2 - 10);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.setColor(new Color(100, 116, 139));
        g2.drawString(subtitle, (getWidth() - fm2.stringWidth(subtitle)) / 2, getHeight() / 2 + 16);
    }

    private void computeLayout() {
        renderedNodes.clear();
        realNodePositions.clear();
        inOrderSlot.clear();
        slotCounter = 0;

        RBNode root = tree.getRoot();
        RBNode nil = tree.getNil();

        assignSlots(root, nil);

        int totalSlots = Math.max(1, slotCounter);
        int slotWidth = showNilNodes ? NIL_HORIZONTAL_SLOT : HORIZONTAL_SLOT;
        double treeWidth = (totalSlots - 1) * (double) slotWidth;
        double startX = Math.max(80.0, (getWidth() / zoom - treeWidth) / 2.0);
        double startY = 85.0;

        buildNodePositions(root, nil, 0, startX, startY, slotWidth);
    }

    private void assignSlots(RBNode node, RBNode nil) {
        if (node == nil) {
            if (showNilNodes) {
                slotCounter++;
            }
            return;
        }
        assignSlots(node.getLeft(), nil);
        inOrderSlot.put(node, slotCounter++);
        assignSlots(node.getRight(), nil);
    }

    private void buildNodePositions(RBNode node, RBNode nil, int depth,
                                    double startX, double startY, int slotWidth) {
        if (node == nil) {
            return;
        }

        double x = startX + inOrderSlot.get(node) * (double) slotWidth;
        double y = startY + depth * (double) LEVEL_HEIGHT;

        NodePosition pos = new NodePosition(node, false, x, y);
        renderedNodes.add(pos);
        realNodePositions.put(node, pos);

        if (node.getLeft() != nil) {
            buildNodePositions(node.getLeft(), nil, depth + 1, startX, startY, slotWidth);
        } else if (showNilNodes) {
            double nilX = x - slotWidth * 0.45;
            double nilY = startY + (depth + 1) * (double) LEVEL_HEIGHT;
            renderedNodes.add(new NodePosition(node, true, nilX, nilY));
        }

        if (node.getRight() != nil) {
            buildNodePositions(node.getRight(), nil, depth + 1, startX, startY, slotWidth);
        } else if (showNilNodes) {
            double nilX = x + slotWidth * 0.45;
            double nilY = startY + (depth + 1) * (double) LEVEL_HEIGHT;
            renderedNodes.add(new NodePosition(node, true, nilX, nilY));
        }
    }

    private void drawEdges(Graphics2D g2) {
        RBNode nil = tree.getNil();
        Set<RBNode> pathSet = buildSearchPathSet();

        for (NodePosition pos : renderedNodes) {
            if (pos.isNilLeaf) {
                NodePosition parentPos = realNodePositions.get(pos.node);
                if (parentPos != null) {
                    g2.setColor(new Color(148, 163, 184));
                    g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            0, new float[]{4f, 4f}, 0));
                    g2.drawLine((int) parentPos.x, (int) parentPos.y, (int) pos.x, (int) pos.y);
                }
                continue;
            }

            RBNode node = pos.node;
            if (node.getLeft() != nil) {
                NodePosition leftPos = realNodePositions.get(node.getLeft());
                boolean onSearchPath = pathSet.contains(node) && pathSet.contains(node.getLeft());
                drawConnection(g2, pos, leftPos, onSearchPath);
            }
            if (node.getRight() != nil) {
                NodePosition rightPos = realNodePositions.get(node.getRight());
                boolean onSearchPath = pathSet.contains(node) && pathSet.contains(node.getRight());
                drawConnection(g2, pos, rightPos, onSearchPath);
            }
        }
    }

    private void drawConnection(Graphics2D g2, NodePosition from, NodePosition to, boolean highlight) {
        if (from == null || to == null) {
            return;
        }
        g2.setColor(highlight ? SEARCH_PATH_COLOR : EDGE_COLOR);
        g2.setStroke(new BasicStroke(highlight ? 3.0f : 1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) from.x, (int) from.y, (int) to.x, (int) to.y);
    }

    private void drawNodes(Graphics2D g2) {
        RBNode minNode = tree.minimumNode();
        Set<RBNode> pathSet = buildSearchPathSet();
        RBNode targetNode = (searchResult != null) ? searchResult.getNode() : null;

        for (NodePosition pos : renderedNodes) {
            if (pos.isNilLeaf) {
                drawNilBox(g2, pos.x, pos.y);
                continue;
            }

            RBNode node = pos.node;
            ProcessInfo proc = node.getProcess();
            boolean isMin = (node == minNode);
            boolean isTarget = (node == targetNode);
            boolean isInSearchPath = pathSet.contains(node);

            if (isMin) {
                g2.setColor(MIN_HALO_COLOR);
                g2.setStroke(new BasicStroke(4.0f));
                g2.draw(new Ellipse2D.Double(pos.x - NODE_RADIUS - 5, pos.y - NODE_RADIUS - 5,
                        (NODE_RADIUS + 5) * 2.0, (NODE_RADIUS + 5) * 2.0));
            }

            if (isInSearchPath && !isTarget) {
                g2.setColor(SEARCH_PATH_COLOR);
                g2.setStroke(new BasicStroke(3.2f));
                g2.draw(new Ellipse2D.Double(pos.x - NODE_RADIUS - 3, pos.y - NODE_RADIUS - 3,
                        (NODE_RADIUS + 3) * 2.0, (NODE_RADIUS + 3) * 2.0));
            }

            if (isTarget) {
                g2.setColor(SEARCH_TARGET_COLOR);
                g2.setStroke(new BasicStroke(4.2f));
                g2.draw(new Ellipse2D.Double(pos.x - NODE_RADIUS - 4, pos.y - NODE_RADIUS - 4,
                        (NODE_RADIUS + 4) * 2.0, (NODE_RADIUS + 4) * 2.0));
            }

            g2.setColor(new Color(15, 23, 42, 35));
            g2.fill(new Ellipse2D.Double(pos.x - NODE_RADIUS + 2, pos.y - NODE_RADIUS + 3,
                    NODE_RADIUS * 2.0, NODE_RADIUS * 2.0));

            Color fillColor = (node.getColor() == NodeColor.RED) ? RED_NODE_COLOR : BLACK_NODE_COLOR;
            g2.setColor(fillColor);
            g2.fill(new Ellipse2D.Double(pos.x - NODE_RADIUS, pos.y - NODE_RADIUS,
                    NODE_RADIUS * 2.0, NODE_RADIUS * 2.0));

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(new Ellipse2D.Double(pos.x - NODE_RADIUS, pos.y - NODE_RADIUS,
                    NODE_RADIUS * 2.0, NODE_RADIUS * 2.0));

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            String keyStr = node.getKey() + "ms";
            FontMetrics fmKey = g2.getFontMetrics();
            g2.drawString(keyStr, (float) (pos.x - fmKey.stringWidth(keyStr) / 2.0), (float) (pos.y - 1));

            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            String pidStr = "PID " + proc.getPid();
            FontMetrics fmPid = g2.getFontMetrics();
            g2.setColor(new Color(226, 232, 240));
            g2.drawString(pidStr, (float) (pos.x - fmPid.stringWidth(pidStr) / 2.0), (float) (pos.y + 13));

            String nameLabel = truncate(proc.getName(), 12);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fmName = g2.getFontMetrics();
            int pillW = fmName.stringWidth(nameLabel) + 10;
            int pillH = 16;
            double pillX = pos.x - pillW / 2.0;
            double pillY = pos.y + NODE_RADIUS + 4;

            g2.setColor(new Color(255, 255, 255, 235));
            g2.fill(new RoundRectangle2D.Double(pillX, pillY, pillW, pillH, 8, 8));
            g2.setColor(new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(pillX, pillY, pillW, pillH, 8, 8));
            g2.setColor(new Color(30, 41, 59));
            g2.drawString(nameLabel, (float) (pillX + 5), (float) (pillY + 12));

            if (isMin) {
                String badge = "PRÓXIMO CPU";
                g2.setFont(new Font("SansSerif", Font.BOLD, 9));
                FontMetrics fmBadge = g2.getFontMetrics();
                int bw = fmBadge.stringWidth(badge) + 8;
                double bx = pos.x - bw / 2.0;
                double by = pos.y - NODE_RADIUS - 20;
                g2.setColor(MIN_HALO_COLOR);
                g2.fill(new RoundRectangle2D.Double(bx, by, bw, 14, 6, 6));
                g2.setColor(Color.WHITE);
                g2.drawString(badge, (float) (bx + 4), (float) (by + 10));
            }
        }
    }

    private void drawNilBox(Graphics2D g2, double x, double y) {
        double rx = x - NIL_WIDTH / 2.0;
        double ry = y - NIL_HEIGHT / 2.0;
        g2.setColor(NIL_NODE_COLOR);
        g2.fill(new RoundRectangle2D.Double(rx, ry, NIL_WIDTH, NIL_HEIGHT, 6, 6));
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Monospaced", Font.BOLD, 10));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("NIL", (float) (x - fm.stringWidth("NIL") / 2.0), (float) (y + 4));
    }

    private void drawLegend(Graphics2D g2) {
        int x = 12;
        int y = 10;
        g2.setColor(new Color(255, 255, 255, 232));
        g2.fill(new RoundRectangle2D.Double(x, y, 255, 96, 10, 10));
        g2.setColor(new Color(203, 213, 225));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(x, y, 255, 96, 10, 10));

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(30, 41, 59));
        g2.drawString("Legenda da Árvore Rubro-Negra", x + 10, y + 17);

        drawLegendItem(g2, x + 12, y + 29, RED_NODE_COLOR, "Nó Vermelho");
        drawLegendItem(g2, x + 132, y + 29, BLACK_NODE_COLOR, "Nó Preto");
        drawLegendItem(g2, x + 12, y + 51, MIN_HALO_COLOR, "Próximo CFS (min)");
        drawLegendItem(g2, x + 132, y + 51, SEARCH_PATH_COLOR, "Caminho Busca");
        drawLegendItem(g2, x + 12, y + 73, SEARCH_TARGET_COLOR, "Nó Encontrado");
        drawLegendItem(g2, x + 132, y + 73, NIL_NODE_COLOR, "Sentinela NIL");
    }

    private void drawLegendItem(Graphics2D g2, int x, int y, Color color, String text) {
        g2.setColor(color);
        g2.fillOval(x, y, 11, 11);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(51, 65, 85));
        g2.drawString(text, x + 16, y + 10);
    }

    private Set<RBNode> buildSearchPathSet() {
        Set<RBNode> set = Collections.newSetFromMap(new IdentityHashMap<>());
        if (searchResult != null && searchResult.getPath() != null) {
            set.addAll(searchResult.getPath());
        }
        return set;
    }

    private String truncate(String s, int max) {
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, max - 1) + "…";
    }
}

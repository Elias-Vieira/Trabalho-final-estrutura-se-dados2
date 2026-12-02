package br.unirv.ed2.cfs.ui;

import br.unirv.ed2.cfs.model.ProcessInfo;
import br.unirv.ed2.cfs.scheduler.CFSScheduler;
import br.unirv.ed2.cfs.scheduler.CFSScheduler.ExecutionOutcome;
import br.unirv.ed2.cfs.structure.RedBlackTree;
import br.unirv.ed2.cfs.structure.RedBlackTree.SearchResult;
import br.unirv.ed2.cfs.structure.RedBlackTree.ValidationResult;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainFrame extends JFrame {

    private final CFSScheduler scheduler;
    private final TreeVisualizationPanel treePanel;
    private final ControlPanel controlPanel;
    private final ReadyQueuePanel readyQueuePanel;
    private final LogAndStatusPanel logPanel;

    private final JLabel lblProcessCount;
    private final JLabel lblNextProcess;
    private final JLabel lblHeights;
    private final JLabel lblOperations;
    private final JLabel lblInvariantBadge;
    private final JLabel lblStatusBar;
    private final JPanel statusPanel;

    public MainFrame() {
        super("Agendador de Processos Linux CFS — Árvore Rubro-Negra (ED2)");
        this.scheduler = new CFSScheduler();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 760));
        setPreferredSize(new Dimension(1340, 840));
        setLayout(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout(12, 8));
        headerPanel.setBackground(new Color(15, 23, 42));
        headerPanel.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel titleLbl = new JLabel("Linux CFS (Completely Fair Scheduler) — Árvore Rubro-Negra");
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 17));
        titleLbl.setForeground(Color.WHITE);

        JPanel metricsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 2));
        metricsRow.setOpaque(false);

        lblProcessCount = createMetricLabel();
        lblNextProcess = createMetricLabel();
        lblHeights = createMetricLabel();
        lblOperations = createMetricLabel();
        lblInvariantBadge = new JLabel();
        lblInvariantBadge.setOpaque(true);
        lblInvariantBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblInvariantBadge.setBorder(new EmptyBorder(4, 10, 4, 10));

        metricsRow.add(lblProcessCount);
        metricsRow.add(lblNextProcess);
        metricsRow.add(lblHeights);
        metricsRow.add(lblOperations);

        headerPanel.add(titleLbl, BorderLayout.NORTH);
        headerPanel.add(metricsRow, BorderLayout.CENTER);
        headerPanel.add(lblInvariantBadge, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        controlPanel = new ControlPanel(createActions());
        JScrollPane leftScroll = new JScrollPane(controlPanel);
        leftScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(203, 213, 225)));
        leftScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(leftScroll, BorderLayout.WEST);

        treePanel = new TreeVisualizationPanel(scheduler.getTree());
        treePanel.setOnNodeClicked(proc -> {
            controlPanel.populateSelectedProcess(proc);
            setStatus(String.format("Nó selecionado: PID=%d (%s) | vruntime=%dms | nice=%d | restante=%dms",
                    proc.getPid(), proc.getName(), proc.getVruntime(), proc.getNice(), proc.getRemainingTime()), false);
        });

        readyQueuePanel = new ReadyQueuePanel(proc -> {
            controlPanel.populateSelectedProcess(proc);
            setStatus(String.format("Processo selecionado na fila: PID=%d (%s) | vruntime=%dms",
                    proc.getPid(), proc.getName(), proc.getVruntime()), false);
        });

        logPanel = new LogAndStatusPanel();

        JTabbedPane bottomTabs = new JTabbedPane();
        bottomTabs.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomTabs.addTab("Fila de Execução Ordenada (Percurso Em-Ordem)", readyQueuePanel);
        bottomTabs.addTab("Log Estrutural (Rotações, Recolorações e Duplo-Preto)", logPanel);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, treePanel, bottomTabs);
        centerSplit.setResizeWeight(0.64);
        centerSplit.setDividerSize(7);
        centerSplit.setContinuousLayout(true);
        add(centerSplit, BorderLayout.CENTER);

        statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBorder(new EmptyBorder(6, 12, 6, 12));
        statusPanel.setBackground(new Color(226, 232, 240));
        lblStatusBar = new JLabel("Pronto.");
        lblStatusBar.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusPanel.add(lblStatusBar, BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        scheduler.loadLinuxCfsScenario();
        refreshAll("Cenário Linux CFS inicial carregado com 8 processos prontos.", false);

        pack();
        setLocationRelativeTo(null);
    }

    private JLabel createMetricLabel() {
        JLabel lbl = new JLabel();
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lbl.setForeground(new Color(226, 232, 240));
        return lbl;
    }

    private ControlPanel.Actions createActions() {
        return new ControlPanel.Actions() {
            @Override
            public void onCreateProcess(String pidText, String name, int nice,
                                        String vruntimeText, String burstText) {
                try {
                    int pid = parsePositiveInt(pidText, "PID");
                    long vruntime = parseNonNegativeLong(vruntimeText, "vruntime");
                    long burst = parsePositiveLong(burstText, "Burst total");

                    ProcessInfo created = scheduler.createProcess(pid, name, nice, vruntime, burst);
                    refreshAll(String.format(
                            "Processo criado e inserido: PID=%d (%s) | vruntime=%dms | nice=%d.",
                            created.getPid(), created.getName(), created.getVruntime(), created.getNice()), false);
                } catch (Exception ex) {
                    handleValidationError(ex.getMessage());
                }
            }

            @Override
            public void onSearch(boolean byVruntime, String keyText) {
                try {
                    if (scheduler.getTree().isEmpty()) {
                        throw new IllegalStateException("A árvore está vazia. Insira processos antes de buscar.");
                    }
                    SearchResult result;
                    if (byVruntime) {
                        long vruntime = parseNonNegativeLong(keyText, "vruntime");
                        result = scheduler.searchByVruntime(vruntime);
                    } else {
                        int pid = parsePositiveInt(keyText, "PID");
                        result = scheduler.searchByPid(pid);
                    }

                    treePanel.setSearchResult(result);
                    refreshMetricsAndLogs();

                    if (result.isFound()) {
                        ProcessInfo p = result.getProcess();
                        controlPanel.populateSelectedProcess(p);
                        setStatus(String.format(
                                "Encontrado em O(log n) (%d comparação(ões)): %s",
                                result.getComparisons(), p), false);
                    } else {
                        setStatus(String.format(
                                "Busca concluída (%d comparação(ões)): processo não encontrado na árvore.",
                                result.getComparisons()), true);
                    }
                } catch (Exception ex) {
                    handleValidationError(ex.getMessage());
                }
            }

            @Override
            public void onClearHighlight() {
                scheduler.clearLastSearchResult();
                treePanel.setSearchResult(null);
                setStatus("Destaque de busca limpo.", false);
            }

            @Override
            public void onExecuteQuantum(int quantumMs) {
                try {
                    ExecutionOutcome outcome = scheduler.executeNextQuantum(quantumMs);
                    refreshAll(outcome.getSummary(), false);
                } catch (Exception ex) {
                    handleValidationError(ex.getMessage());
                }
            }

            @Override
            public void onTerminateNext() {
                try {
                    ProcessInfo removed = scheduler.terminateNextProcess();
                    refreshAll(String.format(
                            "Próximo processo finalizado e removido da árvore: PID=%d (%s), vruntime=%dms.",
                            removed.getPid(), removed.getName(), removed.getVruntime()), false);
                } catch (Exception ex) {
                    handleValidationError(ex.getMessage());
                }
            }

            @Override
            public void onTerminateByKey(boolean byVruntime, String keyText) {
                try {
                    ProcessInfo removed;
                    if (byVruntime) {
                        long vruntime = parseNonNegativeLong(keyText, "vruntime");
                        removed = scheduler.terminateByVruntime(vruntime);
                    } else {
                        int pid = parsePositiveInt(keyText, "PID");
                        removed = scheduler.terminateByPid(pid);
                    }
                    refreshAll(String.format(
                            "Processo removido com sucesso: PID=%d (%s), vruntime=%dms.",
                            removed.getPid(), removed.getName(), removed.getVruntime()), false);
                } catch (Exception ex) {
                    handleValidationError(ex.getMessage());
                }
            }

            @Override
            public void onLoadLinuxCfs() {
                scheduler.loadLinuxCfsScenario();
                treePanel.resetView();
                refreshAll("Cenário Linux CFS (8 processos) carregado.", false);
            }

            @Override
            public void onLoadSequential() {
                scheduler.loadSequentialScenario();
                treePanel.resetView();
                refreshAll("Cenário Inserção Sequencial (vruntime 10..80) carregado — observe o balanceamento automático!", false);
            }

            @Override
            public void onLoadDoubleBlack() {
                scheduler.loadDoubleBlackScenario();
                treePanel.resetView();
                refreshAll("Cenário Teste Duplo-Preto carregado — experimente finalizar vruntime 10, 25 ou 40!", false);
            }

            @Override
            public void onReset() {
                scheduler.reset();
                treePanel.resetView();
                refreshAll("Árvore Rubro-Negra e histórico limpos.", false);
            }
        };
    }

    private void refreshAll(String statusMessage, boolean isError) {
        treePanel.setSearchResult(scheduler.getLastSearchResult());
        treePanel.repaint();
        readyQueuePanel.refresh(scheduler.getTree(), scheduler.getFinishedProcesses());
        controlPanel.setSuggestedPid(scheduler.getNextSuggestedPid());
        refreshMetricsAndLogs();
        setStatus(statusMessage, isError);
    }

    private void refreshMetricsAndLogs() {
        RedBlackTree tree = scheduler.getTree();
        ValidationResult validation = scheduler.validateTree();
        ProcessInfo min = tree.peekMinimum();

        lblProcessCount.setText("Prontos: " + tree.size()
                + " | Finalizados: " + scheduler.getFinishedProcesses().size());
        lblNextProcess.setText("Próximo CPU: " + (min == null ? "—"
                : "PID=" + min.getPid() + " (" + min.getVruntime() + "ms)"));
        lblHeights.setText("Altura: " + validation.getTreeHeight()
                + " | Altura Negra: " + validation.getBlackHeight()
                + " | CPU Total: " + scheduler.getTotalCpuTimeMs() + "ms");
        lblOperations.setText("Rotações: " + tree.getRotationCount()
                + " | Recolorações: " + tree.getRecolorCount()
                + " | Duplo-Preto: " + tree.getDoubleBlackCount());

        if (validation.isValid()) {
            lblInvariantBadge.setText("5/5 Propriedades RB: VÁLIDA (BH=" + validation.getBlackHeight() + ")");
            lblInvariantBadge.setBackground(new Color(16, 185, 129));
            lblInvariantBadge.setForeground(Color.WHITE);
        } else {
            lblInvariantBadge.setText("VIOLAÇÃO RB DETECTADA");
            lblInvariantBadge.setBackground(new Color(220, 38, 38));
            lblInvariantBadge.setForeground(Color.WHITE);
        }

        logPanel.refreshLogs(scheduler.getLogs());
    }

    private void handleValidationError(String message) {
        scheduler.logError(message);
        logPanel.refreshLogs(scheduler.getLogs());
        setStatus("Validação: " + message, true);
        JOptionPane.showMessageDialog(this, message, "Entrada ou Operação Inválida", JOptionPane.WARNING_MESSAGE);
    }

    private void setStatus(String message, boolean isError) {
        lblStatusBar.setText(message);
        if (isError) {
            statusPanel.setBackground(new Color(254, 226, 226));
            lblStatusBar.setForeground(new Color(153, 27, 27));
        } else {
            statusPanel.setBackground(new Color(220, 252, 231));
            lblStatusBar.setForeground(new Color(22, 101, 52));
        }
    }

    private int parsePositiveInt(String raw, String fieldName) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("O campo '" + fieldName + "' não pode ficar vazio.");
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val <= 0) {
                throw new IllegalArgumentException("O campo '" + fieldName + "' deve ser maior que zero.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("O campo '" + fieldName + "' deve ser um número inteiro válido.");
        }
    }

    private long parseNonNegativeLong(String raw, String fieldName) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("O campo '" + fieldName + "' não pode ficar vazio.");
        }
        try {
            long val = Long.parseLong(raw.trim());
            if (val < 0) {
                throw new IllegalArgumentException("O campo '" + fieldName + "' não pode ser negativo.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("O campo '" + fieldName + "' deve ser um número inteiro válido.");
        }
    }

    private long parsePositiveLong(String raw, String fieldName) {
        long val = parseNonNegativeLong(raw, fieldName);
        if (val <= 0) {
            throw new IllegalArgumentException("O campo '" + fieldName + "' deve ser maior que zero.");
        }
        return val;
    }
}

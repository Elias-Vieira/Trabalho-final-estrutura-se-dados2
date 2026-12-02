package br.unirv.ed2.cfs.ui;

import br.unirv.ed2.cfs.model.ProcessInfo;
import br.unirv.ed2.cfs.structure.NodeColor;
import br.unirv.ed2.cfs.structure.RBNode;
import br.unirv.ed2.cfs.structure.RedBlackTree;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ReadyQueuePanel extends JPanel {

    private static final String[] READY_COLUMNS = {
            "Ordem", "vruntime (ms)", "PID", "Processo", "Cor do Nó",
            "Nice", "Peso CFS", "Executado (ms)", "Restante (ms)", "Status"
    };

    private static final String[] FINISHED_COLUMNS = {
            "PID", "Processo", "vruntime Final (ms)", "Nice", "Burst Total (ms)", "Status"
    };

    private final DefaultTableModel readyModel;
    private final DefaultTableModel finishedModel;
    private final JTable readyTable;
    private List<ProcessInfo> currentInOrder = new ArrayList<>();

    public ReadyQueuePanel(Consumer<ProcessInfo> onRowSelected) {
        setLayout(new BorderLayout());

        readyModel = new DefaultTableModel(READY_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        readyTable = new JTable(readyModel);
        readyTable.setRowHeight(24);
        readyTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        readyTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        readyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        readyTable.getColumnModel().getColumn(4).setCellRenderer(new ColorBadgeRenderer());
        readyTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        readyTable.getColumnModel().getColumn(1).setPreferredWidth(95);
        readyTable.getColumnModel().getColumn(2).setPreferredWidth(60);

        readyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && onRowSelected != null) {
                int row = readyTable.getSelectedRow();
                if (row >= 0 && row < currentInOrder.size()) {
                    onRowSelected.accept(currentInOrder.get(row));
                }
            }
        });

        finishedModel = new DefaultTableModel(FINISHED_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable finishedTable = new JTable(finishedModel);
        finishedTable.setRowHeight(24);
        finishedTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        finishedTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

        JTabbedPane innerTabs = new JTabbedPane();
        innerTabs.addTab("Fila de Prontos (Percurso Em-Ordem)", new JScrollPane(readyTable));
        innerTabs.addTab("Processos Finalizados", new JScrollPane(finishedTable));

        add(innerTabs, BorderLayout.CENTER);
    }

    public void refresh(RedBlackTree tree, List<ProcessInfo> finishedProcesses) {
        readyModel.setRowCount(0);
        currentInOrder = new ArrayList<>();
        collectInOrderWithColor(tree.getRoot(), tree.getNil(), 1);

        finishedModel.setRowCount(0);
        for (int i = finishedProcesses.size() - 1; i >= 0; i--) {
            ProcessInfo p = finishedProcesses.get(i);
            finishedModel.addRow(new Object[]{
                    p.getPid(),
                    p.getName(),
                    p.getVruntime(),
                    p.getNice(),
                    p.getBurstTime(),
                    p.getState().getLabel()
            });
        }
    }

    private int collectInOrderWithColor(RBNode node, RBNode nil, int order) {
        if (node == nil) {
            return order;
        }
        order = collectInOrderWithColor(node.getLeft(), nil, order);
        ProcessInfo p = node.getProcess();
        currentInOrder.add(p);
        String status = (order == 1) ? "PRÓXIMO CPU (menor vruntime)" : p.getState().getLabel();
        readyModel.addRow(new Object[]{
                order + "º",
                p.getVruntime(),
                p.getPid(),
                p.getName(),
                node.getColor().getLabel().toUpperCase(),
                p.getNice(),
                p.getWeight(),
                p.getExecutedTime() + " / " + p.getBurstTime(),
                p.getRemainingTime(),
                status
        });
        order++;
        return collectInOrderWithColor(node.getRight(), nil, order);
    }

    private static class ColorBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
            String text = String.valueOf(value);
            if (!isSelected) {
                if (NodeColor.RED.getLabel().toUpperCase().equals(text)) {
                    lbl.setBackground(new Color(254, 226, 226));
                    lbl.setForeground(new Color(185, 28, 28));
                } else {
                    lbl.setBackground(new Color(226, 232, 240));
                    lbl.setForeground(new Color(15, 23, 42));
                }
            }
            return lbl;
        }
    }
}

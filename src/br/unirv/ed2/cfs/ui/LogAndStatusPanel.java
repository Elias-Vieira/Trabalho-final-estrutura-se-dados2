package br.unirv.ed2.cfs.ui;

import br.unirv.ed2.cfs.model.OperationTrace;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class LogAndStatusPanel extends JPanel {

    private final DefaultListModel<OperationTrace> listModel;
    private final JList<OperationTrace> logList;

    public LogAndStatusPanel() {
        setLayout(new BorderLayout());

        listModel = new DefaultListModel<>();
        logList = new JList<>(listModel);
        logList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logList.setCellRenderer(new TraceCellRenderer());

        add(new JScrollPane(logList), BorderLayout.CENTER);
    }

    public void refreshLogs(List<OperationTrace> traces) {
        listModel.clear();
        for (OperationTrace trace : traces) {
            listModel.addElement(trace);
        }
        if (!traces.isEmpty()) {
            int last = traces.size() - 1;
            logList.ensureIndexIsVisible(last);
        }
    }

    private static class TraceCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof OperationTrace && !isSelected) {
                OperationTrace trace = (OperationTrace) value;
                switch (trace.getCategory()) {
                    case ROTATION:
                        lbl.setForeground(new Color(124, 58, 237));
                        break;
                    case DOUBLE_BLACK:
                        lbl.setForeground(new Color(194, 65, 12));
                        break;
                    case RECOLOR:
                        lbl.setForeground(new Color(185, 28, 28));
                        break;
                    case SEARCH:
                        lbl.setForeground(new Color(2, 132, 199));
                        break;
                    case SCHEDULER:
                        lbl.setForeground(new Color(5, 150, 105));
                        break;
                    case ERROR:
                        lbl.setForeground(new Color(220, 38, 38));
                        break;
                    default:
                        lbl.setForeground(new Color(30, 41, 59));
                        break;
                }
            }
            return lbl;
        }
    }
}

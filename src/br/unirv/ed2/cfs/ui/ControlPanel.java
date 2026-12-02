package br.unirv.ed2.cfs.ui;

import br.unirv.ed2.cfs.model.ProcessInfo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

public class ControlPanel extends JPanel {

    public interface Actions {
        void onCreateProcess(String pidText, String name, int nice, String vruntimeText, String burstText);
        void onSearch(boolean byVruntime, String keyText);
        void onClearHighlight();
        void onExecuteQuantum(int quantumMs);
        void onTerminateNext();
        void onTerminateByKey(boolean byVruntime, String keyText);
        void onLoadLinuxCfs();
        void onLoadSequential();
        void onLoadDoubleBlack();
        void onReset();
    }

    private final JTextField txtPid;
    private final JTextField txtName;
    private final JTextField txtVruntime;
    private final JSpinner spnNice;
    private final JTextField txtBurst;

    private final JComboBox<String> cmbSearchMode;
    private final JTextField txtSearchKey;

    private final JSpinner spnQuantum;
    private final JComboBox<String> cmbRemoveMode;
    private final JTextField txtRemoveKey;

    public ControlPanel(Actions actions) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(new Color(241, 245, 249));
        setPreferredSize(new Dimension(320, 700));

        JPanel createCard = createCard("1. Criar Processo (Inserir na Árvore)");
        GridBagConstraints gbc = defaultGbc();

        txtPid = new JTextField("1001");
        txtName = new JTextField("worker-1");
        txtVruntime = new JTextField("50");
        spnNice = new JSpinner(new SpinnerNumberModel(0, -20, 19, 1));
        txtBurst = new JTextField("100");

        addFormRow(createCard, gbc, 0, "PID (único):", txtPid);
        addFormRow(createCard, gbc, 1, "Nome:", txtName);
        addFormRow(createCard, gbc, 2, "vruntime (ms):", txtVruntime);
        addFormRow(createCard, gbc, 3, "Prioridade (nice):", spnNice);
        addFormRow(createCard, gbc, 4, "Burst total (ms):", txtBurst);

        JButton btnCreate = styledButton("Inserir Processo", new Color(37, 99, 235), Color.WHITE);
        btnCreate.addActionListener(e -> actions.onCreateProcess(
                txtPid.getText(), txtName.getText(), (Integer) spnNice.getValue(),
                txtVruntime.getText(), txtBurst.getText()));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 2, 2, 2);
        createCard.add(btnCreate, gbc);

        JPanel searchCard = createCard("2. Buscar Processo em O(log n)");
        GridBagConstraints sgbc = defaultGbc();
        cmbSearchMode = new JComboBox<>(new String[]{"Chave vruntime (O(log n))", "PID do Processo"});
        txtSearchKey = new JTextField();

        addFormRow(searchCard, sgbc, 0, "Buscar por:", cmbSearchMode);
        addFormRow(searchCard, sgbc, 1, "Valor:", txtSearchKey);

        JPanel searchBtns = new JPanel(new GridLayout(1, 2, 6, 0));
        searchBtns.setOpaque(false);
        JButton btnSearch = styledButton("Buscar", new Color(14, 116, 144), Color.WHITE);
        JButton btnClearSearch = styledButton("Limpar", new Color(226, 232, 240), new Color(30, 41, 59));

        btnSearch.addActionListener(e ->
                actions.onSearch(cmbSearchMode.getSelectedIndex() == 0, txtSearchKey.getText()));
        btnClearSearch.addActionListener(e -> actions.onClearHighlight());

        searchBtns.add(btnSearch);
        searchBtns.add(btnClearSearch);

        sgbc.gridx = 0;
        sgbc.gridy = 2;
        sgbc.gridwidth = 2;
        sgbc.insets = new Insets(8, 2, 2, 2);
        searchCard.add(searchBtns, sgbc);

        JPanel execCard = createCard("3. Executar / Finalizar (Duplo-Preto)");
        GridBagConstraints egbc = defaultGbc();

        spnQuantum = new JSpinner(new SpinnerNumberModel(20, 1, 500, 5));
        addFormRow(execCard, egbc, 0, "Quantum CPU (ms):", spnQuantum);

        JButton btnRunQuantum = styledButton("Executar Quantum (Menor vruntime)",
                new Color(5, 150, 105), Color.WHITE);
        btnRunQuantum.addActionListener(e -> actions.onExecuteQuantum((Integer) spnQuantum.getValue()));
        egbc.gridx = 0;
        egbc.gridy = 1;
        egbc.gridwidth = 2;
        egbc.insets = new Insets(6, 2, 4, 2);
        execCard.add(btnRunQuantum, egbc);

        JButton btnTerminateNext = styledButton("Finalizar Próximo (Menor vruntime)",
                new Color(217, 119, 6), Color.WHITE);
        btnTerminateNext.addActionListener(e -> actions.onTerminateNext());
        egbc.gridy = 2;
        execCard.add(btnTerminateNext, egbc);

        cmbRemoveMode = new JComboBox<>(new String[]{"Chave vruntime (ms)", "PID do Processo"});
        txtRemoveKey = new JTextField();
        addFormRow(execCard, egbc, 3, "Remover por:", cmbRemoveMode);
        addFormRow(execCard, egbc, 4, "Valor:", txtRemoveKey);

        JButton btnTerminateKey = styledButton("Finalizar / Remover Chave",
                new Color(220, 38, 38), Color.WHITE);
        btnTerminateKey.addActionListener(e ->
                actions.onTerminateByKey(cmbRemoveMode.getSelectedIndex() == 0, txtRemoveKey.getText()));
        egbc.gridx = 0;
        egbc.gridy = 5;
        egbc.gridwidth = 2;
        egbc.insets = new Insets(8, 2, 2, 2);
        execCard.add(btnTerminateKey, egbc);

        JPanel demoCard = createCard("4. Cenários Prontos e Controle");
        demoCard.setLayout(new GridLayout(4, 1, 0, 6));
        JButton btnDemoCfs = styledButton("Carregar Cenário Linux CFS (8 procs)",
                new Color(51, 65, 85), Color.WHITE);
        JButton btnDemoSeq = styledButton("Inserção Crescente (Rotações)",
                new Color(51, 65, 85), Color.WHITE);
        JButton btnDemoDb = styledButton("Cenário Teste Duplo-Preto",
                new Color(51, 65, 85), Color.WHITE);
        JButton btnReset = styledButton("Limpar Árvore e Histórico",
                new Color(226, 232, 240), new Color(30, 41, 59));

        btnDemoCfs.addActionListener(e -> actions.onLoadLinuxCfs());
        btnDemoSeq.addActionListener(e -> actions.onLoadSequential());
        btnDemoDb.addActionListener(e -> actions.onLoadDoubleBlack());
        btnReset.addActionListener(e -> actions.onReset());

        demoCard.add(btnDemoCfs);
        demoCard.add(btnDemoSeq);
        demoCard.add(btnDemoDb);
        demoCard.add(btnReset);

        add(createCard);
        add(Box.createVerticalStrut(8));
        add(searchCard);
        add(Box.createVerticalStrut(8));
        add(execCard);
        add(Box.createVerticalStrut(8));
        add(demoCard);
        add(Box.createVerticalGlue());
    }

    public void setSuggestedPid(int pid) {
        txtPid.setText(String.valueOf(pid));
    }

    public void populateSelectedProcess(ProcessInfo process) {
        if (process == null) {
            return;
        }
        String keyText = (cmbRemoveMode.getSelectedIndex() == 0)
                ? String.valueOf(process.getVruntime())
                : String.valueOf(process.getPid());
        txtRemoveKey.setText(keyText);

        String searchText = (cmbSearchMode.getSelectedIndex() == 0)
                ? String.valueOf(process.getVruntime())
                : String.valueOf(process.getPid());
        txtSearchKey.setText(searchText);
    }

    private JPanel createCard(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                title,
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12),
                new Color(30, 41, 59)
        );
        panel.setBorder(BorderFactory.createCompoundBorder(border, new EmptyBorder(6, 8, 8, 8)));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height + 300));
        return panel;
    }

    private GridBagConstraints defaultGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 2, 3, 2);
        gbc.weightx = 1.0;
        return gbc;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridwidth = 1;
        gbc.gridy = row;

        gbc.gridx = 0;
        gbc.weightx = 0.42;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lbl.setForeground(new Color(51, 65, 85));
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.58;
        field.setFont(new Font("SansSerif", Font.PLAIN, 12));
        panel.add(field, gbc);
    }

    private JButton styledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(7, 10, 7, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}

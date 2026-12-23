package id.laundry.ui;

import id.laundry.service.LaundryService;
import id.laundry.storage.DatabaseConfig;
import id.laundry.storage.MySqlStorage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;

public class DatabaseSettingsDialog extends JDialog {
    private static final Color PRIMARY = new Color(13, 148, 136);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color BG_LIGHT = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color SUCCESS = new Color(16, 185, 129);
    private static final Color DANGER = new Color(220, 38, 38);

    private final LaundryService service;
    private final Runnable onConfigChanged;

    private JComboBox<String> cmbMode;
    private JTextField txtHost;
    private JTextField txtPort;
    private JTextField txtDbName;
    private JTextField txtUser;
    private JPasswordField txtPass;
    private JLabel lblFeedback;

    public DatabaseSettingsDialog(Frame owner, LaundryService service, Runnable onConfigChanged) {
        super(owner, "Pengaturan Database (Laragon / HeidiSQL)", true);
        this.service = service;
        this.onConfigChanged = onConfigChanged;

        setSize(520, 480);
        setResizable(false);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(BG_LIGHT);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);

        loadCurrentValues();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_DARK);
        header.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        JLabel title = new JLabel("Koneksi Database MySQL / Laragon");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JLabel sub = new JLabel("Default Laragon & HeidiSQL: host 127.0.0.1, port 3306, user root, password kosong");
        sub.setForeground(new Color(148, 163, 184));
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        stack.add(title);
        stack.add(Box.createVerticalStrut(3));
        stack.add(sub);

        header.add(stack, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildForm() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BG_LIGHT);
        wrap.setBorder(new EmptyBorder(16, 20, 8, 20));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                new EmptyBorder(16, 18, 16, 18)
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        cmbMode = new JComboBox<>(new String[]{"MySQL (Laragon / HeidiSQL)", "CSV Lokal (Offline)"});
        txtHost = new JTextField();
        txtPort = new JTextField();
        txtDbName = new JTextField();
        txtUser = new JTextField();
        txtPass = new JPasswordField();

        int r = 0;
        addRow(card, g, r++, "Mode Penyimpanan", cmbMode);
        addRow(card, g, r++, "Host Server", txtHost);
        addRow(card, g, r++, "Port", txtPort);
        addRow(card, g, r++, "Nama Database", txtDbName);
        addRow(card, g, r++, "Username", txtUser);
        addRow(card, g, r++, "Password", txtPass);

        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblFeedback.setForeground(TEXT_MUTED);
        g.gridx = 0; g.gridy = r; g.gridwidth = 2;
        g.insets = new Insets(10, 6, 2, 6);
        card.add(lblFeedback, g);

        JLabel tip = new JLabel("<html><small>Tip: Database &amp; tabel akan dibuat otomatis saat terhubung ke MySQL.</small></html>");
        tip.setForeground(TEXT_MUTED);
        g.gridy = r + 1;
        g.insets = new Insets(2, 6, 2, 6);
        card.add(tip, g);

        cmbMode.addActionListener(e -> toggleFields());

        wrap.add(card, BorderLayout.CENTER);
        return wrap;
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, JComponent field) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.35; g.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(51, 65, 85));
        panel.add(lbl, g);

        g.gridx = 1; g.weightx = 0.65;
        field.setPreferredSize(new Dimension(220, 32));
        panel.add(field, g);
    }

    private JPanel buildActions() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_LIGHT);
        bar.setBorder(new EmptyBorder(8, 20, 16, 20));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JButton btnTest = new JButton("Test Koneksi");
        JButton btnMigrate = new JButton("Migrasi CSV → MySQL");
        left.add(btnTest);
        left.add(btnMigrate);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton btnCancel = new JButton("Tutup");
        JButton btnSave = new JButton("Simpan & Terapkan");
        btnSave.setBackground(PRIMARY);
        btnSave.setForeground(Color.WHITE);
        btnSave.setFont(new Font("Segoe UI", Font.BOLD, 12));
        right.add(btnCancel);
        right.add(btnSave);

        btnTest.addActionListener(e -> onTestConnection());
        btnMigrate.addActionListener(e -> onMigrate());
        btnSave.addActionListener(e -> onSave());
        btnCancel.addActionListener(e -> dispose());

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void loadCurrentValues() {
        DatabaseConfig cfg = service.getDatabaseConfig();
        cmbMode.setSelectedIndex(cfg.isMySqlMode() ? 0 : 1);
        txtHost.setText(cfg.getHost());
        txtPort.setText(String.valueOf(cfg.getPort()));
        txtDbName.setText(cfg.getDatabase());
        txtUser.setText(cfg.getUser());
        txtPass.setText(cfg.getPassword());
        toggleFields();
        setStatus("Status saat ini: " + service.getStorageStatusLabel(),
                service.isUsingMySql() ? SUCCESS : new Color(217, 119, 6));
    }

    private void toggleFields() {
        boolean mysql = cmbMode.getSelectedIndex() == 0;
        txtHost.setEnabled(mysql);
        txtPort.setEnabled(mysql);
        txtDbName.setEnabled(mysql);
        txtUser.setEnabled(mysql);
        txtPass.setEnabled(mysql);
    }

    private DatabaseConfig readConfig() {
        DatabaseConfig cfg = new DatabaseConfig();
        cfg.setMode(cmbMode.getSelectedIndex() == 0 ? "mysql" : "csv");
        cfg.setHost(txtHost.getText());
        try {
            cfg.setPort(Integer.parseInt(txtPort.getText().trim()));
        } catch (NumberFormatException ex) {
            cfg.setPort(3306);
        }
        cfg.setDatabase(txtDbName.getText());
        cfg.setUser(txtUser.getText());
        cfg.setPassword(new String(txtPass.getPassword()));
        return cfg;
    }

    private void setStatus(String msg, Color color) {
        lblFeedback.setText("<html>" + msg + "</html>");
        lblFeedback.setForeground(color);
    }

    private void onTestConnection() {
        DatabaseConfig cfg = readConfig();
        setStatus("Menguji koneksi ke MySQL...", TEXT_MUTED);
        try {
            String res = MySqlStorage.testConnection(cfg);
            setStatus(res, SUCCESS);
        } catch (RuntimeException ex) {
            setStatus(ex.getMessage(), DANGER);
        }
    }

    private void onMigrate() {
        DatabaseConfig cfg = readConfig();
        cfg.setMode("mysql");
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Salin data layanan & transaksi dari folder CSV ke database MySQL '" + cfg.getDatabase() + "'?\n"
                        + "Data di tabel MySQL saat ini akan diperbarui dengan data dari CSV.",
                "Konfirmasi Migrasi CSV → MySQL",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            String res = service.migrateCsvToMySql(cfg);
            setStatus(res, SUCCESS);
            if (onConfigChanged != null) onConfigChanged.run();
            JOptionPane.showMessageDialog(this, res, "Migrasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            setStatus(ex.getMessage(), DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Migrasi Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onSave() {
        DatabaseConfig cfg = readConfig();
        try {
            service.applyDatabaseConfig(cfg);
            if (onConfigChanged != null) onConfigChanged.run();
            JOptionPane.showMessageDialog(
                    this,
                    "Pengaturan tersimpan.\nPenyimpanan aktif: " + service.getStorageLocation(),
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dispose();
        } catch (IOException ex) {
            setStatus(ex.getMessage(), DANGER);
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal menerapkan pengaturan:\n" + ex.getMessage(),
                    "Koneksi Gagal",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}

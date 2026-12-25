package id.laundry.ui;

import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;
import id.laundry.service.LaundryService;
import id.laundry.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    private static final Color PRIMARY = new Color(22, 78, 99);
    private static final Color PRIMARY_DARK = new Color(15, 52, 67);
    private static final Color ACCENT = new Color(13, 148, 136);
    private static final Color BG_LIGHT = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_COL = new Color(218, 224, 232);
    private static final Color DANGER = new Color(185, 28, 28);
    private static final Color TEXT_DARK = new Color(24, 34, 48);
    private static final Color TEXT_MUTED = new Color(95, 108, 125);

    private final LaundryService service;

    // Header
    private JLabel lblClock;

    // Tab 1: Kasir
    private JTextField txtNamaPelanggan;
    private JTextField txtNoHp;
    private JTextField txtCatatan;
    private JComboBox<ServiceItem> cmbLayanan;
    private JTextField txtJumlah;
    private DefaultTableModel cartModel;
    private JTable cartTable;
    private final List<OrderItem> cartItems = new ArrayList<>();
    private JTextField txtDiskon;
    private JTextField txtBayar;
    private JLabel lblSubtotalVal;
    private JLabel lblDiskonVal;
    private JLabel lblTotalVal;
    private JLabel lblKembalianLabel;
    private JLabel lblKembalianVal;

    // Tab 2: Pesanan
    private JTextField txtCariOrder;
    private JComboBox<String> cmbFilterStatus;
    private JComboBox<String> cmbFilterBayar;
    private DefaultTableModel orderModel;
    private JTable orderTable;
    private List<LaundryOrder> displayedOrders = new ArrayList<>();

    // Tab 3: Layanan
    private DefaultTableModel serviceModel;
    private JTable serviceTable;
    private JTextField txtSvcKode;
    private JTextField txtSvcNama;
    private JComboBox<String> cmbSvcKategori;
    private JTextField txtSvcHarga;
    private JTextField txtSvcSatuan;
    private JSpinner spnSvcEstimasi;
    private boolean editingService = false;

    // Tab 4: Laporan
    private JLabel lblRptTodayCount;
    private JLabel lblRptTodayOmzet;
    private JLabel lblRptTotalCount;
    private JLabel lblRptTotalMasuk;
    private JLabel lblRptPiutang;
    private JLabel lblRptAktif;
    private DefaultTableModel reportModel;

    private Timer clockTimer;

    public MainFrame(LaundryService service) {
        this.service = service;
        setTitle("Kasir Laundry - " + LaundryService.STORE_NAME);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1160, 740);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_LIGHT);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabs.setBackground(BG_LIGHT);
        tabs.addTab("  Kasir (Transaksi Baru)  ", buildKasirTab());
        tabs.addTab("  Data Pesanan  ", buildOrdersTab());
        tabs.addTab("  Daftar Layanan  ", buildServicesTab());
        tabs.addTab("  Laporan  ", buildReportTab());
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) refreshOrdersTable();
            if (tabs.getSelectedIndex() == 2) refreshServicesTable();
            if (tabs.getSelectedIndex() == 3) refreshReport();
        });

        add(tabs, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        reloadServiceCombo();
        refreshOrdersTable();
        refreshServicesTable();
        refreshReport();
        updateCartSummary();
        startClock();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel title = new JLabel(LaundryService.STORE_NAME);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));

        JLabel sub = new JLabel(LaundryService.STORE_ADDRESS + "  |  " + LaundryService.STORE_PHONE);
        sub.setForeground(new Color(207, 232, 240));
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));

        left.add(title);
        left.add(Box.createVerticalStrut(2));
        left.add(sub);

        lblClock = new JLabel(LocalDateTime.now().format(FormatUtil.DATE_TIME_FMT));
        lblClock.setForeground(Color.WHITE);
        lblClock.setFont(new Font("SansSerif", Font.BOLD, 14));

        header.add(left, BorderLayout.WEST);
        header.add(lblClock, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PRIMARY_DARK);
        footer.setBorder(new EmptyBorder(6, 16, 6, 16));
        JLabel pathLbl = new JLabel("Data tersimpan otomatis di: " + service.getBaseDir().resolve("data").toAbsolutePath());
        pathLbl.setForeground(new Color(195, 214, 224));
        pathLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(pathLbl, BorderLayout.WEST);
        return footer;
    }

    private void startClock() {
        clockTimer = new Timer(15000, e -> lblClock.setText(LocalDateTime.now().format(FormatUtil.DATE_TIME_FMT)));
        clockTimer.start();
    }

    @Override
    public void dispose() {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        super.dispose();
    }

    // ==================== TAB 1: KASIR ====================
    private JPanel buildKasirTab() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG_LIGHT);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Left side: Customer info + Add item + Cart table
        JPanel leftPanel = new JPanel(new BorderLayout(10, 10));
        leftPanel.setOpaque(false);

        // Customer form card
        JPanel custPanel = createCard("Data Pelanggan");
        custPanel.setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 6, 5, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        txtNamaPelanggan = new JTextField();
        txtNoHp = new JTextField();
        txtCatatan = new JTextField();

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        custPanel.add(new JLabel("Nama Pelanggan *"), gc);
        gc.gridx = 1; gc.weightx = 1.0;
        custPanel.add(txtNamaPelanggan, gc);

        gc.gridx = 2; gc.weightx = 0;
        custPanel.add(new JLabel("No. HP / WA"), gc);
        gc.gridx = 3; gc.weightx = 0.7;
        custPanel.add(txtNoHp, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0;
        custPanel.add(new JLabel("Catatan"), gc);
        gc.gridx = 1; gc.gridwidth = 3; gc.weightx = 1.0;
        custPanel.add(txtCatatan, gc);
        gc.gridwidth = 1;

        // Add item card
        JPanel addPanel = createCard("Tambah Layanan ke Keranjang");
        addPanel.setLayout(new GridBagLayout());
        GridBagConstraints ga = new GridBagConstraints();
        ga.insets = new Insets(5, 6, 5, 6);
        ga.fill = GridBagConstraints.HORIZONTAL;

        cmbLayanan = new JComboBox<>();
        txtJumlah = new JTextField("1", 7);
        JButton btnTambah = createStyledButton("+ Tambah", ACCENT, Color.WHITE);
        btnTambah.addActionListener(e -> onAddCartItem());
        txtJumlah.addActionListener(e -> onAddCartItem());

        ga.gridx = 0; ga.weightx = 0;
        addPanel.add(new JLabel("Layanan"), ga);
        ga.gridx = 1; ga.weightx = 1.0;
        addPanel.add(cmbLayanan, ga);
        ga.gridx = 2; ga.weightx = 0;
        addPanel.add(new JLabel("Jumlah"), ga);
        ga.gridx = 3; ga.weightx = 0.2;
        addPanel.add(txtJumlah, ga);
        ga.gridx = 4; ga.weightx = 0;
        addPanel.add(btnTambah, ga);

        JPanel topForms = new JPanel(new BorderLayout(0, 10));
        topForms.setOpaque(false);
        topForms.add(custPanel, BorderLayout.NORTH);
        topForms.add(addPanel, BorderLayout.CENTER);

        // Cart table card
        JPanel cartCard = createCard("Keranjang Pesanan");
        cartCard.setLayout(new BorderLayout(6, 6));
        cartModel = new DefaultTableModel(new String[]{"Kode", "Layanan", "Harga Satuan", "Jumlah", "Satuan", "Subtotal"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cartTable = new JTable(cartModel);
        styleTable(cartTable);
        setRightAlign(cartTable, 2, 3, 5);

        JScrollPane cartScroll = new JScrollPane(cartTable);
        cartScroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));
        cartCard.add(cartScroll, BorderLayout.CENTER);

        JPanel cartBtnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        cartBtnBar.setOpaque(false);
        JButton btnHapusItem = createStyledButton("Hapus Item Terpilih", DANGER, Color.WHITE);
        btnHapusItem.addActionListener(e -> onRemoveCartItem());
        cartBtnBar.add(btnHapusItem);
        cartCard.add(cartBtnBar, BorderLayout.SOUTH);

        leftPanel.add(topForms, BorderLayout.NORTH);
        leftPanel.add(cartCard, BorderLayout.CENTER);

        // Right side: Payment summary card
        JPanel payCard = createCard("Ringkasan Pembayaran");
        payCard.setPreferredSize(new Dimension(320, 0));
        payCard.setLayout(new BorderLayout(10, 10));

        JPanel payFields = new JPanel(new GridBagLayout());
        payFields.setOpaque(false);
        GridBagConstraints gp = new GridBagConstraints();
        gp.insets = new Insets(6, 4, 6, 4);
        gp.fill = GridBagConstraints.HORIZONTAL;
        gp.anchor = GridBagConstraints.WEST;

        lblSubtotalVal = makeValueLabel("Rp 0", 15, Font.BOLD, TEXT_DARK);
        lblDiskonVal = makeValueLabel("Rp 0", 14, Font.PLAIN, TEXT_MUTED);
        lblTotalVal = makeValueLabel("Rp 0", 22, Font.BOLD, PRIMARY);
        lblKembalianLabel = new JLabel("Kembalian");
        lblKembalianLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblKembalianVal = makeValueLabel("Rp 0", 16, Font.BOLD, ACCENT);

        txtDiskon = new JTextField("0");
        txtDiskon.setHorizontalAlignment(JTextField.RIGHT);
        txtBayar = new JTextField("0");
        txtBayar.setHorizontalAlignment(JTextField.RIGHT);
        txtBayar.setFont(new Font("SansSerif", Font.BOLD, 15));

        DocumentListener recalcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateCartSummary(); }
            @Override public void removeUpdate(DocumentEvent e) { updateCartSummary(); }
            @Override public void changedUpdate(DocumentEvent e) { updateCartSummary(); }
        };
        txtDiskon.getDocument().addDocumentListener(recalcListener);
        txtBayar.getDocument().addDocumentListener(recalcListener);

        int r = 0;
        gp.gridx = 0; gp.gridy = r; gp.weightx = 0.4;
        payFields.add(new JLabel("Subtotal"), gp);
        gp.gridx = 1; gp.weightx = 0.6;
        payFields.add(lblSubtotalVal, gp);

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(new JLabel("Diskon (%)"), gp);
        gp.gridx = 1;
        payFields.add(txtDiskon, gp);

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(new JLabel("Potongan"), gp);
        gp.gridx = 1;
        payFields.add(lblDiskonVal, gp);

        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        payFields.add(new JSeparator(), gp);
        gp.gridwidth = 1;

        r++;
        gp.gridx = 0; gp.gridy = r;
        JLabel totLbl = new JLabel("TOTAL");
        totLbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        payFields.add(totLbl, gp);
        gp.gridx = 1;
        payFields.add(lblTotalVal, gp);

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(new JLabel("Bayar (Rp)"), gp);
        gp.gridx = 1;
        payFields.add(txtBayar, gp);

        // Quick cash buttons
        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        JPanel quickCash = new JPanel(new GridLayout(1, 3, 6, 0));
        quickCash.setOpaque(false);
        JButton btnUangPas = new JButton("Uang Pas");
        JButton btn50k = new JButton("50.000");
        JButton btn100k = new JButton("100.000");
        btnUangPas.addActionListener(e -> txtBayar.setText(String.valueOf(computeCurrentTotal())));
        btn50k.addActionListener(e -> txtBayar.setText("50000"));
        btn100k.addActionListener(e -> txtBayar.setText("100000"));
        quickCash.add(btnUangPas);
        quickCash.add(btn50k);
        quickCash.add(btn100k);
        payFields.add(quickCash, gp);
        gp.gridwidth = 1;

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(lblKembalianLabel, gp);
        gp.gridx = 1;
        payFields.add(lblKembalianVal, gp);

        JLabel hint = new JLabel("<html><small>Catatan: jika bayar kurang dari total,<br>status otomatis tercatat <b>Belum Lunas</b> (bisa DP/bayar nanti).</small></html>");
        hint.setForeground(TEXT_MUTED);
        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        gp.insets = new Insets(12, 4, 4, 4);
        payFields.add(hint, gp);

        JPanel actionStack = new JPanel(new GridLayout(2, 1, 0, 8));
        actionStack.setOpaque(false);
        JButton btnSimpan = createStyledButton("SIMPAN & LIHAT STRUK", PRIMARY, Color.WHITE);
        btnSimpan.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnSimpan.setPreferredSize(new Dimension(0, 44));
        btnSimpan.addActionListener(e -> onSaveOrder());

        JButton btnReset = new JButton("Bersihkan Form");
        btnReset.setPreferredSize(new Dimension(0, 34));
        btnReset.addActionListener(e -> resetKasirForm());

        actionStack.add(btnSimpan);
        actionStack.add(btnReset);

        payCard.add(payFields, BorderLayout.NORTH);
        payCard.add(actionStack, BorderLayout.SOUTH);

        root.add(leftPanel, BorderLayout.CENTER);
        root.add(payCard, BorderLayout.EAST);
        return root;
    }

    private void onAddCartItem() {
        ServiceItem svc = (ServiceItem) cmbLayanan.getSelectedItem();
        if (svc == null) {
            showWarn("Belum ada layanan tersedia. Tambahkan di tab Daftar Layanan.");
            return;
        }
        double qty;
        try {
            qty = FormatUtil.parseDecimal(txtJumlah.getText());
        } catch (IllegalArgumentException ex) {
            showWarn(ex.getMessage());
            return;
        }
        if (qty <= 0) {
            showWarn("Jumlah harus lebih besar dari 0.");
            return;
        }

        // Merge if same service code already in cart
        OrderItem existing = null;
        for (OrderItem it : cartItems) {
            if (it.getServiceKode().equalsIgnoreCase(svc.getKode())) {
                existing = it;
                break;
            }
        }
        if (existing != null) {
            existing.setJumlah(existing.getJumlah() + qty);
        } else {
            cartItems.add(new OrderItem(svc.getKode(), svc.getNama(), svc.getHarga(), qty, svc.getSatuan()));
        }
        txtJumlah.setText("1");
        refreshCartTable();
        updateCartSummary();
    }

    private void onRemoveCartItem() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            showWarn("Pilih item di keranjang yang ingin dihapus.");
            return;
        }
        cartItems.remove(row);
        refreshCartTable();
        updateCartSummary();
    }

    private void refreshCartTable() {
        cartModel.setRowCount(0);
        for (OrderItem it : cartItems) {
            cartModel.addRow(new Object[]{
                    it.getServiceKode(),
                    it.getServiceNama(),
                    FormatUtil.formatRupiah(it.getHargaSatuan()),
                    FormatUtil.formatQty(it.getJumlah()),
                    it.getSatuan(),
                    FormatUtil.formatRupiah(it.getSubtotal())
            });
        }
    }

    private long computeCurrentSubtotal() {
        long sum = 0L;
        for (OrderItem it : cartItems) sum += it.getSubtotal();
        return sum;
    }

    private double parseDiscountSafe() {
        String raw = txtDiskon.getText().trim();
        if (raw.isEmpty()) return 0.0;
        try {
            double v = FormatUtil.parseDecimal(raw);
            return Math.max(0.0, Math.min(100.0, v));
        } catch (IllegalArgumentException e) {
            return 0.0;
        }
    }

    private long parsePaySafe() {
        try {
            return Math.max(0L, FormatUtil.parseRupiah(txtBayar.getText()));
        } catch (IllegalArgumentException e) {
            return 0L;
        }
    }

    private long computeCurrentTotal() {
        long sub = computeCurrentSubtotal();
        double disc = parseDiscountSafe();
        long discNom = Math.round(sub * (disc / 100.0));
        return Math.max(0L, sub - discNom);
    }

    private void updateCartSummary() {
        long sub = computeCurrentSubtotal();
        double disc = parseDiscountSafe();
        long discNom = Math.round(sub * (disc / 100.0));
        long total = Math.max(0L, sub - discNom);
        long bayar = parsePaySafe();

        lblSubtotalVal.setText(FormatUtil.formatRupiah(sub));
        lblDiskonVal.setText("-" + FormatUtil.formatRupiah(discNom));
        lblTotalVal.setText(FormatUtil.formatRupiah(total));

        if (bayar >= total) {
            lblKembalianLabel.setText("Kembalian");
            lblKembalianVal.setForeground(ACCENT);
            lblKembalianVal.setText(FormatUtil.formatRupiah(bayar - total));
        } else {
            lblKembalianLabel.setText("Sisa Tagihan");
            lblKembalianVal.setForeground(DANGER);
            lblKembalianVal.setText(FormatUtil.formatRupiah(total - bayar));
        }
    }

    private void onSaveOrder() {
        String nama = txtNamaPelanggan.getText().trim();
        String hp = txtNoHp.getText().trim();
        String catatan = txtCatatan.getText().trim();
        if (nama.isEmpty()) {
            showWarn("Nama pelanggan wajib diisi.");
            txtNamaPelanggan.requestFocus();
            return;
        }
        if (cartItems.isEmpty()) {
            showWarn("Keranjang layanan masih kosong.");
            return;
        }
        double diskon;
        try {
            String rawDisc = txtDiskon.getText().trim();
            diskon = rawDisc.isEmpty() ? 0.0 : FormatUtil.parseDecimal(rawDisc);
        } catch (IllegalArgumentException ex) {
            showWarn("Diskon tidak valid: " + ex.getMessage());
            return;
        }
        long bayar;
        try {
            bayar = FormatUtil.parseRupiah(txtBayar.getText());
        } catch (IllegalArgumentException ex) {
            showWarn("Nominal bayar tidak valid: " + ex.getMessage());
            return;
        }

        try {
            LaundryOrder order = service.createOrder(nama, hp, cartItems, diskon, bayar, catatan);
            resetKasirForm();
            refreshOrdersTable();
            refreshReport();
            new ReceiptDialog(this, service, order).setVisible(true);
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal menyimpan transaksi: " + ex.getMessage());
        }
    }

    private void resetKasirForm() {
        txtNamaPelanggan.setText("");
        txtNoHp.setText("");
        txtCatatan.setText("");
        txtJumlah.setText("1");
        txtDiskon.setText("0");
        txtBayar.setText("0");
        cartItems.clear();
        refreshCartTable();
        updateCartSummary();
        txtNamaPelanggan.requestFocus();
    }

    // ==================== TAB 2: DATA PESANAN ====================
    private JPanel buildOrdersTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BG_LIGHT);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Filter bar
        JPanel filterCard = createCard("Pencarian & Filter Pesanan");
        filterCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        txtCariOrder = new JTextField(24);
        txtCariOrder.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshOrdersTable(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshOrdersTable(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshOrdersTable(); }
        });

        cmbFilterStatus = new JComboBox<>();
        cmbFilterStatus.addItem("Semua Status");
        for (OrderStatus s : OrderStatus.values()) cmbFilterStatus.addItem(s.getLabel());
        cmbFilterStatus.addActionListener(e -> refreshOrdersTable());

        cmbFilterBayar = new JComboBox<>();
        cmbFilterBayar.addItem("Semua Pembayaran");
        for (PaymentStatus p : PaymentStatus.values()) cmbFilterBayar.addItem(p.getLabel());
        cmbFilterBayar.addActionListener(e -> refreshOrdersTable());

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> refreshOrdersTable());

        filterCard.add(new JLabel("Cari (Nota / Nama / HP):"));
        filterCard.add(txtCariOrder);
        filterCard.add(new JLabel("Status:"));
        filterCard.add(cmbFilterStatus);
        filterCard.add(new JLabel("Bayar:"));
        filterCard.add(cmbFilterBayar);
        filterCard.add(btnRefresh);

        // Table
        orderModel = new DefaultTableModel(new String[]{
                "No. Nota", "Tanggal Masuk", "Est. Selesai", "Pelanggan", "No. HP",
                "Total", "Bayar", "Status Bayar", "Status Pesanan"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        orderTable = new JTable(orderModel);
        styleTable(orderTable);
        setRightAlign(orderTable, 5, 6);
        orderTable.getColumnModel().getColumn(7).setCellRenderer(new BadgeRenderer());
        orderTable.getColumnModel().getColumn(8).setCellRenderer(new BadgeRenderer());

        JScrollPane scroll = new JScrollPane(orderTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));

        // Action bar
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        actions.setOpaque(false);

        JButton btnStatus = createStyledButton("Ubah Status Pesanan", PRIMARY, Color.WHITE);
        JButton btnPay = createStyledButton("Input / Lunasi Bayar", ACCENT, Color.WHITE);
        JButton btnReceipt = new JButton("Lihat Struk");
        JButton btnDelete = createStyledButton("Hapus Pesanan", DANGER, Color.WHITE);

        btnStatus.addActionListener(e -> onUpdateOrderStatus());
        btnPay.addActionListener(e -> onUpdateOrderPayment());
        btnReceipt.addActionListener(e -> onShowSelectedReceipt());
        btnDelete.addActionListener(e -> onDeleteSelectedOrder());

        actions.add(btnStatus);
        actions.add(btnPay);
        actions.add(btnReceipt);
        actions.add(btnDelete);

        root.add(filterCard, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private void refreshOrdersTable() {
        String kw = txtCariOrder == null ? "" : txtCariOrder.getText();
        OrderStatus st = null;
        if (cmbFilterStatus != null && cmbFilterStatus.getSelectedIndex() > 0) {
            st = OrderStatus.fromString((String) cmbFilterStatus.getSelectedItem());
        }
        PaymentStatus ps = null;
        if (cmbFilterBayar != null && cmbFilterBayar.getSelectedIndex() > 0) {
            ps = PaymentStatus.fromString((String) cmbFilterBayar.getSelectedItem());
        }

        displayedOrders = service.searchOrders(kw, st, ps);
        orderModel.setRowCount(0);
        for (LaundryOrder o : displayedOrders) {
            orderModel.addRow(new Object[]{
                    o.getIdNota(),
                    o.getTanggalMasuk().format(FormatUtil.DATE_TIME_FMT),
                    o.getTanggalSelesai().format(FormatUtil.DATE_TIME_FMT),
                    o.getNamaPelanggan(),
                    o.getNoHp(),
                    FormatUtil.formatRupiah(o.getTotal()),
                    FormatUtil.formatRupiah(o.getBayar()),
                    o.getStatusBayar().getLabel(),
                    o.getStatusPesanan().getLabel()
            });
        }
    }

    private LaundryOrder getSelectedOrder() {
        int row = orderTable.getSelectedRow();
        if (row < 0 || row >= displayedOrders.size()) {
            showWarn("Pilih salah satu pesanan terlebih dahulu.");
            return null;
        }
        return displayedOrders.get(row);
    }

    private void onUpdateOrderStatus() {
        LaundryOrder order = getSelectedOrder();
        if (order == null) return;
        OrderStatus chosen = (OrderStatus) JOptionPane.showInputDialog(
                this,
                "Pilih status baru untuk " + order.getIdNota() + " (" + order.getNamaPelanggan() + "):",
                "Ubah Status Pesanan",
                JOptionPane.PLAIN_MESSAGE,
                null,
                OrderStatus.values(),
                order.getStatusPesanan()
        );
        if (chosen == null) return;
        try {
            service.updateOrderStatus(order.getIdNota(), chosen);
            refreshOrdersTable();
            refreshReport();
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal memperbarui status: " + ex.getMessage());
        }
    }

    private void onUpdateOrderPayment() {
        LaundryOrder order = getSelectedOrder();
        if (order == null) return;
        String prompt = String.format(
                "Nota: %s (%s)\nTotal: %s\nSudah dibayar: %s\nSisa tagihan: %s\n\nMasukkan TOTAL nominal bayar:",
                order.getIdNota(), order.getNamaPelanggan(),
                FormatUtil.formatRupiah(order.getTotal()),
                FormatUtil.formatRupiah(order.getBayar()),
                FormatUtil.formatRupiah(order.getSisaTagihan())
        );
        String input = JOptionPane.showInputDialog(this, prompt, String.valueOf(order.getTotal()));
        if (input == null) return;
        try {
            long bayar = FormatUtil.parseRupiah(input);
            service.updateOrderPayment(order.getIdNota(), bayar);
            refreshOrdersTable();
            refreshReport();
            JOptionPane.showMessageDialog(
                    this,
                    "Pembayaran diperbarui.\nStatus: " + order.getStatusBayar().getLabel()
                            + (order.getStatusBayar() == PaymentStatus.LUNAS
                            ? "\nKembalian: " + FormatUtil.formatRupiah(order.getKembalian())
                            : "\nSisa Tagihan: " + FormatUtil.formatRupiah(order.getSisaTagihan())),
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal memperbarui pembayaran: " + ex.getMessage());
        }
    }

    private void onShowSelectedReceipt() {
        LaundryOrder order = getSelectedOrder();
        if (order == null) return;
        new ReceiptDialog(this, service, order).setVisible(true);
    }

    private void onDeleteSelectedOrder() {
        LaundryOrder order = getSelectedOrder();
        if (order == null) return;
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin menghapus pesanan " + order.getIdNota() + " (" + order.getNamaPelanggan() + ")?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            service.deleteOrder(order.getIdNota());
            refreshOrdersTable();
            refreshReport();
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal menghapus pesanan: " + ex.getMessage());
        }
    }

    // ==================== TAB 3: DAFTAR LAYANAN ====================
    private JPanel buildServicesTab() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG_LIGHT);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Left table
        serviceModel = new DefaultTableModel(new String[]{"Kode", "Nama Layanan", "Kategori", "Harga", "Satuan", "Estimasi (Hari)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        serviceTable = new JTable(serviceModel);
        styleTable(serviceTable);
        setRightAlign(serviceTable, 3, 5);
        serviceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillServiceFormFromSelection();
            }
        });

        JScrollPane scroll = new JScrollPane(serviceTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));

        // Right form
        JPanel formCard = createCard("Form Layanan");
        formCard.setPreferredSize(new Dimension(320, 0));
        formCard.setLayout(new BorderLayout(8, 8));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 6, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        txtSvcKode = new JTextField();
        txtSvcNama = new JTextField();
        cmbSvcKategori = new JComboBox<>(new String[]{"Kiloan", "Satuan"});
        txtSvcHarga = new JTextField();
        txtSvcSatuan = new JTextField("kg");
        spnSvcEstimasi = new JSpinner(new SpinnerNumberModel(2, 0, 30, 1));

        int r = 0;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; fields.add(new JLabel("Kode *"), g);
        g.gridx = 1; g.weightx = 0.65; fields.add(txtSvcKode, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(new JLabel("Nama *"), g);
        g.gridx = 1; fields.add(txtSvcNama, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(new JLabel("Kategori"), g);
        g.gridx = 1; fields.add(cmbSvcKategori, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(new JLabel("Harga (Rp) *"), g);
        g.gridx = 1; fields.add(txtSvcHarga, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(new JLabel("Satuan *"), g);
        g.gridx = 1; fields.add(txtSvcSatuan, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(new JLabel("Estimasi (Hari)"), g);
        g.gridx = 1; fields.add(spnSvcEstimasi, g);

        JPanel btns = new JPanel(new GridLayout(3, 1, 0, 6));
        btns.setOpaque(false);
        JButton btnSaveSvc = createStyledButton("Simpan Layanan", PRIMARY, Color.WHITE);
        JButton btnDelSvc = createStyledButton("Hapus Layanan", DANGER, Color.WHITE);
        JButton btnNewSvc = new JButton("Form Baru (Reset)");

        btnSaveSvc.addActionListener(e -> onSaveService());
        btnDelSvc.addActionListener(e -> onDeleteService());
        btnNewSvc.addActionListener(e -> resetServiceForm());

        btns.add(btnSaveSvc);
        btns.add(btnDelSvc);
        btns.add(btnNewSvc);

        formCard.add(fields, BorderLayout.NORTH);
        formCard.add(btns, BorderLayout.SOUTH);

        root.add(scroll, BorderLayout.CENTER);
        root.add(formCard, BorderLayout.EAST);
        return root;
    }

    private void reloadServiceCombo() {
        Object prev = cmbLayanan.getSelectedItem();
        String prevKode = prev instanceof ServiceItem ? ((ServiceItem) prev).getKode() : null;
        cmbLayanan.removeAllItems();
        for (ServiceItem s : service.getServices()) {
            cmbLayanan.addItem(s);
            if (prevKode != null && s.getKode().equals(prevKode)) {
                cmbLayanan.setSelectedItem(s);
            }
        }
    }

    private void refreshServicesTable() {
        serviceModel.setRowCount(0);
        for (ServiceItem s : service.getServices()) {
            serviceModel.addRow(new Object[]{
                    s.getKode(),
                    s.getNama(),
                    s.getKategori(),
                    FormatUtil.formatRupiah(s.getHarga()),
                    s.getSatuan(),
                    s.getEstimasiHari()
            });
        }
        reloadServiceCombo();
    }

    private void fillServiceFormFromSelection() {
        int row = serviceTable.getSelectedRow();
        if (row < 0) return;
        String kode = (String) serviceModel.getValueAt(row, 0);
        service.findServiceByCode(kode).ifPresent(s -> {
            editingService = true;
            txtSvcKode.setText(s.getKode());
            txtSvcKode.setEditable(false);
            txtSvcNama.setText(s.getNama());
            cmbSvcKategori.setSelectedItem(s.getKategori());
            txtSvcHarga.setText(String.valueOf(s.getHarga()));
            txtSvcSatuan.setText(s.getSatuan());
            spnSvcEstimasi.setValue(s.getEstimasiHari());
        });
    }

    private void onSaveService() {
        try {
            String kode = txtSvcKode.getText().trim();
            String nama = txtSvcNama.getText().trim();
            String kategori = (String) cmbSvcKategori.getSelectedItem();
            long harga = FormatUtil.parseRupiah(txtSvcHarga.getText());
            String satuan = txtSvcSatuan.getText().trim();
            int est = (Integer) spnSvcEstimasi.getValue();

            if (editingService) {
                service.updateService(kode, nama, kategori, harga, satuan, est);
            } else {
                service.addService(kode, nama, kategori, harga, satuan, est);
            }
            refreshServicesTable();
            resetServiceForm();
            JOptionPane.showMessageDialog(this, "Layanan berhasil disimpan.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal menyimpan layanan: " + ex.getMessage());
        }
    }

    private void onDeleteService() {
        int row = serviceTable.getSelectedRow();
        if (row < 0) {
            showWarn("Pilih layanan yang ingin dihapus.");
            return;
        }
        String kode = (String) serviceModel.getValueAt(row, 0);
        String nama = (String) serviceModel.getValueAt(row, 1);
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Hapus layanan " + kode + " - " + nama + "?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            service.deleteService(kode);
            refreshServicesTable();
            resetServiceForm();
        } catch (IllegalArgumentException | IOException ex) {
            showError("Gagal menghapus layanan: " + ex.getMessage());
        }
    }

    private void resetServiceForm() {
        editingService = false;
        txtSvcKode.setEditable(true);
        txtSvcKode.setText("");
        txtSvcNama.setText("");
        cmbSvcKategori.setSelectedIndex(0);
        txtSvcHarga.setText("");
        txtSvcSatuan.setText("kg");
        spnSvcEstimasi.setValue(2);
        serviceTable.clearSelection();
    }

    // ==================== TAB 4: LAPORAN ====================
    private JPanel buildReportTab() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG_LIGHT);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
        cards.setOpaque(false);

        lblRptTodayCount = makeMetricLabel();
        lblRptTodayOmzet = makeMetricLabel();
        lblRptTotalCount = makeMetricLabel();
        lblRptTotalMasuk = makeMetricLabel();
        lblRptPiutang = makeMetricLabel();
        lblRptAktif = makeMetricLabel();

        cards.add(createMetricCard("Transaksi Hari Ini", lblRptTodayCount, PRIMARY));
        cards.add(createMetricCard("Uang Masuk Hari Ini", lblRptTodayOmzet, ACCENT));
        cards.add(createMetricCard("Total Transaksi", lblRptTotalCount, new Color(55, 65, 81)));
        cards.add(createMetricCard("Total Uang Masuk", lblRptTotalMasuk, ACCENT));
        cards.add(createMetricCard("Total Piutang (Belum Lunas)", lblRptPiutang, DANGER));
        cards.add(createMetricCard("Pesanan Aktif (Proses)", lblRptAktif, new Color(180, 83, 9)));

        JPanel tblCard = createCard("Rekap Pendapatan Harian");
        tblCard.setLayout(new BorderLayout(6, 6));
        reportModel = new DefaultTableModel(new String[]{"Tanggal", "Jumlah Transaksi", "Uang Masuk", "Piutang"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable rptTable = new JTable(reportModel);
        styleTable(rptTable);
        setRightAlign(rptTable, 1, 2, 3);
        tblCard.add(new JScrollPane(rptTable), BorderLayout.CENTER);

        JButton btnRefresh = new JButton("Refresh Laporan");
        btnRefresh.addActionListener(e -> refreshReport());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        bottom.add(btnRefresh);

        root.add(cards, BorderLayout.NORTH);
        root.add(tblCard, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    private void refreshReport() {
        LaundryService.ReportSummary s = service.buildReportSummary();
        lblRptTodayCount.setText(s.todayCount + " Nota");
        lblRptTodayOmzet.setText(FormatUtil.formatRupiah(s.todayOmzet));
        lblRptTotalCount.setText(s.totalCount + " Nota");
        lblRptTotalMasuk.setText(FormatUtil.formatRupiah(s.totalUangMasuk));
        lblRptPiutang.setText(FormatUtil.formatRupiah(s.totalPiutang));
        lblRptAktif.setText(s.aktifCount + " Pesanan");

        reportModel.setRowCount(0);
        for (LaundryService.DailyRow d : s.dailyRows) {
            reportModel.addRow(new Object[]{
                    d.tanggal.format(FormatUtil.DATE_FMT),
                    d.jumlahTransaksi,
                    FormatUtil.formatRupiah(d.omzetLunas),
                    FormatUtil.formatRupiah(d.piutang)
            });
        }
    }

    // ==================== HELPERS ====================
    private JPanel createCard(String title) {
        JPanel p = new JPanel();
        p.setBackground(CARD_BG);
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER_COL),
                " " + title + " "
        );
        tb.setTitleFont(new Font("SansSerif", Font.BOLD, 12));
        tb.setTitleColor(PRIMARY);
        p.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(8, 10, 8, 10)));
        return p;
    }

    private JPanel createMetricCard(String label, JLabel valueLabel, Color accentColor) {
        JPanel p = new JPanel(new BorderLayout(4, 6));
        p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_COL),
                        new EmptyBorder(14, 16, 14, 16)
                )
        ));
        JLabel lbl = new JLabel(label);
        lbl.setForeground(TEXT_MUTED);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        valueLabel.setForeground(accentColor);
        p.add(lbl, BorderLayout.NORTH);
        p.add(valueLabel, BorderLayout.CENTER);
        return p;
    }

    private JLabel makeMetricLabel() {
        JLabel l = new JLabel("0");
        l.setFont(new Font("SansSerif", Font.BOLD, 22));
        return l;
    }

    private JLabel makeValueLabel(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text, SwingConstants.RIGHT);
        l.setFont(new Font("SansSerif", style, size));
        l.setForeground(color);
        return l;
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        return b;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(235, 241, 245));
        table.getTableHeader().setForeground(TEXT_DARK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(230, 234, 240));
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
    }

    private void setRightAlign(JTable table, int... cols) {
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c : cols) {
            table.getColumnModel().getColumn(c).setCellRenderer(right);
        }
    }

    private void showWarn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static class BadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            if (!isSelected) {
                String val = value == null ? "" : value.toString();
                if ("Lunas".equalsIgnoreCase(val) || "Selesai".equalsIgnoreCase(val) || "Diambil".equalsIgnoreCase(val)) {
                    c.setForeground(new Color(15, 118, 110));
                    c.setBackground(new Color(236, 253, 245));
                } else if ("Belum Lunas".equalsIgnoreCase(val)) {
                    c.setForeground(new Color(185, 28, 28));
                    c.setBackground(new Color(254, 242, 242));
                } else {
                    c.setForeground(new Color(146, 64, 14));
                    c.setBackground(new Color(255, 251, 235));
                }
            }
            return c;
        }
    }
}

package id.laundry.ui;

import com.formdev.flatlaf.FlatClientProperties;
import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;
import id.laundry.service.LaundryService;
import id.laundry.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    // Modern Slate + Teal Design Tokens
    private static final Color SIDEBAR_BG = new Color(15, 23, 42);
    private static final Color SIDEBAR_HOVER = new Color(30, 41, 59);
    private static final Color SIDEBAR_ACTIVE = new Color(13, 148, 136);
    private static final Color SIDEBAR_TEXT = new Color(203, 213, 225);
    private static final Color SIDEBAR_MUTED = new Color(100, 116, 139);

    private static final Color PRIMARY = new Color(13, 148, 136);
    private static final Color PRIMARY_DARK = new Color(15, 118, 110);
    private static final Color INDIGO = new Color(79, 70, 229);
    private static final Color BG_CANVAS = new Color(241, 245, 249);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_COL = new Color(226, 232, 240);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_SUB = new Color(71, 85, 105);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color SUCCESS = new Color(16, 185, 129);
    private static final Color WARNING = new Color(217, 119, 6);
    private static final Color DANGER = new Color(220, 38, 38);
    private static final Color ROW_ALT = new Color(248, 250, 252);

    private static final String FONT_NAME = "Segoe UI";

    private static final String CARD_KASIR = "kasir";
    private static final String CARD_ORDERS = "orders";
    private static final String CARD_SERVICES = "services";
    private static final String CARD_REPORT = "report";

    private final LaundryService service;

    // Navigation & Header
    private final CardLayout contentLayout = new CardLayout();
    private JPanel contentPanel;
    private final List<NavButton> navButtons = new ArrayList<>();
    private JLabel lblPageTitle;
    private JLabel lblPageSubtitle;
    private JLabel lblClock;
    private JButton btnDbBadge;
    private JLabel lblFooterLocation;
    private JLabel lblSidebarDbStatus;
    private JPanel noticeBanner;
    private JLabel lblNoticeText;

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
        setTitle("Kasir Laundry — " + LaundryService.STORE_NAME);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1260, 780);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_CANVAS);
        setLayout(new BorderLayout());

        // Left Sidebar
        add(buildSidebar(), BorderLayout.WEST);

        // Main Area (Top bar + Notice + Card Content + Footer)
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(BG_CANVAS);

        JPanel topStack = new JPanel(new BorderLayout());
        topStack.setOpaque(false);
        topStack.add(buildTopBar(), BorderLayout.NORTH);
        topStack.add(buildNoticeBanner(), BorderLayout.SOUTH);

        contentPanel = new JPanel(contentLayout);
        contentPanel.setBackground(BG_CANVAS);
        contentPanel.add(buildKasirTab(), CARD_KASIR);
        contentPanel.add(buildOrdersTab(), CARD_ORDERS);
        contentPanel.add(buildServicesTab(), CARD_SERVICES);
        contentPanel.add(buildReportTab(), CARD_REPORT);

        mainArea.add(topStack, BorderLayout.NORTH);
        mainArea.add(contentPanel, BorderLayout.CENTER);
        mainArea.add(buildFooter(), BorderLayout.SOUTH);

        add(mainArea, BorderLayout.CENTER);

        // Initial data
        reloadServiceCombo();
        refreshOrdersTable();
        refreshServicesTable();
        refreshReport();
        updateCartSummary();
        refreshStorageIndicators();
        navigateTo(CARD_KASIR, "Kasir (Transaksi Baru)", "Input transaksi pelanggan, pilih layanan, dan cetak struk");
        startClock();
    }

    // ==================== SIDEBAR & TOPBAR ====================
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBorder(new EmptyBorder(20, 14, 18, 14));

        // Brand
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(4, 6, 22, 6));

        JPanel logoBadge = new RoundedPanel(12, PRIMARY, null);
        logoBadge.setPreferredSize(new Dimension(42, 42));
        logoBadge.setLayout(new GridBagLayout());
        JLabel logoTxt = new JLabel("BW");
        logoTxt.setForeground(Color.WHITE);
        logoTxt.setFont(new Font(FONT_NAME, Font.BOLD, 16));
        logoBadge.add(logoTxt);

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);
        JLabel appName = new JLabel("BERSIH WANGI");
        appName.setForeground(Color.WHITE);
        appName.setFont(new Font(FONT_NAME, Font.BOLD, 15));
        JLabel appSub = new JLabel("Laundry POS Modern");
        appSub.setForeground(SIDEBAR_MUTED);
        appSub.setFont(new Font(FONT_NAME, Font.PLAIN, 11));
        brandText.add(appName);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(appSub);

        brand.add(logoBadge, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);

        // Nav items
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);

        JLabel menuHeader = new JLabel("MENU UTAMA");
        menuHeader.setForeground(SIDEBAR_MUTED);
        menuHeader.setFont(new Font(FONT_NAME, Font.BOLD, 10));
        menuHeader.setBorder(new EmptyBorder(0, 10, 8, 10));
        menuHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        navList.add(menuHeader);

        NavButton btnKasir = createNavButton(CARD_KASIR, "Kasir Baru", "Kasir (Transaksi Baru)",
                "Input transaksi pelanggan, pilih layanan, dan cetak struk", "◈");
        NavButton btnOrders = createNavButton(CARD_ORDERS, "Data Pesanan", "Data Pesanan",
                "Pantau status cucian, pelunasan DP, dan riwayat nota", "☰");
        NavButton btnServices = createNavButton(CARD_SERVICES, "Daftar Layanan", "Daftar Layanan",
                "Kelola tarif kiloan, satuan, dan estimasi pengerjaan", "◫");
        NavButton btnReport = createNavButton(CARD_REPORT, "Laporan", "Laporan & Rekap",
                "Ringkasan omzet harian, piutang, dan pesanan aktif", "◔");

        for (NavButton b : new NavButton[]{btnKasir, btnOrders, btnServices, btnReport}) {
            navButtons.add(b);
            navList.add(b);
            navList.add(Box.createVerticalStrut(6));
        }

        // Bottom Database Card
        JPanel dbCard = new RoundedPanel(12, new Color(30, 41, 59), new Color(51, 65, 85));
        dbCard.setLayout(new BorderLayout(0, 8));
        dbCard.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel dbTitle = new JLabel("DATABASE");
        dbTitle.setForeground(SIDEBAR_MUTED);
        dbTitle.setFont(new Font(FONT_NAME, Font.BOLD, 10));

        lblSidebarDbStatus = new JLabel("Memeriksa...");
        lblSidebarDbStatus.setForeground(Color.WHITE);
        lblSidebarDbStatus.setFont(new Font(FONT_NAME, Font.BOLD, 12));

        JButton btnDbSettings = new JButton("Pengaturan DB");
        btnDbSettings.setBackground(new Color(51, 65, 85));
        btnDbSettings.setForeground(Color.WHITE);
        btnDbSettings.setFocusPainted(false);
        btnDbSettings.setBorderPainted(false);
        btnDbSettings.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDbSettings.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        btnDbSettings.addActionListener(e -> openDatabaseSettings());

        JPanel dbTop = new JPanel();
        dbTop.setLayout(new BoxLayout(dbTop, BoxLayout.Y_AXIS));
        dbTop.setOpaque(false);
        dbTop.add(dbTitle);
        dbTop.add(Box.createVerticalStrut(4));
        dbTop.add(lblSidebarDbStatus);

        dbCard.add(dbTop, BorderLayout.CENTER);
        dbCard.add(btnDbSettings, BorderLayout.SOUTH);

        JPanel northWrap = new JPanel(new BorderLayout());
        northWrap.setOpaque(false);
        northWrap.add(brand, BorderLayout.NORTH);
        northWrap.add(navList, BorderLayout.CENTER);

        sidebar.add(northWrap, BorderLayout.NORTH);
        sidebar.add(dbCard, BorderLayout.SOUTH);
        return sidebar;
    }

    private NavButton createNavButton(String cardKey, String label, String pageTitle, String subtitle, String icon) {
        NavButton btn = new NavButton(cardKey, icon + "   " + label);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.addActionListener(e -> navigateTo(cardKey, pageTitle, subtitle));
        return btn;
    }

    private void navigateTo(String cardKey, String title, String subtitle) {
        contentLayout.show(contentPanel, cardKey);
        lblPageTitle.setText(title);
        lblPageSubtitle.setText(subtitle);
        for (NavButton b : navButtons) {
            b.setActive(b.cardKey.equals(cardKey));
        }
        if (CARD_ORDERS.equals(cardKey)) refreshOrdersTable();
        if (CARD_SERVICES.equals(cardKey)) refreshServicesTable();
        if (CARD_REPORT.equals(cardKey)) refreshReport();
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COL),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        lblPageTitle = new JLabel("Kasir (Transaksi Baru)");
        lblPageTitle.setFont(new Font(FONT_NAME, Font.BOLD, 20));
        lblPageTitle.setForeground(TEXT_DARK);
        lblPageSubtitle = new JLabel("Input transaksi pelanggan, pilih layanan, dan cetak struk");
        lblPageSubtitle.setFont(new Font(FONT_NAME, Font.PLAIN, 12));
        lblPageSubtitle.setForeground(TEXT_MUTED);
        titleStack.add(lblPageTitle);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(lblPageSubtitle);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        btnDbBadge = new JButton("MySQL / CSV");
        btnDbBadge.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        btnDbBadge.setFocusPainted(false);
        btnDbBadge.setBorderPainted(false);
        btnDbBadge.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDbBadge.setBorder(new EmptyBorder(6, 12, 6, 12));
        btnDbBadge.addActionListener(e -> openDatabaseSettings());

        lblClock = new JLabel(LocalDateTime.now().format(FormatUtil.DATE_TIME_FMT));
        lblClock.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        lblClock.setForeground(TEXT_SUB);
        lblClock.setOpaque(true);
        lblClock.setBackground(new Color(241, 245, 249));
        lblClock.setBorder(new EmptyBorder(7, 12, 7, 12));

        right.add(btnDbBadge);
        right.add(lblClock);

        top.add(titleStack, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);
        return top;
    }

    private JPanel buildNoticeBanner() {
        noticeBanner = new JPanel(new BorderLayout(10, 0));
        noticeBanner.setBackground(new Color(254, 243, 199));
        noticeBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(252, 211, 77)),
                new EmptyBorder(8, 24, 8, 24)
        ));
        lblNoticeText = new JLabel("");
        lblNoticeText.setFont(new Font(FONT_NAME, Font.PLAIN, 12));
        lblNoticeText.setForeground(new Color(146, 64, 14));

        JButton btnOpenDb = new JButton("Hubungkan MySQL Laragon");
        btnOpenDb.setFont(new Font(FONT_NAME, Font.BOLD, 11));
        btnOpenDb.setFocusPainted(false);
        btnOpenDb.setBackground(new Color(217, 119, 6));
        btnOpenDb.setForeground(Color.WHITE);
        btnOpenDb.setBorderPainted(false);
        btnOpenDb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnOpenDb.addActionListener(e -> openDatabaseSettings());

        noticeBanner.add(lblNoticeText, BorderLayout.CENTER);
        noticeBanner.add(btnOpenDb, BorderLayout.EAST);
        noticeBanner.setVisible(false);
        return noticeBanner;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COL),
                new EmptyBorder(7, 24, 7, 24)
        ));
        lblFooterLocation = new JLabel("");
        lblFooterLocation.setForeground(TEXT_MUTED);
        lblFooterLocation.setFont(new Font(FONT_NAME, Font.PLAIN, 11));

        JLabel storeInfo = new JLabel(LaundryService.STORE_ADDRESS + "  •  " + LaundryService.STORE_PHONE);
        storeInfo.setForeground(TEXT_MUTED);
        storeInfo.setFont(new Font(FONT_NAME, Font.PLAIN, 11));

        footer.add(lblFooterLocation, BorderLayout.WEST);
        footer.add(storeInfo, BorderLayout.EAST);
        return footer;
    }

    private void refreshStorageIndicators() {
        boolean mysql = service.isUsingMySql();
        lblSidebarDbStatus.setText(mysql ? "●  MySQL Terhubung" : "●  CSV Offline");
        lblSidebarDbStatus.setForeground(mysql ? new Color(52, 211, 153) : new Color(251, 191, 36));

        btnDbBadge.setText(mysql ? "● MySQL Laragon" : "● Mode CSV Offline");
        btnDbBadge.setBackground(mysql ? new Color(209, 250, 229) : new Color(254, 243, 199));
        btnDbBadge.setForeground(mysql ? new Color(6, 95, 70) : new Color(146, 64, 14));

        lblFooterLocation.setText("Penyimpanan: " + service.getStorageLocation());

        String notice = service.getLastStorageNotice();
        if (notice != null && !notice.isEmpty() && !mysql) {
            lblNoticeText.setText(notice);
            noticeBanner.setVisible(true);
        } else {
            noticeBanner.setVisible(false);
        }
        revalidate();
        repaint();
    }

    private void openDatabaseSettings() {
        DatabaseSettingsDialog dlg = new DatabaseSettingsDialog(this, service, () -> {
            reloadServiceCombo();
            refreshOrdersTable();
            refreshServicesTable();
            refreshReport();
            refreshStorageIndicators();
        });
        dlg.setVisible(true);
    }

    private void startClock() {
        clockTimer = new Timer(15000, e -> lblClock.setText(LocalDateTime.now().format(FormatUtil.DATE_TIME_FMT)));
        clockTimer.start();
    }

    @Override
    public void dispose() {
        if (clockTimer != null) clockTimer.stop();
        super.dispose();
    }

    // ==================== TAB 1: KASIR ====================
    private JPanel buildKasirTab() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel leftPanel = new JPanel(new BorderLayout(14, 14));
        leftPanel.setOpaque(false);

        // Customer Card
        JPanel custCard = createCard("Data Pelanggan");
        JPanel custBody = new JPanel(new GridBagLayout());
        custBody.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 6, 5, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        txtNamaPelanggan = createTextField("Contoh: Budi Santoso");
        txtNoHp = createTextField("Contoh: 0812-3456-7890");
        txtCatatan = createTextField("Contoh: Pisahkan baju putih, jangan pakai pemutih");

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        custBody.add(fieldLabel("Nama Pelanggan *"), gc);
        gc.gridx = 1; gc.weightx = 1.0;
        custBody.add(txtNamaPelanggan, gc);

        gc.gridx = 2; gc.weightx = 0;
        custBody.add(fieldLabel("No. HP / WA"), gc);
        gc.gridx = 3; gc.weightx = 0.7;
        custBody.add(txtNoHp, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0;
        custBody.add(fieldLabel("Catatan"), gc);
        gc.gridx = 1; gc.gridwidth = 3; gc.weightx = 1.0;
        custBody.add(txtCatatan, gc);
        custCard.add(custBody, BorderLayout.CENTER);

        // Add Item Card
        JPanel addCard = createCard("Tambah Layanan ke Keranjang");
        JPanel addBody = new JPanel(new GridBagLayout());
        addBody.setOpaque(false);
        GridBagConstraints ga = new GridBagConstraints();
        ga.insets = new Insets(5, 6, 5, 6);
        ga.fill = GridBagConstraints.HORIZONTAL;

        cmbLayanan = new JComboBox<>();
        cmbLayanan.setPreferredSize(new Dimension(260, 34));
        txtJumlah = createTextField("1");
        txtJumlah.setText("1");
        txtJumlah.setPreferredSize(new Dimension(90, 34));
        txtJumlah.setHorizontalAlignment(JTextField.CENTER);

        JButton btnTambah = createStyledButton("+ Tambah", PRIMARY, Color.WHITE);
        btnTambah.setPreferredSize(new Dimension(112, 34));
        btnTambah.addActionListener(e -> onAddCartItem());
        txtJumlah.addActionListener(e -> onAddCartItem());

        ga.gridx = 0; ga.weightx = 0;
        addBody.add(fieldLabel("Layanan"), ga);
        ga.gridx = 1; ga.weightx = 1.0;
        addBody.add(cmbLayanan, ga);
        ga.gridx = 2; ga.weightx = 0;
        addBody.add(fieldLabel("Jumlah (kg/pcs)"), ga);
        ga.gridx = 3; ga.weightx = 0.2;
        addBody.add(txtJumlah, ga);
        ga.gridx = 4; ga.weightx = 0;
        addBody.add(btnTambah, ga);
        addCard.add(addBody, BorderLayout.CENTER);

        JPanel topForms = new JPanel(new BorderLayout(0, 14));
        topForms.setOpaque(false);
        topForms.add(custCard, BorderLayout.NORTH);
        topForms.add(addCard, BorderLayout.CENTER);

        // Cart Card
        JPanel cartCard = createCard("Keranjang Pesanan");
        cartModel = new DefaultTableModel(new String[]{"Kode", "Layanan", "Harga Satuan", "Jumlah", "Satuan", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        cartTable = new JTable(cartModel);
        styleTable(cartTable);
        setRightAlign(cartTable, 2, 3, 5);

        JScrollPane cartScroll = new JScrollPane(cartTable);
        cartScroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));
        cartScroll.getViewport().setBackground(Color.WHITE);

        JPanel cartBtnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        cartBtnBar.setOpaque(false);
        JButton btnHapusItem = createStyledButton("Hapus Item Terpilih", DANGER, Color.WHITE);
        btnHapusItem.addActionListener(e -> onRemoveCartItem());
        cartBtnBar.add(btnHapusItem);

        JPanel cartInner = new JPanel(new BorderLayout(0, 4));
        cartInner.setOpaque(false);
        cartInner.add(cartScroll, BorderLayout.CENTER);
        cartInner.add(cartBtnBar, BorderLayout.SOUTH);
        cartCard.add(cartInner, BorderLayout.CENTER);

        leftPanel.add(topForms, BorderLayout.NORTH);
        leftPanel.add(cartCard, BorderLayout.CENTER);

        // Right side: Payment Summary Card
        JPanel payCard = createCard("Ringkasan Pembayaran");
        payCard.setPreferredSize(new Dimension(340, 0));

        JPanel payBody = new JPanel(new BorderLayout(0, 12));
        payBody.setOpaque(false);

        // Total Highlight Box
        JPanel totalBox = new RoundedPanel(12, new Color(240, 253, 250), new Color(153, 246, 228));
        totalBox.setLayout(new BorderLayout(4, 2));
        totalBox.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel totCap = new JLabel("TOTAL TAGIHAN");
        totCap.setFont(new Font(FONT_NAME, Font.BOLD, 11));
        totCap.setForeground(PRIMARY_DARK);
        lblTotalVal = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblTotalVal.setFont(new Font(FONT_NAME, Font.BOLD, 28));
        lblTotalVal.setForeground(PRIMARY_DARK);
        totalBox.add(totCap, BorderLayout.NORTH);
        totalBox.add(lblTotalVal, BorderLayout.CENTER);

        JPanel payFields = new JPanel(new GridBagLayout());
        payFields.setOpaque(false);
        GridBagConstraints gp = new GridBagConstraints();
        gp.insets = new Insets(6, 2, 6, 2);
        gp.fill = GridBagConstraints.HORIZONTAL;

        lblSubtotalVal = makeValueLabel("Rp 0", 14, Font.BOLD, TEXT_DARK);
        lblDiskonVal = makeValueLabel("-Rp 0", 13, Font.PLAIN, TEXT_MUTED);
        lblKembalianLabel = fieldLabel("Kembalian");
        lblKembalianVal = makeValueLabel("Rp 0", 16, Font.BOLD, PRIMARY);

        txtDiskon = createTextField("0");
        txtDiskon.setText("0");
        txtDiskon.setHorizontalAlignment(JTextField.RIGHT);
        txtBayar = createTextField("0");
        txtBayar.setText("0");
        txtBayar.setHorizontalAlignment(JTextField.RIGHT);
        txtBayar.setFont(new Font(FONT_NAME, Font.BOLD, 16));

        DocumentListener recalcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateCartSummary(); }
            @Override public void removeUpdate(DocumentEvent e) { updateCartSummary(); }
            @Override public void changedUpdate(DocumentEvent e) { updateCartSummary(); }
        };
        txtDiskon.getDocument().addDocumentListener(recalcListener);
        txtBayar.getDocument().addDocumentListener(recalcListener);

        int r = 0;
        gp.gridx = 0; gp.gridy = r; gp.weightx = 0.45;
        payFields.add(fieldLabel("Subtotal"), gp);
        gp.gridx = 1; gp.weightx = 0.55;
        payFields.add(lblSubtotalVal, gp);

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(fieldLabel("Diskon (%)"), gp);
        gp.gridx = 1;
        payFields.add(txtDiskon, gp);

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(fieldLabel("Potongan"), gp);
        gp.gridx = 1;
        payFields.add(lblDiskonVal, gp);

        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        gp.insets = new Insets(8, 0, 8, 0);
        payFields.add(totalBox, gp);
        gp.insets = new Insets(6, 2, 6, 2);
        gp.gridwidth = 1;

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(fieldLabel("Bayar (Rp)"), gp);
        gp.gridx = 1;
        payFields.add(txtBayar, gp);

        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        JPanel quickCash = new JPanel(new GridLayout(1, 4, 5, 0));
        quickCash.setOpaque(false);
        JButton btnUangPas = createChipButton("Pas");
        JButton btn20k = createChipButton("20rb");
        JButton btn50k = createChipButton("50rb");
        JButton btn100k = createChipButton("100rb");
        btnUangPas.addActionListener(e -> txtBayar.setText(String.valueOf(computeCurrentTotal())));
        btn20k.addActionListener(e -> txtBayar.setText("20000"));
        btn50k.addActionListener(e -> txtBayar.setText("50000"));
        btn100k.addActionListener(e -> txtBayar.setText("100000"));
        quickCash.add(btnUangPas);
        quickCash.add(btn20k);
        quickCash.add(btn50k);
        quickCash.add(btn100k);
        payFields.add(quickCash, gp);
        gp.gridwidth = 1;

        r++;
        gp.gridx = 0; gp.gridy = r;
        payFields.add(lblKembalianLabel, gp);
        gp.gridx = 1;
        payFields.add(lblKembalianVal, gp);

        JLabel hint = new JLabel("<html><small>Bayar kurang dari total otomatis tercatat <b>Belum Lunas</b> (DP / bayar nanti).</small></html>");
        hint.setForeground(TEXT_MUTED);
        r++;
        gp.gridx = 0; gp.gridy = r; gp.gridwidth = 2;
        gp.insets = new Insets(10, 2, 2, 2);
        payFields.add(hint, gp);

        JPanel actionStack = new JPanel(new GridLayout(2, 1, 0, 8));
        actionStack.setOpaque(false);
        JButton btnSimpan = createStyledButton("SIMPAN & LIHAT STRUK", PRIMARY, Color.WHITE);
        btnSimpan.setFont(new Font(FONT_NAME, Font.BOLD, 14));
        btnSimpan.setPreferredSize(new Dimension(0, 46));
        btnSimpan.addActionListener(e -> onSaveOrder());

        JButton btnReset = new JButton("Bersihkan Form");
        btnReset.setPreferredSize(new Dimension(0, 36));
        btnReset.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        btnReset.addActionListener(e -> resetKasirForm());

        actionStack.add(btnSimpan);
        actionStack.add(btnReset);

        payBody.add(payFields, BorderLayout.NORTH);
        payBody.add(actionStack, BorderLayout.SOUTH);
        payCard.add(payBody, BorderLayout.CENTER);

        root.add(leftPanel, BorderLayout.CENTER);
        root.add(payCard, BorderLayout.EAST);
        return root;
    }

    private void onAddCartItem() {
        ServiceItem svc = (ServiceItem) cmbLayanan.getSelectedItem();
        if (svc == null) {
            showWarn("Belum ada layanan tersedia. Tambahkan di menu Daftar Layanan.");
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
            return Math.max(0.0, Math.min(100.0, FormatUtil.parseDecimal(raw)));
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
        long discNom = Math.round(sub * (parseDiscountSafe() / 100.0));
        return Math.max(0L, sub - discNom);
    }

    private void updateCartSummary() {
        long sub = computeCurrentSubtotal();
        long discNom = Math.round(sub * (parseDiscountSafe() / 100.0));
        long total = Math.max(0L, sub - discNom);
        long bayar = parsePaySafe();

        lblSubtotalVal.setText(FormatUtil.formatRupiah(sub));
        lblDiskonVal.setText("-" + FormatUtil.formatRupiah(discNom));
        lblTotalVal.setText(FormatUtil.formatRupiah(total));

        if (bayar >= total) {
            lblKembalianLabel.setText("Kembalian");
            lblKembalianVal.setForeground(SUCCESS);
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
        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel filterCard = createCard(null);
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        filterBar.setOpaque(false);

        txtCariOrder = createTextField("Cari no. nota, nama, atau no. HP...");
        txtCariOrder.setPreferredSize(new Dimension(260, 34));
        txtCariOrder.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshOrdersTable(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshOrdersTable(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshOrdersTable(); }
        });

        cmbFilterStatus = new JComboBox<>();
        cmbFilterStatus.setPreferredSize(new Dimension(150, 34));
        cmbFilterStatus.addItem("Semua Status");
        for (OrderStatus s : OrderStatus.values()) cmbFilterStatus.addItem(s.getLabel());
        cmbFilterStatus.addActionListener(e -> refreshOrdersTable());

        cmbFilterBayar = new JComboBox<>();
        cmbFilterBayar.setPreferredSize(new Dimension(160, 34));
        cmbFilterBayar.addItem("Semua Pembayaran");
        for (PaymentStatus p : PaymentStatus.values()) cmbFilterBayar.addItem(p.getLabel());
        cmbFilterBayar.addActionListener(e -> refreshOrdersTable());

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setPreferredSize(new Dimension(92, 34));
        btnRefresh.addActionListener(e -> refreshOrdersTable());

        filterBar.add(fieldLabel("Cari:"));
        filterBar.add(txtCariOrder);
        filterBar.add(fieldLabel("Status:"));
        filterBar.add(cmbFilterStatus);
        filterBar.add(fieldLabel("Bayar:"));
        filterBar.add(cmbFilterBayar);
        filterBar.add(btnRefresh);
        filterCard.add(filterBar, BorderLayout.CENTER);

        // Table card
        JPanel tblCard = createCard(null);
        orderModel = new DefaultTableModel(new String[]{
                "No. Nota", "Tanggal Masuk", "Est. Selesai", "Pelanggan", "No. HP",
                "Total", "Bayar", "Status Bayar", "Status Pesanan"
        }, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        orderTable = new JTable(orderModel);
        styleTable(orderTable);
        setRightAlign(orderTable, 5, 6);
        orderTable.getColumnModel().getColumn(7).setCellRenderer(new BadgeRenderer());
        orderTable.getColumnModel().getColumn(8).setCellRenderer(new BadgeRenderer());

        JScrollPane scroll = new JScrollPane(orderTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));
        scroll.getViewport().setBackground(Color.WHITE);
        tblCard.add(scroll, BorderLayout.CENTER);

        // Actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actions.setOpaque(false);

        JButton btnStatus = createStyledButton("Ubah Status Pesanan", INDIGO, Color.WHITE);
        JButton btnPay = createStyledButton("Input / Lunasi Bayar", PRIMARY, Color.WHITE);
        JButton btnReceipt = new JButton("Lihat Struk");
        btnReceipt.setPreferredSize(new Dimension(115, 36));
        btnReceipt.setFont(new Font(FONT_NAME, Font.BOLD, 12));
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
        root.add(tblCard, BorderLayout.CENTER);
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
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel tblCard = createCard("Daftar Tarif Layanan");
        serviceModel = new DefaultTableModel(new String[]{"Kode", "Nama Layanan", "Kategori", "Harga", "Satuan", "Estimasi (Hari)"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        serviceTable = new JTable(serviceModel);
        styleTable(serviceTable);
        setRightAlign(serviceTable, 3, 5);
        serviceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillServiceFormFromSelection();
        });

        JScrollPane scroll = new JScrollPane(serviceTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));
        scroll.getViewport().setBackground(Color.WHITE);
        tblCard.add(scroll, BorderLayout.CENTER);

        JPanel formCard = createCard("Form Layanan");
        formCard.setPreferredSize(new Dimension(340, 0));

        JPanel formBody = new JPanel(new BorderLayout(0, 14));
        formBody.setOpaque(false);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 6, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        txtSvcKode = createTextField("Contoh: LYN-09");
        txtSvcNama = createTextField("Contoh: Cuci Karpet");
        cmbSvcKategori = new JComboBox<>(new String[]{"Kiloan", "Satuan"});
        cmbSvcKategori.setPreferredSize(new Dimension(180, 34));
        txtSvcHarga = createTextField("Contoh: 15000");
        txtSvcSatuan = createTextField("kg / pcs / pasang");
        txtSvcSatuan.setText("kg");
        spnSvcEstimasi = new JSpinner(new SpinnerNumberModel(2, 0, 30, 1));
        spnSvcEstimasi.setPreferredSize(new Dimension(180, 34));

        int r = 0;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; fields.add(fieldLabel("Kode *"), g);
        g.gridx = 1; g.weightx = 0.65; fields.add(txtSvcKode, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(fieldLabel("Nama *"), g);
        g.gridx = 1; fields.add(txtSvcNama, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(fieldLabel("Kategori"), g);
        g.gridx = 1; fields.add(cmbSvcKategori, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(fieldLabel("Harga (Rp) *"), g);
        g.gridx = 1; fields.add(txtSvcHarga, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(fieldLabel("Satuan *"), g);
        g.gridx = 1; fields.add(txtSvcSatuan, g);
        r++;
        g.gridx = 0; g.gridy = r; fields.add(fieldLabel("Estimasi (Hari)"), g);
        g.gridx = 1; fields.add(spnSvcEstimasi, g);

        JPanel btns = new JPanel(new GridLayout(3, 1, 0, 8));
        btns.setOpaque(false);
        JButton btnSaveSvc = createStyledButton("Simpan Layanan", PRIMARY, Color.WHITE);
        btnSaveSvc.setPreferredSize(new Dimension(0, 40));
        JButton btnDelSvc = createStyledButton("Hapus Layanan", DANGER, Color.WHITE);
        btnDelSvc.setPreferredSize(new Dimension(0, 36));
        JButton btnNewSvc = new JButton("Form Baru (Reset)");
        btnNewSvc.setPreferredSize(new Dimension(0, 36));

        btnSaveSvc.addActionListener(e -> onSaveService());
        btnDelSvc.addActionListener(e -> onDeleteService());
        btnNewSvc.addActionListener(e -> resetServiceForm());

        btns.add(btnSaveSvc);
        btns.add(btnDelSvc);
        btns.add(btnNewSvc);

        formBody.add(fields, BorderLayout.NORTH);
        formBody.add(btns, BorderLayout.SOUTH);
        formCard.add(formBody, BorderLayout.CENTER);

        root.add(tblCard, BorderLayout.CENTER);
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
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel cards = new JPanel(new GridLayout(2, 3, 14, 14));
        cards.setOpaque(false);

        lblRptTodayCount = makeMetricLabel();
        lblRptTodayOmzet = makeMetricLabel();
        lblRptTotalCount = makeMetricLabel();
        lblRptTotalMasuk = makeMetricLabel();
        lblRptPiutang = makeMetricLabel();
        lblRptAktif = makeMetricLabel();

        cards.add(createMetricCard("TRANSAKSI HARI INI", lblRptTodayCount, INDIGO));
        cards.add(createMetricCard("UANG MASUK HARI INI", lblRptTodayOmzet, PRIMARY));
        cards.add(createMetricCard("TOTAL TRANSAKSI", lblRptTotalCount, new Color(51, 65, 85)));
        cards.add(createMetricCard("TOTAL UANG MASUK", lblRptTotalMasuk, SUCCESS));
        cards.add(createMetricCard("PIUTANG BELUM LUNAS", lblRptPiutang, DANGER));
        cards.add(createMetricCard("PESANAN AKTIF", lblRptAktif, WARNING));

        JPanel tblCard = createCard("Rekap Pendapatan Harian");
        reportModel = new DefaultTableModel(new String[]{"Tanggal", "Jumlah Transaksi", "Uang Masuk", "Piutang"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable rptTable = new JTable(reportModel);
        styleTable(rptTable);
        setRightAlign(rptTable, 1, 2, 3);
        JScrollPane scroll = new JScrollPane(rptTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COL));
        scroll.getViewport().setBackground(Color.WHITE);
        tblCard.add(scroll, BorderLayout.CENTER);

        JButton btnRefresh = createStyledButton("Refresh Laporan", PRIMARY, Color.WHITE);
        btnRefresh.addActionListener(e -> refreshReport());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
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

    // ==================== UI HELPERS ====================
    private JPanel createCard(String title) {
        JPanel p = new RoundedPanel(14, CARD_BG, BORDER_COL);
        p.setLayout(new BorderLayout(0, 10));
        p.setBorder(new EmptyBorder(14, 16, 14, 16));
        if (title != null && !title.isEmpty()) {
            JLabel hdr = new JLabel(title);
            hdr.setFont(new Font(FONT_NAME, Font.BOLD, 14));
            hdr.setForeground(TEXT_DARK);
            hdr.setBorder(new EmptyBorder(0, 2, 4, 2));
            p.add(hdr, BorderLayout.NORTH);
        }
        return p;
    }

    private JPanel createMetricCard(String label, JLabel valueLabel, Color accentColor) {
        JPanel card = new RoundedPanel(14, CARD_BG, BORDER_COL);
        card.setLayout(new BorderLayout(12, 0));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel stripe = new RoundedPanel(4, accentColor, null);
        stripe.setPreferredSize(new Dimension(5, 42));

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setForeground(TEXT_MUTED);
        lbl.setFont(new Font(FONT_NAME, Font.BOLD, 11));
        valueLabel.setForeground(TEXT_DARK);

        text.add(lbl);
        text.add(Box.createVerticalStrut(6));
        text.add(valueLabel);

        card.add(stripe, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JTextField createTextField(String placeholder) {
        JTextField tf = new JTextField();
        tf.setPreferredSize(new Dimension(160, 34));
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return tf;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        l.setForeground(TEXT_SUB);
        return l;
    }

    private JLabel makeMetricLabel() {
        JLabel l = new JLabel("0");
        l.setFont(new Font(FONT_NAME, Font.BOLD, 24));
        return l;
    }

    private JLabel makeValueLabel(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text, SwingConstants.RIGHT);
        l.setFont(new Font(FONT_NAME, style, size));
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
        b.setFont(new Font(FONT_NAME, Font.BOLD, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9, 16, 9, 16));
        return b;
    }

    private JButton createChipButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font(FONT_NAME, Font.BOLD, 11));
        b.setBackground(new Color(241, 245, 249));
        b.setForeground(TEXT_SUB);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(6, 6, 6, 6));
        return b;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font(FONT_NAME, Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setForeground(TEXT_SUB);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(204, 251, 241));
        table.setSelectionForeground(TEXT_DARK);
        table.setGridColor(new Color(241, 245, 249));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(12, 0));
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new StripedRenderer());
    }

    private void setRightAlign(JTable table, int... cols) {
        StripedRenderer right = new StripedRenderer();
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

    // ==================== CUSTOM COMPONENTS ====================
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fill;
        private final Color border;

        RoundedPanel(int radius, Color fill, Color border) {
            this.radius = radius;
            this.fill = fill;
            this.border = border;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius);
            if (fill != null) {
                g2.setColor(fill);
                g2.fill(shape);
            }
            if (border != null) {
                g2.setColor(border);
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class NavButton extends JButton {
        final String cardKey;
        private boolean active;

        NavButton(String cardKey, String text) {
            super(text);
            this.cardKey = cardKey;
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(new Font(FONT_NAME, Font.BOLD, 13));
            setForeground(SIDEBAR_TEXT);
            setBackground(SIDEBAR_BG);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 14, 10, 14));
            getModel().addChangeListener(e -> repaint());
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Color.WHITE : SIDEBAR_TEXT);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (getModel().isRollover()) {
                g2.setColor(SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class StripedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                c.setForeground(TEXT_DARK);
            }
            return c;
        }
    }

    private static class BadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(new Font(FONT_NAME, Font.BOLD, 11));
            if (!isSelected) {
                String val = value == null ? "" : value.toString();
                if ("Lunas".equalsIgnoreCase(val) || "Selesai".equalsIgnoreCase(val) || "Diambil".equalsIgnoreCase(val)) {
                    c.setForeground(new Color(6, 95, 70));
                    c.setBackground(new Color(209, 250, 229));
                } else if ("Belum Lunas".equalsIgnoreCase(val)) {
                    c.setForeground(new Color(153, 27, 27));
                    c.setBackground(new Color(254, 226, 226));
                } else if ("Dicuci".equalsIgnoreCase(val) || "Setrika".equalsIgnoreCase(val)) {
                    c.setForeground(new Color(55, 48, 163));
                    c.setBackground(new Color(224, 231, 255));
                } else {
                    c.setForeground(new Color(146, 64, 14));
                    c.setBackground(new Color(254, 243, 199));
                }
            }
            return c;
        }
    }
}

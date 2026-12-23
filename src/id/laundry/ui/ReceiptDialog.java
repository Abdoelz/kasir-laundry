package id.laundry.ui;

import id.laundry.model.LaundryOrder;
import id.laundry.service.LaundryService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.IOException;
import java.nio.file.Path;

public class ReceiptDialog extends JDialog {
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color PRIMARY = new Color(13, 148, 136);
    private static final Color BG_LIGHT = new Color(241, 245, 249);
    private static final Color BORDER_COL = new Color(226, 232, 240);

    public ReceiptDialog(Frame owner, LaundryService service, LaundryOrder order) {
        super(owner, "Struk Transaksi - " + order.getIdNota(), true);
        setSize(470, 650);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(BG_LIGHT);
        setLayout(new BorderLayout(0, 0));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_DARK);
        header.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel title = new JLabel("Preview Struk Transaksi");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel nota = new JLabel(order.getIdNota());
        nota.setForeground(new Color(94, 234, 212));
        nota.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.add(title, BorderLayout.WEST);
        header.add(nota, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JTextArea area = new JTextArea(service.formatReceipt(order));
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBackground(new Color(255, 255, 253));
        area.setForeground(new Color(30, 41, 59));
        area.setBorder(new EmptyBorder(16, 16, 16, 16));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(14, 16, 6, 16),
                BorderFactory.createLineBorder(BORDER_COL)
        ));
        add(scroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        btnPanel.setBackground(BG_LIGHT);
        btnPanel.setBorder(new EmptyBorder(0, 10, 4, 10));

        JButton btnSave = new JButton("Simpan .txt");
        JButton btnPrint = new JButton("Cetak Struk");
        btnPrint.setBackground(PRIMARY);
        btnPrint.setForeground(Color.WHITE);
        btnPrint.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JButton btnClose = new JButton("Tutup");

        btnSave.addActionListener(e -> {
            try {
                Path file = service.saveReceiptToFile(order);
                JOptionPane.showMessageDialog(
                        this,
                        "Struk berhasil disimpan ke:\n" + file.toAbsolutePath(),
                        "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Gagal menyimpan struk: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });

        btnPrint.addActionListener(e -> {
            try {
                boolean done = area.print();
                if (done) {
                    JOptionPane.showMessageDialog(this, "Struk dikirim ke printer.", "Cetak", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnClose.addActionListener(e -> dispose());

        btnPanel.add(btnSave);
        btnPanel.add(btnPrint);
        btnPanel.add(btnClose);
        add(btnPanel, BorderLayout.SOUTH);
    }
}

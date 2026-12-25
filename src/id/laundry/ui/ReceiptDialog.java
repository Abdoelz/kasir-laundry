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
    public ReceiptDialog(Frame owner, LaundryService service, LaundryOrder order) {
        super(owner, "Struk Transaksi - " + order.getIdNota(), true);
        setSize(460, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        JTextArea area = new JTextArea(service.formatReceipt(order));
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBackground(new Color(252, 252, 250));
        area.setForeground(new Color(30, 35, 45));
        area.setBorder(new EmptyBorder(14, 14, 14, 14));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(10, 12, 0, 12),
                BorderFactory.createLineBorder(new Color(210, 215, 224))
        ));
        add(scroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btnPanel.setBorder(new EmptyBorder(0, 8, 4, 8));

        JButton btnSave = new JButton("Simpan .txt");
        JButton btnPrint = new JButton("Cetak");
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

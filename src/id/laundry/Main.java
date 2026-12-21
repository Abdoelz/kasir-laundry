package id.laundry;

import com.formdev.flatlaf.FlatLightLaf;
import id.laundry.service.LaundryService;
import id.laundry.ui.MainFrame;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
        } catch (Exception ex) {
            System.err.println("Gagal menginisialisasi FlatLaf, menggunakan tema bawaan.");
        }

        Path baseDir = Paths.get("").toAbsolutePath();
        if (args.length > 0 && !args[0].trim().isEmpty()) {
            baseDir = Paths.get(args[0].replace("\"", "")).toAbsolutePath();
        }

        final Path finalBaseDir = baseDir;
        SwingUtilities.invokeLater(() -> {
            try {
                LaundryService service = new LaundryService(finalBaseDir);
                MainFrame frame = new MainFrame(service);
                frame.setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Gagal memuat data aplikasi: " + ex.getMessage(),
                        "Error Awal",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}

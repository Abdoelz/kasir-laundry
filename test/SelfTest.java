import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;
import id.laundry.service.LaundryService;
import id.laundry.ui.MainFrame;
import id.laundry.util.FormatUtil;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SelfTest {
    private static void assertEq(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " | expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("laundry_test_");
        try {
            LaundryService svc = new LaundryService(tmp);
            assertEq(8, svc.getServices().size(), "Default services count");

            // Add, update, delete service
            ServiceItem express = svc.addService("LYN-99", "Kilat 6 Jam", "Kiloan", 18000, "kg", 0);
            assertEq("LYN-99", express.getKode(), "Added service code");
            svc.updateService("LYN-99", "Kilat 6 Jam Plus", "Kiloan", 20000, "kg", 0);
            assertEq(20000L, svc.findServiceByCode("LYN-99").orElseThrow().getHarga(), "Updated price");

            // Create paid order with decimal qty, discount, special CSV chars (comma, quotes)
            List<OrderItem> items1 = List.of(
                    new OrderItem("LYN-01", "Cuci Komplit Reguler", 7000, 2.5, "kg"), // 17500
                    new OrderItem("LYN-07", "Jaket / Jas", 15000, 1, "pcs")           // 15000
            );
            LaundryOrder o1 = svc.createOrder(
                    "Budi, \"Si Cepat\"",
                    "081234567890",
                    items1,
                    10.0,   // subtotal 32500, disc 3250, total 29250
                    50000,
                    "Pisahkan baju putih, jangan pakai pemutih"
            );
            assertEq(32500L, o1.getSubtotal(), "o1 subtotal");
            assertEq(3250L, o1.getDiskonNominal(), "o1 diskon");
            assertEq(29250L, o1.getTotal(), "o1 total");
            assertEq(20750L, o1.getKembalian(), "o1 kembalian");
            assertEq(PaymentStatus.LUNAS, o1.getStatusBayar(), "o1 status bayar");

            // Create unpaid / DP order with 0-day express service
            List<OrderItem> items2 = List.of(
                    new OrderItem("LYN-99", "Kilat 6 Jam Plus", 20000, 3, "kg") // 60000
            );
            LaundryOrder o2 = svc.createOrder("Siti Aminah", "089876543210", items2, 0.0, 20000, "DP dulu");
            assertEq(PaymentStatus.BELUM_LUNAS, o2.getStatusBayar(), "o2 DP status");
            assertEq(40000L, o2.getSisaTagihan(), "o2 sisa tagihan");
            assertEq(o2.getTanggalMasuk(), o2.getTanggalSelesai(), "0-day express ETA");

            // Save receipt to file and verify content
            Path receiptFile = svc.saveReceiptToFile(o1);
            String receiptText = Files.readString(receiptFile);
            assertTrue(receiptText.contains(o1.getIdNota()), "Receipt contains nota ID");
            assertTrue(receiptText.contains("Budi, \"Si Cepat\""), "Receipt contains customer name");
            assertTrue(receiptText.contains("Rp 29.250"), "Receipt contains formatted total");
            System.out.println("=== SAMPLE RECEIPT ===");
            System.out.println(receiptText);

            // Reload from CSV disk to verify persistence and escaping
            LaundryService reloaded = new LaundryService(tmp);
            assertEq(9, reloaded.getServices().size(), "Reloaded services count");
            assertEq(2, reloaded.getOrders().size(), "Reloaded orders count");
            LaundryOrder ro1 = reloaded.findOrderById(o1.getIdNota()).orElseThrow();
            assertEq("Budi, \"Si Cepat\"", ro1.getNamaPelanggan(), "CSV roundtrip quotes/comma name");
            assertEq("Pisahkan baju putih, jangan pakai pemutih", ro1.getCatatan(), "CSV roundtrip comma note");
            assertEq(2, ro1.getItems().size(), "CSV roundtrip items count");
            assertEq(29250L, ro1.getTotal(), "CSV roundtrip total");

            // Update status and settle DP
            reloaded.updateOrderStatus(o2.getIdNota(), OrderStatus.SELESAI);
            reloaded.updateOrderPayment(o2.getIdNota(), 60000);
            LaundryOrder ro2 = reloaded.findOrderById(o2.getIdNota()).orElseThrow();
            assertEq(OrderStatus.SELESAI, ro2.getStatusPesanan(), "Status updated");
            assertEq(PaymentStatus.LUNAS, ro2.getStatusBayar(), "Payment settled");

            // Verify report
            LaundryService.ReportSummary rpt = reloaded.buildReportSummary();
            assertEq(2, rpt.todayCount, "Report today count");
            assertEq(89250L, rpt.todayOmzet, "Report today omzet");
            assertEq(0L, rpt.totalPiutang, "Report piutang");
            assertEq(1, rpt.aktifCount, "Report active count");
            assertEq(1, rpt.selesaiCount, "Report done count");

            // Verify search & filters
            assertEq(1, reloaded.searchOrders("budi", null, null).size(), "Search by name");
            assertEq(1, reloaded.searchOrders("", OrderStatus.SELESAI, PaymentStatus.LUNAS).size(), "Filter status");

            // Verify FormatUtil helpers
            assertEq(2.5, FormatUtil.parseDecimal("2,5"), "Parse ID decimal");
            assertEq(150000L, FormatUtil.parseRupiah("Rp 150.000"), "Parse Rupiah");

            // Delete order & service
            reloaded.deleteOrder(o1.getIdNota());
            assertEq(1, reloaded.getOrders().size(), "Order deleted");
            reloaded.deleteService("LYN-99");
            assertEq(8, reloaded.getServices().size(), "Service deleted");

            // Smoke test Swing UI instantiation if display available
            if (!GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeAndWait(() -> {
                    MainFrame mf = new MainFrame(reloaded);
                    mf.pack();
                    mf.dispose();
                });
                System.out.println("UI smoke test: PASSED");
            } else {
                System.out.println("UI smoke test: SKIPPED (headless)");
            }

            System.out.println("ALL SELF-TESTS PASSED");
        } finally {
            // Cleanup temp dir
            Files.walk(tmp)
                 .sorted(java.util.Comparator.reverseOrder())
                 .forEach(p -> {
                     try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                 });
        }
    }
}

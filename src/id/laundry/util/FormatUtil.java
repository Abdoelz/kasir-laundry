package id.laundry.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class FormatUtil {
    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter ISO_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final DecimalFormatSymbols ID_SYMBOLS;
    private static final DecimalFormat RUPIAH_FMT;
    private static final DecimalFormat QTY_FMT;

    static {
        ID_SYMBOLS = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        ID_SYMBOLS.setGroupingSeparator('.');
        ID_SYMBOLS.setDecimalSeparator(',');
        RUPIAH_FMT = new DecimalFormat("#,##0", ID_SYMBOLS);

        DecimalFormatSymbols qtySymbols = new DecimalFormatSymbols(Locale.US);
        qtySymbols.setDecimalSeparator('.');
        QTY_FMT = new DecimalFormat("0.##", qtySymbols);
    }

    private FormatUtil() {}

    public static String formatRupiah(long amount) {
        if (amount < 0) {
            return "-Rp " + RUPIAH_FMT.format(Math.abs(amount));
        }
        return "Rp " + RUPIAH_FMT.format(amount);
    }

    public static String formatNumber(long amount) {
        return RUPIAH_FMT.format(amount);
    }

    public static String formatQty(double qty) {
        return QTY_FMT.format(qty);
    }

    public static double parseDecimal(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Nilai angka tidak boleh kosong.");
        }
        String normalized = raw.trim().replace(',', '.');
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Format angka tidak valid: " + raw);
        }
    }

    public static long parseRupiah(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0L;
        }
        String cleaned = raw.trim()
                .replace("Rp", "")
                .replace("rp", "")
                .replace(".", "")
                .replace(",", "")
                .replace(" ", "");
        if (cleaned.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Format nominal tidak valid: " + raw);
        }
    }
}

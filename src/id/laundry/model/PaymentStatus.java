package id.laundry.model;

public enum PaymentStatus {
    BELUM_LUNAS("Belum Lunas"),
    LUNAS("Lunas");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static PaymentStatus fromString(String value) {
        if (value == null) return BELUM_LUNAS;
        for (PaymentStatus s : values()) {
            if (s.name().equalsIgnoreCase(value) || s.label.equalsIgnoreCase(value)) {
                return s;
            }
        }
        return BELUM_LUNAS;
    }
}

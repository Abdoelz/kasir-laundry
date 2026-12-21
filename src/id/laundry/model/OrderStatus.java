package id.laundry.model;

public enum OrderStatus {
    DITERIMA("Diterima"),
    DICUCI("Dicuci"),
    SETRIKA("Setrika"),
    SELESAI("Selesai"),
    DIAMBIL("Diambil");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static OrderStatus fromString(String value) {
        if (value == null) return DITERIMA;
        for (OrderStatus s : values()) {
            if (s.name().equalsIgnoreCase(value) || s.label.equalsIgnoreCase(value)) {
                return s;
            }
        }
        return DITERIMA;
    }
}

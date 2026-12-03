package cu.labiofam.shared.enums;

/** Los tres tipos productivos usados para agrupar el consumo de agua. */
public enum ProductiveUnitType {
    CREE("CREE", "CREE"),
    UCTB("UCTB", "UCTB"),
    LABIOFAM("LABIOFAM", "Centro de producción LABIOFAM");

    private final String code;
    private final String label;

    ProductiveUnitType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String code() { return code; }
    public String label() { return label; }

    @Override public String toString() { return label; }

    public static ProductiveUnitType fromCode(String code) {
        if (code == null) return null;
        for (ProductiveUnitType type : values()) {
            if (type.code.equalsIgnoreCase(code.trim())) return type;
        }
        return null;
    }
}

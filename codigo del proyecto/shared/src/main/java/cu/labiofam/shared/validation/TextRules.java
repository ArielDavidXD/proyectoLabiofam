package cu.labiofam.shared.validation;

/**
 * Reglas de texto comunes al cliente y al servidor.
 *
 * Los nombres de personas solo admiten letras, espacios, guion y apostrofo.
 * Los nombres de centros y productos deben contener al menos una letra, pero
 * pueden incluir numeros y signos habituales (por ejemplo, "Vitamina B-12").
 */
public final class TextRules {
    private static final String PERSON_NAME = "^[\\p{L} '\\u2019-]+$";

    private TextRules() { }

    /** Recorta y reduce los espacios repetidos a uno solo. */
    public static String normalizeSpaces(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    /** Indica si el texto solo contiene letras, espacios, guion y apostrofo. */
    public static boolean hasOnlyPersonNameChars(String value) {
        String name = normalizeSpaces(value);
        return !name.isEmpty() && name.matches(PERSON_NAME) && hasLetter(name);
    }

    /** Valida un nombre completo de persona: 3 a 60 caracteres y solo letras. */
    public static boolean isValidPersonName(String value) {
        String name = normalizeSpaces(value);
        return name.length() >= 3 && name.length() <= 60 && hasOnlyPersonNameChars(name);
    }

    /** Indica si el texto contiene al menos una letra. */
    public static boolean hasLetter(String value) {
        String name = normalizeSpaces(value);
        return name.codePoints().anyMatch(Character::isLetter);
    }
}

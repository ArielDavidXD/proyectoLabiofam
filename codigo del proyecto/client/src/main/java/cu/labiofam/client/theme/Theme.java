package cu.labiofam.client.theme;

import java.awt.Color;
import java.awt.Font;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

public final class Theme {
    private Theme() {}

    // Colores oficiales según especificación (Sección 5.1)
    public static final Color BLUE_PRIMARY = new Color(0x10, 0x00, 0xA0);    // #1000A0 Azul LABIOFAM
    public static final Color YELLOW_ACCENT = new Color(0xF0, 0xD0, 0x00);   // #F0D000 Amarillo LABIOFAM
    public static final Color TEXT_PRIMARY = new Color(0x1A, 0x1A, 0x1A);    // #1A1A1A
    public static final Color TEXT_SECONDARY = new Color(0x55, 0x55, 0x55);  // #555555
    public static final Color BG_MAIN = new Color(0xF7, 0xF7, 0xFA);         // #F7F7FA Fondo general
    public static final Color WHITE = Color.WHITE;                           // #FFFFFF
    public static final Color LIGHT_BLUE = new Color(0xE7, 0xE5, 0xF7);      // #E7E5F7
    public static final Color LIGHT_YELLOW = new Color(0xFF, 0xF6, 0xC2);    // #FFF6C2
    public static final Color LIGHT_ORANGE = new Color(0xFF, 0xEE, 0xD2);    // #FFEED2 (Atípico)
    public static final Color OCHRE = new Color(0x6B, 0x54, 0x00);           // #6B5400 Texto ocre
    public static final Color GREEN_TEXT = new Color(0x1B, 0x5E, 0x20);      // #1B5E20
    public static final Color GREEN_BG = new Color(0xE8, 0xF5, 0xE9);        // #E8F5E9
    public static final Color RED_TEXT = new Color(0xB7, 0x1C, 0x1C);        // #B71C1C
    public static final Color RED_BG = new Color(0xFD, 0xEC, 0xEA);          // #FDECEA
    public static final Color GRAY_BORDER = new Color(0xD0, 0xD0, 0xD5);
    public static final Color GRAY_INACTIVE = new Color(0x88, 0x88, 0x88);

    // Tipografía estándar del sistema
    public static final Font FONT_SYSTEM_NAME = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_LABEL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_TABLE_HEADER = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_HINT = new Font("Segoe UI", Font.PLAIN, 12);

    // Bordes
    public static final Border BORDER_DEFAULT = BorderFactory.createLineBorder(GRAY_BORDER, 1);
    public static final Border BORDER_ERROR = BorderFactory.createLineBorder(RED_TEXT, 2);
    public static final Border BORDER_FIELD_PADDING = BorderFactory.createCompoundBorder(
        BORDER_DEFAULT, BorderFactory.createEmptyBorder(6, 8, 6, 8)
    );
    public static final Border BORDER_FIELD_ERROR_PADDING = BorderFactory.createCompoundBorder(
        BORDER_ERROR, BorderFactory.createEmptyBorder(5, 7, 5, 7)
    );

    // Formateador numérico: coma decimal y espacio como separador de miles (ej: 1 560,00)
    public static DecimalFormat numberFormat(int decimals) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(' ');
        String pattern = "#,##0" + (decimals > 0 ? "." + "0".repeat(decimals) : "");
        return new DecimalFormat(pattern, symbols);
    }

    public static String formatNumber(Object val, int decimals) {
        if (val == null) return "—";
        try {
            double d = Double.parseDouble(val.toString().replace(',', '.'));
            return numberFormat(decimals).format(d);
        } catch (Exception e) {
            return val.toString();
        }
    }
}

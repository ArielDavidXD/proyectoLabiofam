package cu.labiofam.server.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Implementación única de las fórmulas CU-07 para comparación, reportes y avisos. */
public final class PlanCalculator {
    public enum Kind { PRODUCCION, AGUA }
    public enum State { CUMPLIDO, INCUMPLIDO, DENTRO_DE_LA_META, EXCEDIDO, SIN_META, SIN_DATOS }
    public record Result(BigDecimal periodTarget, BigDecimal deviation, BigDecimal compliancePercent, State state) { }
    private static final MathContext CALCULATION_PRECISION = MathContext.DECIMAL128;

    public Result calculate(Kind kind, BigDecimal actual, BigDecimal annualTarget, int month,
                            boolean hasTarget, boolean hasApprovedData) {
        if (!hasTarget) return new Result(null, null, null, State.SIN_META);
        if (!hasApprovedData) return new Result(null, null, null, State.SIN_DATOS);
        if (kind == null || actual == null || annualTarget == null || month < 1 || month > 12
                || actual.signum() < 0 || annualTarget.signum() < 0) {
            throw new IllegalArgumentException("Los datos de CU-07 no son válidos.");
        }
        BigDecimal target = annualTarget.multiply(BigDecimal.valueOf(month)).divide(BigDecimal.valueOf(12), CALCULATION_PRECISION);
        if (target.signum() == 0) {
            throw new IllegalArgumentException("La meta del período debe ser mayor que cero para calcular el cumplimiento.");
        }
        BigDecimal deviation = actual.subtract(target);
        BigDecimal compliance = actual.divide(target, CALCULATION_PRECISION).multiply(BigDecimal.valueOf(100));
        State state = kind == Kind.PRODUCCION
                ? (compliance.compareTo(BigDecimal.valueOf(100)) >= 0 ? State.CUMPLIDO : State.INCUMPLIDO)
                : (actual.compareTo(target) <= 0 ? State.DENTRO_DE_LA_META : State.EXCEDIDO);
        return new Result(target, deviation, compliance, state);
    }

    /** Redondea solo el valor mostrado, con la convención decimal indicada en el documento. */
    public BigDecimal forDisplay(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}

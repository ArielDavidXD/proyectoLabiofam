package cu.labiofam.server.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PlanCalculatorTest {
    private final PlanCalculator calculator = new PlanCalculator();

    @Test void calculatesProductionExampleFromRequirements() {
        var result = calculator.calculate(PlanCalculator.Kind.PRODUCCION, new BigDecimal("45.00"), new BigDecimal("105.00"), 6, true, true);
        assertNumericEquals("52.50", result.periodTarget());
        assertNumericEquals("-7.50", result.deviation());
        assertNumericEquals("85.71428571428571428571428571428571", result.compliancePercent());
        assertEquals(PlanCalculator.State.INCUMPLIDO, result.state());
        assertEquals(new BigDecimal("85.71"), calculator.forDisplay(result.compliancePercent()));
    }

    @Test void calculatesWaterExampleFromRequirements() {
        var result = calculator.calculate(PlanCalculator.Kind.AGUA, new BigDecimal("6.20"), new BigDecimal("14.00"), 5, true, true);
        assertNumericEquals("5.833333333333333333333333333333333", result.periodTarget());
        assertNumericEquals("0.366666666666666666666666666666667", result.deviation());
        assertNumericEquals("106.2857142857142857142857142857143", result.compliancePercent());
        assertEquals(PlanCalculator.State.EXCEDIDO, result.state());
    }

    @Test void returnsMissingTargetOrDataWithoutInventingResults() {
        var noTarget = calculator.calculate(PlanCalculator.Kind.AGUA, BigDecimal.ONE, null, 1, false, true);
        var noData = calculator.calculate(PlanCalculator.Kind.AGUA, null, BigDecimal.ONE, 1, true, false);
        assertEquals(PlanCalculator.State.SIN_META, noTarget.state());
        assertNull(noTarget.periodTarget());
        assertEquals(PlanCalculator.State.SIN_DATOS, noData.state());
    }

    private void assertNumericEquals(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}

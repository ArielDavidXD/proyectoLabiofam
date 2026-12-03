package cu.labiofam.server.service;

import cu.labiofam.server.dao.PartDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import java.util.Map;
import java.time.YearMonth;
import static org.junit.jupiter.api.Assertions.*;

class PartServiceTest {
    private final PartService service = new PartService(new PartDao());
    @Test void rejectsUnfinishedMonthBeforeDatabaseAccess() {
        YearMonth current = YearMonth.now();
        Assumptions.assumeTrue(current.getYear() >= 2021 && current.getYear() <= 2030,
                "La prueba requiere un año dentro del rango admitido por la aplicación.");
        var error=assertThrows(IllegalArgumentException.class,()->service.save(1,1,Map.of("year",current.getYear(),"month",current.getMonthValue(),"waterM3",0),true));
        assertEquals("Solo se pueden informar meses ya terminados.",error.getMessage());
    }
    @Test void rejectsAmountsWithMoreThanTwoDecimals() {
        YearMonth completed = YearMonth.now().minusMonths(1);
        Assumptions.assumeTrue(completed.getYear() >= 2021 && completed.getYear() <= 2030,
                "La prueba requiere un mes terminado dentro del rango admitido por la aplicación.");
        var error=assertThrows(IllegalArgumentException.class,()->service.save(1,1,Map.of("year",completed.getYear(),"month",completed.getMonthValue(),"waterM3","1.234"),true));
        assertEquals("El agua consumida admite hasta 2 decimales.",error.getMessage());
    }
}

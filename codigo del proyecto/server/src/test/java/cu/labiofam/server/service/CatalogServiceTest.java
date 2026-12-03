package cu.labiofam.server.service;

import cu.labiofam.server.dao.CatalogDao;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CatalogServiceTest {
    private final CatalogService service = new CatalogService(new CatalogDao());

    @Test void rejectsRemovedCatalogTypeBeforeReachingDatabase() {
        var error = assertThrows(IllegalArgumentException.class, () -> service.create("grupos-agua", Map.of("nombre", "AB")));
        assertEquals("Tipo de catálogo inválido.", error.getMessage());
    }

    @Test void validatesProductUnitAndPrice() {
        var noUnit = assertThrows(IllegalArgumentException.class, () -> service.create("productos", Map.of("nombre", "Producto válido", "unidad", "litros", "origen", "Producción local", "precio", "2.5000")));
        assertEquals("Seleccione una unidad válida.", noUnit.getMessage());
        var badPrice = assertThrows(IllegalArgumentException.class, () -> service.create("productos", Map.of("nombre", "Producto válido", "unidad", "kg", "origen", "Producción local", "precio", "1.23456")));
        assertEquals("El precio unitario admite hasta 4 decimales.", badPrice.getMessage());
    }

    @Test void rejectsCatalogNameWithoutLetters() {
        var error = assertThrows(IllegalArgumentException.class, () -> service.create("productos",
            Map.of("nombre", "123", "unidad", "kg", "origen", "Producción local", "precio", "2.5000")));
        assertEquals("El nombre debe contener al menos una letra.", error.getMessage());
    }

    @Test void rejectsCenterWithoutProducts() {
        var error = assertThrows(IllegalArgumentException.class, () -> service.create("centros",
            Map.of("nombre", "Centro válido", "tipo_unidad_productiva", "CREE", "producto_ids", java.util.List.of())));
        assertEquals("Seleccione al menos un producto que fabrique el centro.", error.getMessage());
    }
}

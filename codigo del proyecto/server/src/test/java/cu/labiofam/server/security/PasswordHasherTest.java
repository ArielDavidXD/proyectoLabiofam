package cu.labiofam.server.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {
    @Test void hashesWithIndependentSaltAndChecksPassword() {
        String first = PasswordHasher.hash("clave-segura");
        String second = PasswordHasher.hash("clave-segura");
        assertNotEquals(first, second);
        assertTrue(PasswordHasher.verify("clave-segura", first));
        assertFalse(PasswordHasher.verify("otra-clave", first));
    }
}

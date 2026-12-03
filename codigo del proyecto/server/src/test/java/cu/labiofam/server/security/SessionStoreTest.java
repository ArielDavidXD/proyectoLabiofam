package cu.labiofam.server.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SessionStoreTest {
    @Test void createsFindsAndRemovesSession() {
        SessionStore store = new SessionStore();
        String token = store.create(7, "ana", "Ana Pérez", "DIRECTIVO");
        assertEquals("DIRECTIVO", store.find(token).role());
        store.remove(token);
        assertNull(store.find(token));
    }
}

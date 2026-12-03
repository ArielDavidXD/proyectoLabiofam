package cu.labiofam.server.security;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Sesiones de acceso en memoria con vencimiento de ocho horas. */
public final class SessionStore {
    public record Session(long userId, String username, String fullName, String role, Long centerId, Instant expiresAt) { }
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    public String create(long userId, String username, String fullName, String role) {
        return create(userId, username, fullName, role, null);
    }
    public String create(long userId, String username, String fullName, String role, Long centerId) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, new Session(userId, username, fullName, role, centerId, Instant.now().plusSeconds(8 * 60 * 60)));
        return token;
    }
    public Session find(String token) {
        Session session = sessions.get(token);
        if (session != null && session.expiresAt().isBefore(Instant.now())) { sessions.remove(token); return null; }
        return session;
    }
    public void remove(String token) { sessions.remove(token); }
}

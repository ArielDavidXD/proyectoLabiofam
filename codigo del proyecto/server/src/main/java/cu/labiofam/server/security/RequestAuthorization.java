package cu.labiofam.server.security;

import com.sun.net.httpserver.HttpExchange;
import java.util.Set;

/** Extrae la sesión Bearer y exige uno de los roles indicados antes de usar una ruta. */
public final class RequestAuthorization {
    private final SessionStore sessions;
    public RequestAuthorization(SessionStore sessions) { this.sessions = sessions; }
    public SessionStore.Session findSession(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : "";
        return sessions.find(token);
    }
    public boolean allows(SessionStore.Session session, Set<String> roles) { return session != null && roles.contains(session.role()); }
}

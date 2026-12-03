package cu.labiofam.client.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JavaType;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.List;

public class ApiClient {
    private static final ApiClient INSTANCE = new ApiClient();
    public static ApiClient getInstance() { return INSTANCE; }

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(4))
        .build();
    private final ObjectMapper json = new ObjectMapper();
    private String baseUrl = System.getenv().getOrDefault("LABIOFAM_API_URL", "http://localhost:8080");

    private String token;
    private String username;
    private String fullName;
    private String role;
    private Long centerId;
    private String centerName;

    public static class NoConnectionException extends Exception {
        public NoConnectionException(Throwable cause) { super("Sin conexión con el servidor", cause); }
    }

    public static class ApiException extends Exception {
        private final int statusCode;
        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
        public int getStatusCode() { return statusCode; }
    }

    public void setBaseUrl(String url) { this.baseUrl = url; }
    public String getBaseUrl() { return baseUrl; }

    public String getToken() { return token; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public Long getCenterId() { return centerId; }
    public String getCenterName() { return centerName; }

    public boolean hasSession() { return token != null && !token.isBlank(); }

    public void clearSession() {
        token = null;
        username = null;
        fullName = null;
        role = null;
        centerId = null;
        centerName = null;
    }

    public boolean checkAdminExists() throws NoConnectionException, ApiException {
        Map<String, Object> resp = get("/api/setup/status");
        Object val = resp.get("administratorExists");
        return val != null && Boolean.parseBoolean(val.toString());
    }

    public void createInitialAdmin(String fullName, String username, String password) throws NoConnectionException, ApiException {
        post("/api/setup/admin", Map.of("fullName", fullName, "username", username, "password", password));
    }

    public Map<String, Object> login(String username, String password) throws NoConnectionException, ApiException {
        Map<String, Object> resp = post("/api/auth/login", Map.of("username", username, "password", password));
        this.token = (String) resp.get("token");
        this.username = (String) resp.get("username");
        this.fullName = (String) resp.get("fullName");
        this.role = (String) resp.get("role");
        Object cid = resp.get("centerId");
        this.centerId = (cid instanceof Number) ? ((Number) cid).longValue() : null;
        this.centerName = (String) resp.get("centerName");
        return resp;
    }

    public Map<String, Object> getPendingSummary() throws NoConnectionException, ApiException {
        return get("/api/auth/summary");
    }

    public Map<String, Object> get(String endpoint) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "GET", null), new TypeReference<Map<String, Object>>() {});
    }

    public List<Map<String, Object>> getList(String endpoint) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "GET", null), new TypeReference<List<Map<String, Object>>>() {});
    }

    public <T> List<T> getList(String endpoint, Class<T> elementType) throws NoConnectionException, ApiException {
        JavaType listType = json.getTypeFactory().constructCollectionType(List.class, elementType);
        return sendJson(buildRequest(endpoint, "GET", null), listType);
    }

    public <T> T get(String endpoint, Class<T> responseType) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "GET", null), json.constructType(responseType));
    }

    public Map<String, Object> post(String endpoint, Object body) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "POST", body), new TypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> put(String endpoint, Object body) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "PUT", body), new TypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> patch(String endpoint, Object body) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "PATCH", body), new TypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> delete(String endpoint) throws NoConnectionException, ApiException {
        return sendJson(buildRequest(endpoint, "DELETE", null), new TypeReference<Map<String, Object>>() {});
    }

    private HttpRequest buildRequest(String endpoint, String method, Object body) {
        String fullUrl = baseUrl + (endpoint.startsWith("/") ? endpoint : "/" + endpoint);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(fullUrl))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/json");

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        HttpRequest.BodyPublisher publisher;
        if (body != null) {
            try {
                byte[] bytes = json.writeValueAsBytes(body);
                publisher = HttpRequest.BodyPublishers.ofByteArray(bytes);
                builder.header("Content-Type", "application/json; charset=utf-8");
            } catch (Exception e) {
                publisher = HttpRequest.BodyPublishers.noBody();
            }
        } else {
            publisher = HttpRequest.BodyPublishers.noBody();
        }

        builder.method(method, publisher);
        return builder.build();
    }

    private <T> T sendJson(HttpRequest request, TypeReference<T> typeRef) throws NoConnectionException, ApiException {
        return sendJson(request, json.getTypeFactory().constructType(typeRef.getType()));
    }

    private <T> T sendJson(HttpRequest request, JavaType responseType) throws NoConnectionException, ApiException {
        try {
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            int status = response.statusCode();
            byte[] body = response.body();

            if (status >= 200 && status < 300) {
                if (body == null || body.length == 0) return null;
                return json.readValue(body, responseType);
            }

            String msg = "Error en el servidor (" + status + ")";
            try {
                if (body != null && body.length > 0) {
                    Map<String, Object> errMap = json.readValue(body, new TypeReference<Map<String, Object>>() {});
                    if (errMap.containsKey("message")) {
                        msg = errMap.get("message").toString();
                    }
                }
            } catch (Exception ignored) {}

            throw new ApiException(status, msg);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new NoConnectionException(e);
        }
    }
}

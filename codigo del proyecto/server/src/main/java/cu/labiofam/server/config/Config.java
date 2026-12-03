package cu.labiofam.server.config;

public final class Config {
    private Config() { }
    public static String value(String key, String fallback) { return System.getenv().getOrDefault(key, fallback); }
}

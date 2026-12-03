package cu.labiofam.server.tools;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Prepara la base de datos local sin depender de psql.
 *
 * Se ejecuta desde los scripts de arranque cuando el cluster ya esta creado.
 * Crea el rol y la base si faltan, aplica el esquema y carga los datos de
 * ejemplo solo cuando la base esta vacia. Es seguro ejecutarlo varias veces.
 */
public final class PrepararBase {
    private static final String DB_NAME = "labiofam";
    private static final String DB_USER = "labiofam";
    private static final String DB_PASSWORD = "labiofam";

    private PrepararBase() { }

    public static void main(String[] args) throws Exception {
        String host = env("LABIOFAM_PG_HOST", "127.0.0.1");
        String port = env("LABIOFAM_PG_PORT", "5433");
        String base = "jdbc:postgresql://" + host + ":" + port + "/";

        prepararRolYBase(base);

        try (Connection db = DriverManager.getConnection(
                base + DB_NAME + "?preferQueryMode=simple", DB_USER, DB_PASSWORD)) {
            if (!existe(db, "SELECT 1 FROM information_schema.tables "
                    + "WHERE table_schema='public' AND table_name='usuario'")) {
                ejecutarArchivo(db, "database/schema/001-initial.sql");
                System.out.println("[OK] Tablas creadas.");
            }
            boolean hayProductos = existe(db, "SELECT 1 FROM information_schema.tables "
                    + "WHERE table_schema='public' AND table_name='producto'");
            if (hayProductos && !existe(db, "SELECT 1 FROM producto LIMIT 1")) {
                ejecutarArchivo(db, "database/seed.sql");
                System.out.println("[OK] Datos de ejemplo cargados.");
            }
            System.out.println("[OK] Base de datos lista.");
        }
    }

    private static void prepararRolYBase(String base) throws SQLException {
        Connection admin = null;
        try {
            admin = DriverManager.getConnection(base + "postgres?preferQueryMode=simple", "postgres", "");
            if (!existe(admin, "SELECT 1 FROM pg_roles WHERE rolname='" + DB_USER + "'")) {
                ejecutar(admin, "CREATE ROLE " + DB_USER + " LOGIN PASSWORD '" + DB_PASSWORD + "'");
                System.out.println("[OK] Rol " + DB_USER + " creado.");
            }
            if (!existe(admin, "SELECT 1 FROM pg_database WHERE datname='" + DB_NAME + "'")) {
                ejecutar(admin, "CREATE DATABASE " + DB_NAME + " OWNER " + DB_USER);
                System.out.println("[OK] Base de datos " + DB_NAME + " creada.");
            }
        } catch (SQLException ex) {
            // Si el cluster ya existia con otra configuracion, puede que el rol
            // labiofam y la base ya esten creados. Se intenta continuar con ellos.
            System.out.println("[AVISO] No se pudo conectar como postgres: " + ex.getMessage());
        } finally {
            if (admin != null) {
                try { admin.close(); } catch (SQLException ignored) { }
            }
        }
    }

    private static boolean existe(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            return r.next();
        }
    }

    private static void ejecutar(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static void ejecutarArchivo(Connection c, String ruta) throws Exception {
        Path archivo = Paths.get(ruta);
        if (!Files.isRegularFile(archivo)) {
            throw new IllegalStateException("No se encontro el archivo " + ruta);
        }
        String sql = Files.readString(archivo, StandardCharsets.UTF_8);
        ejecutar(c, sql);
    }

    private static String env(String nombre, String defecto) {
        String valor = System.getenv(nombre);
        return valor == null || valor.isBlank() ? defecto : valor;
    }
}

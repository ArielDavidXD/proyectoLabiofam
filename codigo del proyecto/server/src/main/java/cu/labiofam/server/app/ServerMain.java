package cu.labiofam.server.app;

import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import cu.labiofam.server.db.Database;
import cu.labiofam.server.security.PasswordHasher;
import cu.labiofam.server.config.Config;
import cu.labiofam.shared.validation.TextRules;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.Map;
import java.util.Set;
import java.util.List;
import cu.labiofam.server.security.SessionStore;
import cu.labiofam.server.security.RequestAuthorization;
import cu.labiofam.server.dao.CatalogDao;
import cu.labiofam.server.service.CatalogService;
import cu.labiofam.server.dao.PartDao;
import cu.labiofam.server.service.PartService;
import cu.labiofam.server.dao.ReviewDao;
import cu.labiofam.server.service.ReviewService;
import cu.labiofam.server.dao.UserDao;
import cu.labiofam.server.service.UserService;
import cu.labiofam.server.dao.NotificationDao;
import cu.labiofam.server.service.NotificationService;
import cu.labiofam.server.dao.PlanDao;
import cu.labiofam.server.service.PlanService;
import cu.labiofam.server.dao.ReportDao;
import cu.labiofam.server.service.ReportService;

public class ServerMain {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final SessionStore SESSIONS = new SessionStore();
    private static final RequestAuthorization AUTHORIZATION = new RequestAuthorization(SESSIONS);
    private static final CatalogService CATALOG = new CatalogService(new CatalogDao());
    private static final PartService PARTS = new PartService(new PartDao());
    private static final ReviewService REVIEWS = new ReviewService(new ReviewDao());
    private static final UserService USERS = new UserService(new UserDao());
    private static final NotificationService NOTIFICATIONS = new NotificationService(new NotificationDao());
    private static final PlanService PLANS = new PlanService(new PlanDao());
    private static final ReportService REPORTS = new ReportService(new ReportDao(), PLANS);

    public static void main(String[] args) throws Exception {
        registrarPid();
        int port = Integer.parseInt(Config.value("LABIOFAM_PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/setup/status", exchange -> {
            try { reply(exchange, 200, Map.of("administratorExists", administratorExists())); }
            catch (SQLException ex) { reply(exchange, 503, Map.of("message", "No fue posible conectar con la base de datos.")); }
        });

        server.createContext("/api/auth/login", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod())) { reply(exchange, 405, Map.of("message", "Método no permitido.")); return; }
            try {
                Map<?,?> input = JSON.readValue(exchange.getRequestBody(), Map.class);
                String username = value(input, "username"), password = value(input, "password");
                try (Connection c = Database.connect(); PreparedStatement p = c.prepareStatement(
                    "SELECT u.id, u.usuario, u.nombre_completo, u.contrasena_hash, u.rol, u.centro_id, u.activo, ce.activo AS centro_activo, ce.nombre AS centro_nombre " +
                    "FROM usuario u LEFT JOIN centro ce ON ce.id=u.centro_id WHERE u.usuario=?")) {
                    p.setString(1, username);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next() || !PasswordHasher.verify(password, rs.getString("contrasena_hash"))) {
                            reply(exchange, 401, Map.of("message", "Usuario o contraseña incorrectos."));
                            return;
                        }
                        if (!rs.getBoolean("activo")) {
                            reply(exchange, 403, Map.of("message", "Su cuenta está desactivada. Comuníquese con el administrador."));
                            return;
                        }
                        String role = rs.getString("rol");
                        Long centerId = rs.getObject("centro_id", Long.class);
                        String centerName = rs.getString("centro_nombre");
                        if ("RESPONSABLE_CENTRO".equals(role)) {
                            Boolean centerActive = rs.getObject("centro_activo", Boolean.class);
                            if (centerId == null || centerActive == null || !centerActive) {
                                reply(exchange, 403, Map.of("message", "Su cuenta no tiene un centro activo asignado. Comuníquese con el administrador."));
                                return;
                            }
                        }
                        String token = SESSIONS.create(rs.getLong("id"), rs.getString("usuario"), rs.getString("nombre_completo"), role, centerId);
                        reply(exchange, 200, Map.of(
                            "token", token,
                            "username", rs.getString("usuario"),
                            "fullName", rs.getString("nombre_completo"),
                            "role", role,
                            "centerId", centerId == null ? 0 : centerId,
                            "centerName", centerName == null ? "" : centerName
                        ));
                    }
                }
            } catch(Exception ex) { reply(exchange, 500, Map.of("message", "No fue posible iniciar sesión. Intente nuevamente.")); }
        });

        server.createContext("/api/auth/summary", exchange -> {
            SessionStore.Session session = AUTHORIZATION.findSession(exchange);
            if (session == null) { reply(exchange, 401, Map.of("message", "No hay una sesión válida.")); return; }
            try (Connection c = Database.connect()) {
                String role = session.role();
                String summary = "";
                int unreadNotifs = 0;
                if ("RESPONSABLE_CENTRO".equals(role) && session.centerId() != null) {
                    int reqs = 0, returns = 0;
                    try (PreparedStatement s = c.prepareStatement("SELECT count(*) FROM solicitud WHERE centro_id=? AND estado='PENDIENTE'")) {
                        s.setLong(1, session.centerId());
                        try (ResultSet r = s.executeQuery()) { if (r.next()) reqs = r.getInt(1); }
                    }
                    try (PreparedStatement s = c.prepareStatement("SELECT count(*) FROM parte WHERE centro_id=? AND estado='DEVUELTO'")) {
                        s.setLong(1, session.centerId());
                        try (ResultSet r = s.executeQuery()) { if (r.next()) returns = r.getInt(1); }
                    }
                    if (reqs == 0 && returns == 0) {
                        summary = "No tiene tareas pendientes.";
                    } else {
                        String reqStr = reqs == 1 ? "1 solicitud pendiente" : reqs + " solicitudes pendientes";
                        String retStr = returns == 1 ? "1 parte devuelto" : returns + " partes devueltos";
                        summary = "Tiene " + reqStr + " y " + retStr + ".";
                    }
                } else if ("ESPECIALISTA_PRODUCCION".equals(role)) {
                    int sent = 0;
                    try (PreparedStatement s = c.prepareStatement("SELECT count(*) FROM parte WHERE estado='ENVIADO'")) {
                        try (ResultSet r = s.executeQuery()) { if (r.next()) sent = r.getInt(1); }
                    }
                    if (sent == 0) {
                        summary = "No tiene tareas pendientes.";
                    } else {
                        summary = sent == 1 ? "Tiene 1 parte enviado pendiente de revisión." : "Tiene " + sent + " partes enviados pendientes de revisión.";
                    }
                } else if ("DIRECTIVO".equals(role)) {
                    try (PreparedStatement s = c.prepareStatement("SELECT count(*) FROM notificacion WHERE leida=false")) {
                        try (ResultSet r = s.executeQuery()) { if (r.next()) unreadNotifs = r.getInt(1); }
                    }
                    if (unreadNotifs == 0) {
                        summary = "No tiene tareas pendientes.";
                    } else {
                        summary = unreadNotifs == 1 ? "Tiene 1 notificación de desviación sin leer." : "Tiene " + unreadNotifs + " notificaciones de desviación sin leer.";
                    }
                } else {
                    summary = "Seleccione una opción del menú.";
                }
                reply(exchange, 200, Map.of("summary", summary, "unreadNotifications", unreadNotifs));
            } catch (Exception ex) {
                reply(exchange, 500, Map.of("message", "Error al obtener resumen de pendientes."));
            }
        });

        server.createContext("/api/catalog/", ServerMain::handleCatalog);
        server.createContext("/api/parts", ServerMain::handleParts);
        server.createContext("/api/review/", ServerMain::handleReview);
        server.createContext("/api/users", ServerMain::handleUsers);
        server.createContext("/api/notifications", ServerMain::handleNotifications);
        server.createContext("/api/targets/", ServerMain::handleTargets);
        server.createContext("/api/comparisons", ServerMain::handleComparisons);
        server.createContext("/api/reports", ServerMain::handleReports);

        server.createContext("/api/setup/admin", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod())) { reply(exchange, 405, Map.of("message", "Método no permitido.")); return; }
            try {
                Map<?,?> input = JSON.readValue(exchange.getRequestBody(), Map.class);
                String fullName = TextRules.normalizeSpaces(value(input, "fullName")); String username = value(input, "username"); String password = value(input, "password");
                if (!TextRules.isValidPersonName(fullName) || !username.matches("[a-z0-9._]{3,30}") || password.length()<6 || password.length()>30) { reply(exchange, 400, Map.of("message", "Revise los datos de la cuenta.")); return; }
                try (Connection c=Database.connect()) { c.setAutoCommit(false); try (Statement lock=c.createStatement()) { lock.execute("LOCK TABLE usuario IN EXCLUSIVE MODE"); }
                    try (PreparedStatement check=c.prepareStatement("SELECT 1 FROM usuario WHERE rol='ADMINISTRADOR' LIMIT 1"); ResultSet rs=check.executeQuery()) { if(rs.next()){c.rollback();reply(exchange,409,Map.of("message","Ya existe un administrador. Inicie sesión."));return;} }
                    try(PreparedStatement insert=c.prepareStatement("INSERT INTO usuario(nombre_completo,usuario,contrasena_hash,rol,activo) VALUES (?,?,?,'ADMINISTRADOR',true)")){insert.setString(1,fullName);insert.setString(2,username);insert.setString(3,PasswordHasher.hash(password));insert.executeUpdate();} c.commit();
                } reply(exchange,201,Map.of("message","Cuenta de administrador creada. Inicie sesión."));
            } catch(SQLException ex) {
                if("23505".equals(ex.getSQLState())) reply(exchange,409,Map.of("message","Ya existe un usuario con ese nombre de usuario."));
                else reply(exchange,500,Map.of("message","No fue posible crear la cuenta. Intente nuevamente."));
            } catch(Exception ex) { reply(exchange,500,Map.of("message","No fue posible crear la cuenta. Intente nuevamente.")); }
        });

        server.start();
        System.out.println("Servidor LABIOFAM escuchando en puerto " + server.getAddress().getPort());
    }

    /** Guarda el PID para que los scripts puedan detener este servidor. */
    private static void registrarPid() {
        try {
            Path logs = Paths.get("logs");
            Files.createDirectories(logs);
            Path pid = logs.resolve("servidor.pid");
            Files.writeString(pid, Long.toString(ProcessHandle.current().pid()));
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try { Files.deleteIfExists(pid); } catch (Exception ignored) { }
            }));
        } catch (Exception ignored) {
            // El servidor funciona igual aunque no se pueda escribir el PID.
        }
    }

    private static boolean administratorExists() throws SQLException {
        try(Connection c=Database.connect(); PreparedStatement p=c.prepareStatement("SELECT 1 FROM usuario WHERE rol='ADMINISTRADOR' LIMIT 1");ResultSet r=p.executeQuery()){return r.next();}
    }

    private static String value(Map<?,?> values, String key) { Object value = values.get(key); return value == null ? "" : value.toString(); }

    private static void handleCatalog(com.sun.net.httpserver.HttpExchange exchange) throws java.io.IOException {
        SessionStore.Session session = AUTHORIZATION.findSession(exchange);
        if (session == null) { reply(exchange, 401, Map.of("message", "No hay una sesión válida.")); return; }
        if (!AUTHORIZATION.allows(session, java.util.Set.of("ESPECIALISTA_PRODUCCION"))) { reply(exchange, 403, Map.of("message", "No tiene permiso para gestionar catálogos.")); return; }
        String[] parts = exchange.getRequestURI().getPath().split("/");
        if (parts.length < 4 || parts.length > 6) { reply(exchange, 404, Map.of("message", "Ruta de catálogo no encontrada.")); return; }
        String kind = parts[3];
        try {
            String method = exchange.getRequestMethod();
            if (parts.length == 4 && method.equals("GET")) { reply(exchange, 200, CATALOG.list(kind)); return; }
            if (parts.length == 4 && method.equals("POST")) { CATALOG.create(kind, JSON.readValue(exchange.getRequestBody(), Map.class)); reply(exchange, 201, Map.of("message", "Elemento guardado correctamente.")); return; }
            if (parts.length == 5 && method.equals("PUT")) { CATALOG.update(kind, Long.parseLong(parts[4]), JSON.readValue(exchange.getRequestBody(), Map.class)); reply(exchange, 200, Map.of("message", "Elemento modificado correctamente.")); return; }
            if (parts.length == 6 && parts[5].equals("active") && method.equals("PATCH")) {
                Map<?,?> request = JSON.readValue(exchange.getRequestBody(), Map.class);
                CATALOG.setActive(kind, Long.parseLong(parts[4]), Boolean.parseBoolean(value(request, "active")));
                reply(exchange, 200, Map.of("message", "Estado del elemento actualizado correctamente.")); return;
            }
            reply(exchange, 405, Map.of("message", "Método no permitido."));
        } catch (IllegalArgumentException ex) { reply(exchange, 400, Map.of("message", ex.getMessage())); }
        catch (SQLException ex) { ex.printStackTrace(); reply(exchange, "23505".equals(ex.getSQLState()) ? 409 : 500, Map.of("message", "No fue posible guardar el cambio. Intente nuevamente.")); }
        catch (Exception ex) { ex.printStackTrace(); reply(exchange, 500, Map.of("message", "No fue posible guardar el cambio. Intente nuevamente.")); }
    }

    private static void handleParts(com.sun.net.httpserver.HttpExchange exchange) throws java.io.IOException {
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);
        if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}
        if(!AUTHORIZATION.allows(session,java.util.Set.of("RESPONSABLE_CENTRO"))||session.centerId()==null){reply(exchange,403,Map.of("message","No tiene permiso para gestionar los partes de este centro."));return;}
        String[] path=exchange.getRequestURI().getPath().split("/");String method=exchange.getRequestMethod();
        try {
            if(path.length==3&&method.equals("GET")){
                String query=exchange.getRequestURI().getRawQuery();int year=java.time.LocalDate.now().getYear();
                if(query!=null)for(String pair:query.split("&")){String[] kv=pair.split("=",2);if(kv[0].equals("year")&&kv.length==2)year=Integer.parseInt(kv[1]);}
                reply(exchange,200,PARTS.list(session.centerId(),year));return;
            }
            if(path.length==4&&path[3].equals("products")&&method.equals("GET")){reply(exchange,200,PARTS.products(session.centerId()));return;}
            if(path.length==4&&path[3].equals("pending-requests")&&method.equals("GET")){reply(exchange,200,PARTS.pendingRequests(session.centerId()));return;}
            if(path.length==4&&method.equals("DELETE")){Map<String,String> q=query(exchange.getRequestURI().getRawQuery());int version=Integer.parseInt(q.getOrDefault("version","-1"));PARTS.deleteDraft(session.centerId(),Long.parseLong(path[3]),version);reply(exchange,200,Map.of("message","Borrador eliminado correctamente."));return;}
            if(path.length==4&&method.equals("GET")){Map<String,Object> part=PARTS.get(session.centerId(),Long.parseLong(path[3]));if(part==null){reply(exchange,404,Map.of("message","No se encontró el parte."));return;}reply(exchange,200,part);return;}
            if(path.length==4&&method.equals("POST")&&(path[3].equals("draft")||path[3].equals("send"))){boolean submit=path[3].equals("send");Map<?,?> request=JSON.readValue(exchange.getRequestBody(),Map.class);Map<String,Object> saved=PARTS.save(session.centerId(),session.userId(),request,submit);reply(exchange,200,Map.of("message",submit?"Parte enviado correctamente.":"Borrador guardado.","part",saved));return;}
            reply(exchange,405,Map.of("message","Método no permitido."));
        } catch(java.util.ConcurrentModificationException ex){reply(exchange,409,Map.of("message","El parte fue modificado por otra persona. Se mostrará su estado actual."));}
        catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}
        catch(SQLException ex){if("23505".equals(ex.getSQLState()))reply(exchange,409,Map.of("message","Ya existe un parte para ese período."));else reply(exchange,500,Map.of("message","No fue posible guardar el parte. Intente nuevamente."));}
        catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible guardar el parte. Intente nuevamente."));}
    }

    private static void handleReview(com.sun.net.httpserver.HttpExchange exchange)throws java.io.IOException{
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);
        if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}
        if(!AUTHORIZATION.allows(session,java.util.Set.of("ESPECIALISTA_PRODUCCION"))){reply(exchange,403,Map.of("message","No tiene permiso para revisar partes."));return;}
        String[] path=exchange.getRequestURI().getPath().split("/");String method=exchange.getRequestMethod();
        try{
            if(path.length==4&&path[3].equals("parts")&&method.equals("GET")){Map<String,String> q=query(exchange.getRequestURI().getRawQuery());int year=Integer.parseInt(q.getOrDefault("year",String.valueOf(java.time.LocalDate.now().getYear())));Integer month=q.containsKey("month")&&!q.get("month").equals("all")?Integer.valueOf(q.get("month")):null;Long center=q.containsKey("centerId")&&!q.get("centerId").equals("all")?Long.valueOf(q.get("centerId")):null;reply(exchange,200,REVIEWS.list(year,month,center,q.getOrDefault("state","ENVIADO")));return;}
            if(path.length==5&&path[3].equals("parts")&&method.equals("GET")){Map<String,Object> part=REVIEWS.get(Long.parseLong(path[4]));if(part==null){reply(exchange,404,Map.of("message","No se encontró el parte."));return;}reply(exchange,200,part);return;}
            if(path.length==6&&path[3].equals("parts")&&method.equals("POST")){String action=path[5].toUpperCase(java.util.Locale.ROOT);Map<?,?> body=JSON.readValue(exchange.getRequestBody(),Map.class);long partId=Long.parseLong(path[4]);REVIEWS.review(session.userId(),partId,action,value(body,"comment"));String message=switch(action){case "APROBAR"->"Parte aprobado correctamente.";case "DEVOLVER"->"Parte devuelto al centro.";default->"Parte reabierto y devuelto al centro.";};reply(exchange,200,Map.of("message",message,"notifications",action.equals("APROBAR")?REVIEWS.notificationsForPart(partId):java.util.List.of()));return;}
            if(path.length==4&&path[3].equals("follow-up")&&method.equals("GET")){Map<String,String> q=query(exchange.getRequestURI().getRawQuery());java.time.LocalDate lastMonth=java.time.LocalDate.now().minusMonths(1);int year=Integer.parseInt(q.getOrDefault("year",String.valueOf(lastMonth.getYear())));int month=Integer.parseInt(q.getOrDefault("month",String.valueOf(lastMonth.getMonthValue())));reply(exchange,200,REVIEWS.followUp(year,month));return;}
            if(path.length==4&&path[3].equals("requests")&&method.equals("POST")){Map<?,?> body=JSON.readValue(exchange.getRequestBody(),Map.class);REVIEWS.request(session.userId(),Long.parseLong(value(body,"centerId")),Integer.parseInt(value(body,"year")),Integer.parseInt(value(body,"month")));reply(exchange,201,Map.of("message","Solicitud enviada correctamente."));return;}
            reply(exchange,405,Map.of("message","Método no permitido."));
        }catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}
        catch(IllegalStateException ex){reply(exchange,409,Map.of("message",ex.getMessage()));}
        catch(SQLException ex){reply(exchange,"23505".equals(ex.getSQLState())?409:500,Map.of("message","No fue posible guardar el cambio. Intente nuevamente."));}
        catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible guardar el cambio. Intente nuevamente."));}
    }

    private static Map<String,String> query(String raw){
        Map<String,String> values=new java.util.HashMap<>();
        if(raw!=null)for(String pair:raw.split("&")){String[] kv=pair.split("=",2);if(kv.length==2)values.put(java.net.URLDecoder.decode(kv[0],java.nio.charset.StandardCharsets.UTF_8),java.net.URLDecoder.decode(kv[1],java.nio.charset.StandardCharsets.UTF_8));}
        return values;
    }

    /** CU-10 endpoints: only administrators can manage accounts. */
    private static void handleUsers(com.sun.net.httpserver.HttpExchange exchange) throws java.io.IOException {
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);
        if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}
        if(!AUTHORIZATION.allows(session,java.util.Set.of("ADMINISTRADOR"))){reply(exchange,403,Map.of("message","No tiene permiso para administrar usuarios."));return;}
        String[] path=exchange.getRequestURI().getPath().split("/");String method=exchange.getRequestMethod();
        try{
            if(path.length==3&&method.equals("GET")){reply(exchange,200,USERS.list());return;}
            if(path.length==3&&method.equals("POST")){USERS.create(JSON.readValue(exchange.getRequestBody(),Map.class));reply(exchange,201,Map.of("message","Usuario guardado correctamente."));return;}
            if(path.length==4&&path[3].equals("centers")&&method.equals("GET")){reply(exchange,200,USERS.centers());return;}
            if(path.length==4&&method.equals("PUT")){USERS.update(Long.parseLong(path[3]),JSON.readValue(exchange.getRequestBody(),Map.class));reply(exchange,200,Map.of("message","Usuario modificado correctamente."));return;}
            if(path.length==5&&path[4].equals("active")&&method.equals("PATCH")){Map<?,?> body=JSON.readValue(exchange.getRequestBody(),Map.class);USERS.setActive(Long.parseLong(path[3]),Boolean.parseBoolean(value(body,"active")));reply(exchange,200,Map.of("message","Estado del usuario actualizado correctamente."));return;}
            if(path.length==5&&path[4].equals("password")&&method.equals("PUT")){USERS.resetPassword(Long.parseLong(path[3]),JSON.readValue(exchange.getRequestBody(),Map.class));reply(exchange,200,Map.of("message","Contraseña restablecida correctamente."));return;}
            reply(exchange,405,Map.of("message","Método no permitido."));
        }catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}
        catch(SQLException ex){ex.printStackTrace();reply(exchange,"23505".equals(ex.getSQLState())?409:500,Map.of("message","No fue posible guardar el cambio. Intente nuevamente."));}
        catch(Exception ex){ex.printStackTrace();reply(exchange,500,Map.of("message","No fue posible guardar el cambio. Intente nuevamente."));}
    }

    /** CU-09: notification state is shared between all authenticated directors. */
    private static void handleNotifications(com.sun.net.httpserver.HttpExchange exchange)throws java.io.IOException{
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);
        if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}
        if(!AUTHORIZATION.allows(session,java.util.Set.of("DIRECTIVO"))){reply(exchange,403,Map.of("message","No tiene permiso para consultar notificaciones."));return;}
        String[] path=exchange.getRequestURI().getPath().split("/");
        try{
            if(path.length==3&&exchange.getRequestMethod().equals("GET")){String filter=query(exchange.getRequestURI().getRawQuery()).getOrDefault("filter","NO_LEIDAS");reply(exchange,200,NOTIFICATIONS.list(filter));return;}
            if(path.length==4&&exchange.getRequestMethod().equals("GET")){Map<String,Object> notification=NOTIFICATIONS.open(Long.parseLong(path[3]));if(notification==null){reply(exchange,404,Map.of("message","No se encontró la notificación."));return;}reply(exchange,200,notification);return;}
            reply(exchange,405,Map.of("message","Método no permitido."));
        }catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}
        catch(SQLException ex){reply(exchange,500,Map.of("message","No fue posible consultar las notificaciones."));}
        catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible consultar las notificaciones."));}
    }

    /** CU-05 target maintenance and CU-06 comparison endpoints. */
    private static void handleTargets(com.sun.net.httpserver.HttpExchange exchange)throws java.io.IOException{
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}if(!AUTHORIZATION.allows(session,java.util.Set.of("ESPECIALISTA_PRODUCCION"))){reply(exchange,403,Map.of("message","No tiene permiso para gestionar las metas."));return;}
        String[] path=exchange.getRequestURI().getPath().split("/");String method=exchange.getRequestMethod();String kind=path.length>3&&path[3].equals("production")?"production":"water";
        try{if(path.length<4||!java.util.Set.of("production","water").contains(path[3])){reply(exchange,404,Map.of("message","Ruta de metas no encontrada."));return;}
            if(path.length==4&&method.equals("GET")){Map<String,String> q=query(exchange.getRequestURI().getRawQuery());int year=Integer.parseInt(q.getOrDefault("year","0"));reply(exchange,200,PLANS.list(kind,year));return;}
            if(path.length==4&&method.equals("POST")){Map<?,?> body=JSON.readValue(exchange.getRequestBody(),Map.class);PLANS.save(kind,null,body);reply(exchange,201,Map.of("message","Meta guardada correctamente."));return;}
            if(path.length==5&&method.equals("PUT")){Map<?,?> body=JSON.readValue(exchange.getRequestBody(),Map.class);PLANS.save(kind,Long.parseLong(path[4]),body);reply(exchange,200,Map.of("message","Meta modificada correctamente."));return;}
            if(path.length==5&&method.equals("DELETE")){PLANS.delete(kind,Long.parseLong(path[4]));reply(exchange,200,Map.of("message","Meta eliminada correctamente."));return;}
            reply(exchange,405,Map.of("message","Método no permitido."));
        }catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}catch(SQLException ex){reply(exchange,"23505".equals(ex.getSQLState())?409:500,Map.of("message","No fue posible guardar la meta. Intente nuevamente."));}catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible guardar la meta. Intente nuevamente."));}
    }

    private static void handleComparisons(com.sun.net.httpserver.HttpExchange exchange)throws java.io.IOException{
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}if(!AUTHORIZATION.allows(session,java.util.Set.of("ESPECIALISTA_PRODUCCION"))){reply(exchange,403,Map.of("message","No tiene permiso para comparar resultados."));return;}
        try{Map<String,String> q=query(exchange.getRequestURI().getRawQuery());String kind=q.getOrDefault("kind","production");int year=Integer.parseInt(q.getOrDefault("year",String.valueOf(java.time.LocalDate.now().getYear())));int month=Integer.parseInt(q.getOrDefault("month","1"));String element=q.containsKey("elementId")&&!q.get("elementId").equals("all")?q.get("elementId"):null;reply(exchange,200,PLANS.compare(kind,year,month,element));}catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}catch(SQLException ex){reply(exchange,500,Map.of("message","No fue posible calcular la comparación. Intente nuevamente."));}catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible calcular la comparación. Intente nuevamente."));}
    }

    /** CU-08 report data for the directivo. */
    private static void handleReports(com.sun.net.httpserver.HttpExchange exchange)throws java.io.IOException{
        SessionStore.Session session=AUTHORIZATION.findSession(exchange);if(session==null){reply(exchange,401,Map.of("message","No hay una sesión válida."));return;}if(!AUTHORIZATION.allows(session,java.util.Set.of("DIRECTIVO"))){reply(exchange,403,Map.of("message","No tiene permiso para consultar reportes."));return;}
        try{if(exchange.getRequestURI().getPath().endsWith("/filters")){reply(exchange,200,REPORTS.filters());return;}Map<String,String> q=query(exchange.getRequestURI().getRawQuery());String type=q.getOrDefault("type","R-03");int year=Integer.parseInt(q.getOrDefault("year",String.valueOf(java.time.LocalDate.now().getYear())));int month=Integer.parseInt(q.getOrDefault("month","1"));Long product=q.containsKey("productId")&&!q.get("productId").equals("all")?Long.valueOf(q.get("productId")):null;Long center=q.containsKey("centerId")&&!q.get("centerId").equals("all")?Long.valueOf(q.get("centerId")):null;reply(exchange,200,REPORTS.generate(type,year,month,product,center));}catch(IllegalArgumentException ex){reply(exchange,400,Map.of("message",ex.getMessage()));}catch(SQLException ex){reply(exchange,500,Map.of("message","No fue posible generar el reporte. Intente nuevamente."));}catch(Exception ex){reply(exchange,500,Map.of("message","No fue posible generar el reporte. Intente nuevamente."));}
    }

    private static void reply(com.sun.net.httpserver.HttpExchange x,int status,Object body) throws java.io.IOException {
        byte[] bytes=JSON.writeValueAsString(body).getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        x.getResponseHeaders().set("Access-Control-Allow-Origin","*");
        x.sendResponseHeaders(status,bytes.length);
        try(var out=x.getResponseBody()){out.write(bytes);}
    }
}

package cu.labiofam.server.service;

import cu.labiofam.server.dao.NotificationDao;
import java.util.*;

/** Reglas de consulta de CU-09. */
public final class NotificationService {
    private final NotificationDao dao;
    public NotificationService(NotificationDao dao){this.dao=dao;}
    public List<Map<String,Object>> list(String filter)throws Exception{if(!Set.of("NO_LEIDAS","LEIDAS","TODAS").contains(filter))throw new IllegalArgumentException("Seleccione un filtro válido.");return dao.list(filter);}
    public Map<String,Object> open(long id)throws Exception{return dao.markReadAndGet(id);}
}

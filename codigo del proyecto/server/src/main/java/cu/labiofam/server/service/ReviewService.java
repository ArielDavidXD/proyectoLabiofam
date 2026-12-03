package cu.labiofam.server.service;

import cu.labiofam.server.dao.ReviewDao;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Valida filtros, comentarios y períodos de CU-03 antes de acceder al DAO. */
public class ReviewService {
    private static final Set<String> STATES=Set.of("TODOS","ENVIADO","APROBADO","DEVUELTO");
    private final ReviewDao dao;
    public ReviewService(ReviewDao dao){this.dao=dao;}
    public List<Map<String,Object>> list(int year,Integer month,Long center,String state)throws Exception{
        validateYear(year);if(month!=null&&(month<1||month>12))throw new IllegalArgumentException("Seleccione un mes válido.");if(state!=null&&!STATES.contains(state))throw new IllegalArgumentException("Seleccione un estado válido.");return dao.list(year,month,center,state==null?"ENVIADO":state);
    }
    public Map<String,Object> get(long id)throws Exception{return dao.get(id);}
    public List<Map<String,Object>> notificationsForPart(long id)throws Exception{return dao.notificationsForPart(id);}
    public void review(long userId,long partId,String action,String comment)throws Exception{
        if(!Set.of("APROBAR","DEVOLVER","REABRIR").contains(action))throw new IllegalArgumentException("Operación de revisión inválida.");
        if(!action.equals("APROBAR")){String value=comment==null?"":comment.trim();if(value.length()<5)throw new IllegalArgumentException("Escriba un comentario de al menos 5 caracteres para el centro.");if(value.length()>300)throw new IllegalArgumentException("El comentario admite hasta 300 caracteres.");comment=value;}
        dao.review(userId,partId,action,comment);
    }
    public List<Map<String,Object>> followUp(int year,int month)throws Exception{validatePeriod(year,month);return dao.followUp(year,month);}
    public void request(long userId,long centerId,int year,int month)throws Exception{validatePeriod(year,month);dao.request(userId,centerId,year,month);}
    private void validatePeriod(int year,Integer month){validateYear(year);if(month==null||month<1||month>12)throw new IllegalArgumentException("Seleccione un mes ya terminado.");LocalDate now=LocalDate.now();if(year>now.getYear()||(year==now.getYear()&&month>=now.getMonthValue()))throw new IllegalArgumentException("Seleccione un mes ya terminado.");}
    private void validateYear(int year){if(year<2021||year>2030)throw new IllegalArgumentException("Seleccione un año entre 2021 y 2030.");}
}

package cu.labiofam.server.service;

import cu.labiofam.server.dao.PartDao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Reglas de entrada y período de CU-02 antes de la persistencia transaccional. */
public class PartService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    private final PartDao dao;
    public PartService(PartDao dao) { this.dao = dao; }
    public List<Map<String,Object>> list(long centerId,int year)throws Exception { return dao.list(centerId,year); }
    public List<Map<String,Object>> pendingRequests(long centerId) throws Exception { return dao.pendingRequests(centerId); }
    public Map<String,Object> get(long centerId,long partId)throws Exception{return dao.get(centerId,partId);}
    public List<Map<String,Object>> products(long centerId)throws Exception{return dao.products(centerId);}
    public void deleteDraft(long centerId,long partId,int version)throws Exception{dao.deleteDraft(centerId,partId,version);}
    public Map<String,Object> save(long centerId,long userId,Map<?,?> input,boolean submit)throws Exception{
        int year=number(input,"year"),month=number(input,"month");LocalDate current=LocalDate.now();
        if(year<2021||year>2030)throw new IllegalArgumentException("Seleccione un año entre 2021 y 2030.");
        if(month<1||month>12)throw new IllegalArgumentException("Seleccione el mes.");
        if(year>current.getYear()||(year==current.getYear()&&month>=current.getMonthValue()))throw new IllegalArgumentException("Solo se pueden informar meses ya terminados.");
        Object observations=input.get("observations");if(observations!=null&&observations.toString().length()>300)throw new IllegalArgumentException("Las observaciones admiten hasta 300 caracteres.");
        validateAmount(input.get("waterM3"),submit,"El agua consumida");
        Object lines=input.get("lines");
        if(lines instanceof List<?> rows) {
            for(Object row:rows) {
                if(!(row instanceof Map<?,?> values))throw new IllegalArgumentException("Las líneas de producción no son válidas.");
                validateAmount(values.get("quantity"),submit,"La cantidad producida");
            }
        } else if(lines!=null)throw new IllegalArgumentException("Las líneas de producción no son válidas.");
        return dao.save(centerId,userId,input,submit);
    }
    private void validateAmount(Object value,boolean required,String label){
        if(value==null||value.toString().isBlank()){if(required)throw new IllegalArgumentException(label+" es obligatorio.");return;}
        BigDecimal amount;try{amount=new BigDecimal(value.toString().replace(',','.'));}catch(NumberFormatException ex){throw new IllegalArgumentException(label+" debe ser un número mayor o igual que cero.");}
        if(amount.signum()<0)throw new IllegalArgumentException(label+" debe ser un número mayor o igual que cero.");
        if(amount.scale()>2)throw new IllegalArgumentException(label+" admite hasta 2 decimales.");
        if(amount.compareTo(MAX_AMOUNT)>0)throw new IllegalArgumentException(label+" no puede superar 999 999 999,99.");
    }
    private int number(Map<?,?> input,String key){try{return Integer.parseInt(input.get(key).toString());}catch(Exception ex){throw new IllegalArgumentException(key.equals("year")?"Seleccione el año.":"Seleccione el mes.");}}
}

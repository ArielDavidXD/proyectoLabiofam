package cu.labiofam.server.service;

import cu.labiofam.server.dao.PlanDao;
import cu.labiofam.shared.enums.ProductiveUnitType;
import java.math.BigDecimal;
import java.util.*;

/** Reglas de CU-05 y agregación consistente de CU-06 mediante CU-07. */
public final class PlanService {
    private static final Set<String> KINDS=Set.of("production","water");
    private static final Set<String> DESTINATIONS=Set.of("Autoabastecimiento Municipal","Balance Nacional (INCA)","Exportación");
    private final PlanDao dao;private final PlanCalculator calculator=new PlanCalculator();
    public PlanService(PlanDao dao){this.dao=dao;}
    public List<Map<String,Object>> list(String kind,int year)throws Exception{validateKind(kind);if(year!=0)validateYear(year);return dao.list(kind,year);}
    public void save(String kind,Long id,Map<?,?> body)throws Exception{validateKind(kind);int year=number(body,"year");validateYear(year);BigDecimal target;try{target=new BigDecimal(String.valueOf(body.get("target")).replace(',','.'));}catch(Exception ex){throw new IllegalArgumentException("La meta debe ser un número mayor que cero.");}if(target.signum()<=0)throw new IllegalArgumentException("La meta debe ser un número mayor que cero.");if(target.scale()>2)throw new IllegalArgumentException("La meta admite hasta 2 decimales.");if(target.compareTo(new BigDecimal("999999999.99"))>0)throw new IllegalArgumentException("La meta no puede superar 999 999 999,99.");if(id==null&&kind.equals("production")&&body.get("elementId")==null)throw new IllegalArgumentException("Seleccione el producto.");if(kind.equals("water")&&ProductiveUnitType.fromCode(String.valueOf(body.get("tipo_unidad_productiva")))==null)throw new IllegalArgumentException("Seleccione el tipo de unidad productiva.");if(kind.equals("production")&&!DESTINATIONS.contains(String.valueOf(body.get("destination"))))throw new IllegalArgumentException("Seleccione el destino.");dao.save(kind,id,body);}
    public void delete(String kind,long id)throws Exception{validateKind(kind);dao.delete(kind,id);}
    public List<Map<String,Object>> compare(String kind,int year,int month,String elementId)throws Exception{validateKind(kind);validateYear(year);if(month<1||month>12)throw new IllegalArgumentException("Seleccione un mes válido.");if(kind.equals("water")&&elementId!=null&&ProductiveUnitType.fromCode(elementId)==null)throw new IllegalArgumentException("Seleccione un tipo de unidad productiva válido.");List<Map<String,Object>> result=new ArrayList<>();for(Map<String,Object> row:dao.compare(kind,year,month,elementId)){BigDecimal actual=(BigDecimal)row.get("actual"),annual=(BigDecimal)row.get("annualTarget");boolean hasData=Boolean.TRUE.equals(row.get("hasData"));PlanCalculator.Result values=calculator.calculate(kind.equals("production")?PlanCalculator.Kind.PRODUCCION:PlanCalculator.Kind.AGUA,actual,annual,month,annual!=null,hasData);row.put("periodTarget",values.periodTarget());row.put("deviation",values.deviation());row.put("compliance",values.compliancePercent());row.put("state",values.state().name());result.add(row);}return result;}
    private void validateKind(String kind){if(!KINDS.contains(kind))throw new IllegalArgumentException("Seleccione producción o agua.");}
    private void validateYear(int year){if(year<2021||year>2030)throw new IllegalArgumentException("Seleccione un año entre 2021 y 2030.");}
    private int number(Map<?,?> body,String key){try{return Integer.parseInt(String.valueOf(body.get(key)));}catch(Exception ex){throw new IllegalArgumentException("Seleccione un año entre 2021 y 2030.");}}
}

package cu.labiofam.server.service;

import cu.labiofam.server.dao.ReportDao;
import java.util.*;

/** Consolida reportes R-01, R-02 y R-03 para CU-08. */
public final class ReportService {
    private final ReportDao dao;private final PlanService plans;
    public ReportService(ReportDao dao,PlanService plans){this.dao=dao;this.plans=plans;}
    public Map<String,Object> filters()throws Exception{return dao.filters();}
    public Map<String,Object> generate(String type,int year,int month,Long product,Long center)throws Exception{
        if(!Set.of("R-01","R-02","R-03").contains(type))throw new IllegalArgumentException("Seleccione un reporte válido.");if(year<2021||year>2030)throw new IllegalArgumentException("Seleccione un año entre 2021 y 2030.");if(month<1||month>12)throw new IllegalArgumentException("Seleccione un mes válido.");
        Map<String,Object> result=new LinkedHashMap<>();result.put("type",type);result.put("year",year);result.put("month",month);
        switch(type){case "R-01"->result.put("rows",dao.production(year,month,product,center));case "R-02"->result.put("rows",dao.water(year,month,center));case "R-03"->{result.put("production",plans.compare("production",year,month,null));result.put("water",plans.compare("water",year,month,null));}}
        return result;
    }
}

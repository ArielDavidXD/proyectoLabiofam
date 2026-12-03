package cu.labiofam.server.service;

import cu.labiofam.server.dao.UserDao;
import cu.labiofam.shared.validation.TextRules;
import java.util.*;

/** Aplica las validaciones del caso de uso Administrar usuarios. */
public final class UserService {
    private static final Set<String> ROLES=Set.of("RESPONSABLE_CENTRO","ESPECIALISTA_PRODUCCION","DIRECTIVO","ADMINISTRADOR");
    private final UserDao dao;
    public UserService(UserDao dao){this.dao=dao;}
    public List<Map<String,Object>> list() throws Exception{return dao.list();}
    public List<Map<String,Object>> centers() throws Exception{return dao.centers();}
    public void create(Map<?,?> data) throws Exception {String name=TextRules.normalizeSpaces(text(data,"fullName")),username=text(data,"username"),password=text(data,"password"),role=text(data,"role");Long center=validate(name,username,role,data.get("centerId"));validateCenter(center);if(password.length()<6||password.length()>30)throw new IllegalArgumentException("La contraseña debe tener entre 6 y 30 caracteres.");dao.create(name,username,password,role,center);}
    public void update(long id,Map<?,?> data) throws Exception {String name=TextRules.normalizeSpaces(text(data,"fullName")),role=text(data,"role");validateName(name);Long center=validateRole(role,data.get("centerId"));validateCenter(center);dao.update(id,name,role,center);}
    public void resetPassword(long id,Map<?,?> data) throws Exception {String password=text(data,"password");if(password.length()<6||password.length()>30)throw new IllegalArgumentException("La contraseña debe tener entre 6 y 30 caracteres.");dao.resetPassword(id,password);}
    public void setActive(long id,boolean active) throws Exception{dao.setActive(id,active);}
    private Long validate(String name,String username,String role,Object centerValue){validateName(name);if(!username.matches("[a-z0-9._]{3,30}"))throw new IllegalArgumentException("El usuario debe tener entre 3 y 30 caracteres: letras minúsculas, números, punto o guion bajo.");return validateRole(role,centerValue);}
    private void validateName(String name){if(name.length()<3||name.length()>60)throw new IllegalArgumentException("El nombre debe tener entre 3 y 60 caracteres.");if(!TextRules.hasOnlyPersonNameChars(name))throw new IllegalArgumentException("El nombre solo puede contener letras, espacios, guion y apóstrofo.");}
    private Long validateRole(String role,Object centerValue){if(!ROLES.contains(role))throw new IllegalArgumentException("Seleccione un rol válido.");if(role.equals("RESPONSABLE_CENTRO")){try{return Long.valueOf(String.valueOf(centerValue));}catch(Exception ex){throw new IllegalArgumentException("Seleccione el centro.");}}return null;}
    private void validateCenter(Long center) throws Exception {if(center!=null&&!dao.activeCenterExists(center))throw new IllegalArgumentException("Seleccione un centro activo.");}
    private String text(Map<?,?> data,String key){Object value=data.get(key);return value==null?"":value.toString().trim();}
}

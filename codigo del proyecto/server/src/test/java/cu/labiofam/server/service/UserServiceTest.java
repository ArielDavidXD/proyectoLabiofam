package cu.labiofam.server.service;

import cu.labiofam.server.dao.UserDao;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {
    @Test void rejectsInvalidUsernameBeforePersistence(){
        UserService service=new UserService(new UserDao());
        Map<String,Object> input=Map.of("fullName","Ana Pérez","username","Invalid User","password","abcdef","role","DIRECTIVO");
        IllegalArgumentException error=assertThrows(IllegalArgumentException.class,()->service.create(input));
        assertTrue(error.getMessage().contains("letras minúsculas"));
    }
    @Test void rejectsPersonNameWithDigits(){
        UserService service=new UserService(new UserDao());
        Map<String,Object> input=Map.of("fullName","1 2 3 4","username","ana.perez","password","abcdef","role","DIRECTIVO");
        IllegalArgumentException error=assertThrows(IllegalArgumentException.class,()->service.create(input));
        assertEquals("El nombre solo puede contener letras, espacios, guion y apóstrofo.",error.getMessage());
    }
    @Test void requiresCenterForCenterManager(){
        UserService service=new UserService(new UserDao());
        Map<String,Object> input=Map.of("fullName","Ana Pérez","username","ana.perez","password","abcdef","role","RESPONSABLE_CENTRO");
        IllegalArgumentException error=assertThrows(IllegalArgumentException.class,()->service.create(input));
        assertEquals("Seleccione el centro.",error.getMessage());
    }
}

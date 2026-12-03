package cu.labiofam.server.service;

import cu.labiofam.server.dao.ReviewDao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReviewServiceTest {
    private final ReviewService service=new ReviewService(new ReviewDao());
    @Test void requiresACommentForReturnAndReopen(){
        var error=assertThrows(IllegalArgumentException.class,()->service.review(1,1,"DEVOLVER","  "));
        assertEquals("Escriba un comentario de al menos 5 caracteres para el centro.",error.getMessage());
    }
    @Test void rejectsInvalidReviewOperation(){
        assertThrows(IllegalArgumentException.class,()->service.review(1,1,"BORRAR",null));
    }
}

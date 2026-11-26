package doctor.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DoctorTest {

    @Test
    void constructorWithValidUsernameStoresIt(){
        Doctor doctor=new Doctor("lauri");

        assertEquals("lauri",doctor.getUsername());
    }

    @Test
    void constructorTrimsSurroundingSpaces(){
        Doctor doctor=new Doctor("  lauri  ");

        assertEquals("lauri",doctor.getUsername());
    }

    @Test
    void constructorWithNullUsernameThrowsNullPointerException(){
        assertThrows(NullPointerException.class,()->new Doctor(null));
    }

    @Test
    void constructorWithEmptyUsernameThrowsIllegalArgumentException(){
        assertThrows(IllegalArgumentException.class,()->new Doctor(""));
    }

    @Test
    void constructorWithBlankUsernameThrowsIllegalArgumentException(){
        assertThrows(IllegalArgumentException.class,()->new Doctor("   "));
    }

    @Test
    void constructorWithPipeInUsernameThrowsIllegalArgumentException(){
        assertThrows(IllegalArgumentException.class,()->new Doctor("lau|ri"));
    }
}
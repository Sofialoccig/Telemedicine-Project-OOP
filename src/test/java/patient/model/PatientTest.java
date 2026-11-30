package patient.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Patient model.
 *
 * Tests patient creation, username validation,
 * equality and hash-based collection behaviour.
 *
 * These tests do not require external dependencies
 * such as a database, network connection or BITalino.
 */
class PatientTest {

    /**
     * Verifies that a patient stores its username correctly.
     */
    @Test
    void testPatientCreation() {
        Patient patient = new Patient("Patient1");

        assertEquals("Patient1", patient.getUsername());
    }

    /**
     * Verifies that invalid usernames are rejected.
     */
    @Test
    void testInvalidUsername() {

        assertThrows(IllegalArgumentException.class,
                () -> new Patient(null));

        assertThrows(IllegalArgumentException.class,
                () -> new Patient(""));

        assertThrows(IllegalArgumentException.class,
                () -> new Patient("   "));

        assertThrows(IllegalArgumentException.class,
                () -> new Patient("Patient|1"));

        assertThrows(IllegalArgumentException.class,
                () -> new Patient("\tPatient1"));

        assertThrows(IllegalArgumentException.class,
                () -> new Patient("Patient\n1"));
    }

    /**
     * Verifies that patients with the same username are equal.
     */
    @Test
    void testEqualPatients() {
        Patient first = new Patient("Patient1");
        Patient second = new Patient("Patient1");

        assertNotSame(first, second);
        assertEquals(first, second);
        assertEquals(second, first);
    }

    /**
     * Verifies that patients with different usernames are not equal.
     */
    @Test
    void testDifferentPatients() {
        Patient first = new Patient("Patient1");
        Patient second = new Patient("Patient2");

        assertNotEquals(first, second);
    }

    /**
     * Verifies equality with itself, null and other object types.
     */
    @Test
    void testEqualityWithOtherObjects() {
        Patient patient = new Patient("Patient1");

        assertEquals(patient, patient);
        assertNotEquals(patient, null);
        assertNotEquals(patient, "Patient1");
    }

    /**
     * Verifies that equal patients produce the same hash code.
     */
    @Test
    void testHashCode() {
        Patient first = new Patient("Patient1");
        Patient second = new Patient("Patient1");

        assertEquals(first.hashCode(), second.hashCode());
    }

    /**
     * Verifies that a HashSet does not store duplicate patients.
     */
    @Test
    void testDuplicatePatients() {
        Set<Patient> patients = new HashSet<>();

        patients.add(new Patient("Patient1"));
        patients.add(new Patient("Patient1"));
        patients.add(new Patient("Patient2"));

        assertEquals(2, patients.size());
    }

    /**
     * Verifies the textual representation of a patient.
     */
    @Test
    void testToString() {
        Patient patient = new Patient("Patient1");

        assertEquals("Patient1", patient.toString());
    }

    /**
     * Verifies that usernames containing spaces are accepted.
     */
    @Test
    void testUsernameWithSpaces() {

        Patient patient = new Patient("Patient 1");

        assertEquals("Patient 1", patient.getUsername());
    }

    /**
     * Verifies that leading and trailing spaces are removed.
     */
    @Test
    void testUsernameNormalization() {

        Patient patient = new Patient("  Patient1  ");

        assertEquals("Patient1", patient.getUsername());
    }
}
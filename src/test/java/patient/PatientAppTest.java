package patient;

import org.junit.jupiter.api.Test;
import patient.model.symptoms.Symptoms;
import patient.model.symptoms.SymptomType;

import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the patient console application.
 *
 * Verifies credential validation and symptom collection
 * without requiring a network connection or BITalino device.
 */
class PatientAppTest {

    /**
     * Verifies that valid credentials are accepted.
     */
    @Test
    void validCredentialsReturnNull() {
        assertNull(PatientApp.validateCredentials(
                "pacientePrueba1", "Clave1"));
    }

    /**
     * Verifies that an empty username is rejected.
     */
    @Test
    void emptyUsernameIsRejected() {
        assertEquals(
                "Username cannot be empty",
                PatientApp.validateCredentials("", "Clave1"));
    }

    /**
     * Verifies that a null username is rejected.
     */
    @Test
    void nullUsernameIsRejected() {
        assertEquals(
                "Username cannot be empty",
                PatientApp.validateCredentials(null, "Clave1"));
    }

    /**
     * Verifies that a whitespace-only username is rejected.
     */
    @Test
    void whitespaceOnlyUsernameIsRejected() {
        assertEquals(
                "Username cannot be empty",
                PatientApp.validateCredentials("   ", "Clave1"));
    }

    /**
     * Verifies that usernames containing spaces are rejected.
     */
    @Test
    void usernameWithSpacesIsRejected() {
        assertEquals(
                "Invalid username",
                PatientApp.validateCredentials("ana lopez", "Clave1"));
    }

    /**
     * Verifies that an empty password is rejected.
     */
    @Test
    void emptyPasswordIsRejected() {
        assertEquals(
                "Password cannot be empty",
                PatientApp.validateCredentials("ana", ""));
    }

    /**
     * Verifies that a null password is rejected.
     */
    @Test
    void nullPasswordIsRejected() {
        assertEquals(
                "Password cannot be empty",
                PatientApp.validateCredentials("ana", null));
    }

    /**
     * Verifies that the protocol separator is rejected
     * when it appears in the username.
     */
    @Test
    void pipeInUsernameIsRejected() {
        assertEquals(
                "Username and password cannot contain the character: |",
                PatientApp.validateCredentials("ana|lopez", "Clave1"));
    }

    /**
     * Verifies that the protocol separator is rejected
     * when it appears in the password.
     */
    @Test
    void pipeInPasswordIsRejected() {
        assertEquals(
                "Username and password cannot contain the character: |",
                PatientApp.validateCredentials("ana", "Cla|ve1"));
    }

    /**
     * Verifies that control characters are rejected.
     */
    @Test
    void controlCharactersAreRejected() {
        assertEquals(
                "Credentials cannot contain control characters",
                PatientApp.validateCredentials("ana", "Clave\n1"));
    }

    /**
     * Verifies that username validation is performed first.
     */
    @Test
    void usernameIsCheckedBeforePassword() {
        assertEquals(
                "Username cannot be empty",
                PatientApp.validateCredentials("", ""));
    }

    /**
     * Verifies that selected symptoms are correctly collected
     * and stored in a Symptoms object.
     */
    @Test
    void selectedSymptomsAreCollected() {

        try (Scanner scanner = new Scanner("y\nn\ny\nn\n")) {

            Symptoms symptoms =
                    PatientApp.collectSymptoms(scanner);

            assertTrue(symptoms.hasSymptom(
                    SymptomType.DAYTIME_SLEEPINESS));

            assertFalse(symptoms.hasSymptom(
                    SymptomType.MORNING_HEADACHE));

            assertTrue(symptoms.hasSymptom(
                    SymptomType.NIGHTTIME_AWAKENINGS));

            assertFalse(symptoms.hasSymptom(
                    SymptomType.NON_RESTORATIVE_SLEEP));

            assertEquals(2, symptoms.getSymptomCount());
        }
    }

    /**
     * Verifies that a patient can report no symptoms.
     */
    @Test
    void noSymptomsAreCollected() {

        String answers = "n\n".repeat(
                SymptomType.values().length);

        try (Scanner scanner = new Scanner(answers)) {

            Symptoms symptoms =
                    PatientApp.collectSymptoms(scanner);

            assertEquals(0, symptoms.getSymptomCount());
        }
    }

    /**
     * Verifies that all available symptoms can be selected.
     */
    @Test
    void allSymptomsAreCollected() {

        String answers = "y\n".repeat(
                SymptomType.values().length);

        try (Scanner scanner = new Scanner(answers)) {

            Symptoms symptoms =
                    PatientApp.collectSymptoms(scanner);

            assertEquals(
                    SymptomType.values().length,
                    symptoms.getSymptomCount());
        }
    }

    /**
     * Verifies that an invalid answer is rejected and
     * the patient is asked to answer again.
     */
    @Test
    void invalidAnswerIsRetried() {

        try (Scanner scanner =
                     new Scanner("invalid\ny\nn\nn\nn\n")) {

            Symptoms symptoms =
                    PatientApp.collectSymptoms(scanner);

            assertTrue(symptoms.hasSymptom(
                    SymptomType.DAYTIME_SLEEPINESS));

            assertEquals(1, symptoms.getSymptomCount());
        }
    }

    /**
     * Verifies that uppercase answers are accepted.
     */
    @Test
    void uppercaseAnswersAreAccepted() {

        try (Scanner scanner = new Scanner("Y\nN\nY\nN\n")) {

            Symptoms symptoms =
                    PatientApp.collectSymptoms(scanner);

            assertEquals(2, symptoms.getSymptomCount());
        }
    }
}
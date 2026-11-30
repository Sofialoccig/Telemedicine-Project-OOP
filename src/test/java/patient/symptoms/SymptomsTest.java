package patient.symptoms;

import org.junit.jupiter.api.Test;
import patient.model.symptoms.SymptomType;
import patient.model.symptoms.Symptoms;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Symptoms model.
 *
 * Verifies symptom creation, enumeration-based storage,
 * encapsulation, equality and protocol message generation.
 */
class SymptomsTest {

    /**
     * Verifies compatibility with the boolean constructor.
     */
    @Test
    void testSymptomsValues() {
        Symptoms symptoms = new Symptoms(true, false, true, false);

        assertTrue(symptoms.isDaytimeSleepiness());
        assertFalse(symptoms.isMorningHeadache());
        assertTrue(symptoms.isNighttimeAwakenings());
        assertFalse(symptoms.isNonRestorativeSleep());
    }

    /**
     * Verifies symptom creation using an EnumSet.
     */
    @Test
    void testEnumSetConstructor() {
        Symptoms symptoms = new Symptoms(EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS,
                SymptomType.NIGHTTIME_AWAKENINGS
        ));

        assertTrue(symptoms.hasSymptom(
                SymptomType.DAYTIME_SLEEPINESS));

        assertFalse(symptoms.hasSymptom(
                SymptomType.MORNING_HEADACHE));

        assertEquals(2, symptoms.getSymptomCount());
    }

    /**
     * Verifies that a patient can report no symptoms.
     */
    @Test
    void testEmptySymptoms() {
        Symptoms symptoms = new Symptoms(
                EnumSet.noneOf(SymptomType.class));

        assertEquals(0, symptoms.getSymptomCount());
        assertTrue(symptoms.getPresentSymptoms().isEmpty());
    }

    /**
     * Verifies that all defined symptom types can be reported.
     */
    @Test
    void testAllSymptoms() {
        Symptoms symptoms = new Symptoms(
                EnumSet.allOf(SymptomType.class));

        assertEquals(
                SymptomType.values().length,
                symptoms.getSymptomCount()
        );

        for (SymptomType type : SymptomType.values()) {
            assertTrue(symptoms.hasSymptom(type));
        }
    }

    /**
     * Verifies that a null symptom collection is rejected.
     */
    @Test
    void testNullSymptoms() {
        assertThrows(NullPointerException.class,
                () -> new Symptoms(null));
    }

    /**
     * Verifies that modifying the original collection
     * does not modify the Symptoms object.
     */
    @Test
    void testConstructorDefensiveCopy() {
        Set<SymptomType> original = EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS);

        Symptoms symptoms = new Symptoms(original);

        original.clear();

        assertEquals(1, symptoms.getSymptomCount());
    }

    /**
     * Verifies that the getter protects the internal collection.
     */
    @Test
    void testGetterDefensiveCopy() {
        Symptoms symptoms = new Symptoms(EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS));

        Set<SymptomType> returned =
                symptoms.getPresentSymptoms();

        returned.clear();

        assertEquals(1, symptoms.getSymptomCount());
    }

    /**
     * Verifies equality and hash code consistency.
     */
    @Test
    void testEqualsAndHashCode() {
        Symptoms first = new Symptoms(EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS));

        Symptoms second = new Symptoms(EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS));

        Symptoms different = new Symptoms(EnumSet.of(
                SymptomType.MORNING_HEADACHE));

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());

        assertNotEquals(first, different);
        assertNotEquals(first, null);
        assertNotEquals(first, "Symptoms");
    }

    /**
     * Verifies compatibility with the existing network protocol.
     */
    @Test
    void testProtocolMessage() {
        Symptoms symptoms = new Symptoms(EnumSet.of(
                SymptomType.DAYTIME_SLEEPINESS,
                SymptomType.NIGHTTIME_AWAKENINGS
        ));

        String expected = "SYMPTOMS|Sofia"
                + "|daytimeSleepiness=true"
                + "|morningHeadache=false"
                + "|nighttimeAwakenings=true"
                + "|nonRestorativeSleep=false";

        assertEquals(expected,
                symptoms.toProtocolMessage("Sofia"));
    }
}
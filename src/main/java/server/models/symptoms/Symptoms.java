package server.models.symptoms;



import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Represents the symptoms reported by a patient.
 *
 * Symptoms are stored using an EnumSet, which ensures
 * type safety and prevents duplicate symptom types.
 *
 * A symptom is considered present when its corresponding
 * SymptomType belongs to the collection.
 */
public final class Symptoms {

    private final EnumSet<server.models.symptoms.SymptomType> presentSymptoms;

    /**
     * Creates a symptom report from a set of symptom types.
     *
     * @param symptoms symptoms reported by the patient
     * @throws NullPointerException if the set is null
     */
    public Symptoms(Set<server.models.symptoms.SymptomType> symptoms) {

        Objects.requireNonNull(symptoms, "Symptoms cannot be null");

        this.presentSymptoms = EnumSet.noneOf(server.models.symptoms.SymptomType.class);
        this.presentSymptoms.addAll(symptoms);
    }

    /**
     * Creates a symptom report from individual boolean values.
     *
     * This constructor maintains compatibility with the
     * existing patient applications during refactoring.
     *
     * @param daytimeSleepiness presence of daytime sleepiness
     * @param morningHeadache presence of morning headache
     * @param nighttimeAwakenings presence of nighttime awakenings
     * @param nonRestorativeSleep presence of non-restorative sleep
     */
    public Symptoms(boolean daytimeSleepiness,
                    boolean morningHeadache,
                    boolean nighttimeAwakenings,
                    boolean nonRestorativeSleep) {

        this.presentSymptoms = EnumSet.noneOf(server.models.symptoms.SymptomType.class);

        if (daytimeSleepiness) {
            presentSymptoms.add(server.models.symptoms.SymptomType.DAYTIME_SLEEPINESS);
        }

        if (morningHeadache) {
            presentSymptoms.add(server.models.symptoms.SymptomType.MORNING_HEADACHE);
        }

        if (nighttimeAwakenings) {
            presentSymptoms.add(server.models.symptoms.SymptomType.NIGHTTIME_AWAKENINGS);
        }

        if (nonRestorativeSleep) {
            presentSymptoms.add(server.models.symptoms.SymptomType.NON_RESTORATIVE_SLEEP);
        }
    }

    /**
     * Checks whether a particular symptom is present.
     *
     * @param symptom symptom type to check
     * @return true if the symptom is present
     */
    public boolean hasSymptom(server.models.symptoms.SymptomType symptom) {
        return presentSymptoms.contains(symptom);
    }

    /**
     * Returns an independent copy of the reported symptoms.
     *
     * Modifying the returned collection does not modify
     * the original symptom report.
     *
     * @return copy of the present symptoms
     */
    public Set<server.models.symptoms.SymptomType> getPresentSymptoms() {
        return presentSymptoms.clone();
    }

    /**
     * Returns the number of symptoms reported as present.
     *
     * @return number of present symptoms
     */
    public int getSymptomCount() {
        return presentSymptoms.size();
    }

    /**
     * Checks whether daytime sleepiness is present.
     *
     * @return true if daytime sleepiness is present
     */
    public boolean isDaytimeSleepiness() {
        return hasSymptom(server.models.symptoms.SymptomType.DAYTIME_SLEEPINESS);
    }

    /**
     * Checks whether morning headache is present.
     *
     * @return true if morning headache is present
     */
    public boolean isMorningHeadache() {
        return hasSymptom(server.models.symptoms.SymptomType.MORNING_HEADACHE);
    }

    /**
     * Checks whether nighttime awakenings are present.
     *
     * @return true if nighttime awakenings are present
     */
    public boolean isNighttimeAwakenings() {
        return hasSymptom(server.models.symptoms.SymptomType.NIGHTTIME_AWAKENINGS);
    }

    /**
     * Checks whether non-restorative sleep is present.
     *
     * @return true if non-restorative sleep is present
     */
    public boolean isNonRestorativeSleep() {
        return hasSymptom(server.models.symptoms.SymptomType.NON_RESTORATIVE_SLEEP);
    }

    /**
     * Converts the symptom report into a protocol message.
     *
     * All defined symptom types are included in the message,
     * indicating whether each symptom is present or absent.
     *
     * @param patientName identifier of the patient
     * @return formatted symptom protocol message
     */
    public String toProtocolMessage(String patientName) {

        StringBuilder message = new StringBuilder("SYMPTOMS|");
        message.append(patientName);

        for (server.models.symptoms.SymptomType symptom : SymptomType.values()) {

            message.append("|")
                    .append(symptom.getProtocolKey())
                    .append("=")
                    .append(hasSymptom(symptom));
        }

        return message.toString();
    }

    /**
     * Compares two symptom reports based on their present symptoms.
     *
     * @param obj object to compare
     * @return true if both reports contain the same symptoms
     */
    @Override
    public boolean equals(Object obj) {

        if (this == obj) {
            return true;
        }

        if (!(obj instanceof server.models.symptoms.Symptoms other)) {
            return false;
        }

        return presentSymptoms.equals(other.presentSymptoms);
    }

    /**
     * Returns a hash code based on the reported symptoms.
     *
     * @return hash code of the symptom report
     */
    @Override
    public int hashCode() {
        return presentSymptoms.hashCode();
    }

    /**
     * Returns a textual representation of the present symptoms.
     *
     * @return symptom report as a string
     */
    @Override
    public String toString() {
        return presentSymptoms.toString();
    }
}
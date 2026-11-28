package server.models.symptoms;

/**
 * Defines the symptom types monitored in patients with
 * obstructive sleep apnea (OSA).
 *
 * Each symptom has a protocol key used for communication
 * with the hospital server and a display name used
 * in the patient interface.
 */
public enum SymptomType {

    DAYTIME_SLEEPINESS(
            "daytimeSleepiness",
            "Daytime sleepiness"),

    MORNING_HEADACHE(
            "morningHeadache",
            "Morning headache"),

    NIGHTTIME_AWAKENINGS(
            "nighttimeAwakenings",
            "Nighttime awakenings"),

    NON_RESTORATIVE_SLEEP(
            "nonRestorativeSleep",
            "Non-restorative sleep");

    private final String protocolKey;
    private final String displayName;

    /**
     * Creates a symptom type with its protocol key
     * and human-readable display name.
     *
     * @param protocolKey identifier used in network messages
     * @param displayName name displayed to the user
     */
    SymptomType(String protocolKey, String displayName) {
        this.protocolKey = protocolKey;
        this.displayName = displayName;
    }

    /**
     * Returns the identifier used in the communication protocol.
     *
     * @return symptom protocol key
     */
    public String getProtocolKey() {
        return protocolKey;
    }

    /**
     * Returns the human-readable name of the symptom.
     *
     * @return symptom display name
     */
    public String getDisplayName() {
        return displayName;
    }
}
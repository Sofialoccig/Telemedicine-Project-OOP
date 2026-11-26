package patient.model;

import java.util.Objects;

/**
 * Represents a patient in the telemonitoring system.
 *
 * Each patient is identified by a unique username.
 * The username cannot be modified after the object is created.
 *
 * Patient identity is independent of authentication credentials,
 * monitoring sessions and physiological measurements.
 */
public final class Patient {

    private final String username;

    /**
     * Creates a patient with the specified username.
     *
     * @param username unique identifier of the patient
     * @throws IllegalArgumentException if the username is null,
     *         blank, contains whitespace or contains the protocol delimiter
     */
    public Patient(String username) {

        if (username == null || username.isBlank()
                || username.contains("|")
                || username.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Invalid username");
        }

        this.username = username;
    }

    /**
     * Returns the unique identifier of the patient.
     *
     * @return patient username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Compares this patient with another object.
     *
     * Two patients are considered equal when they have
     * the same username.
     *
     * @param obj object to compare with this patient
     * @return true if both objects represent the same patient,
     *         false otherwise
     */
    @Override
    public boolean equals(Object obj) {

        if (this == obj) {
            return true;
        }

        if (!(obj instanceof Patient other)) {
            return false;
        }

        return username.equals(other.username);
    }

    /**
     * Generates a hash code based on the patient username.
     *
     * Patients considered equal produce the same hash code,
     * ensuring consistent behaviour in hash-based collections.
     *
     * @return hash code of the patient
     */
    @Override
    public int hashCode() {
        return Objects.hash(username);
    }

    /**
     * Returns a textual representation of the patient.
     *
     * @return patient username
     */
    @Override
    public String toString() {
        return username;
    }
}
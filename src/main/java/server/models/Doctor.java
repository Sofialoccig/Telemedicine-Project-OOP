package server.models;

import java.util.Objects;

public final class Doctor {

    private final String username;

    /**
     * Creates a doctor from the username used to log in.
     * @param username username of the doctor
     * @throws NullPointerException if the username is null
     * @throws IllegalArgumentException if the username is blank or contains the character |
     */
    public Doctor(String username){

        Objects.requireNonNull(username,"Username cannot be null");
        if (username == null || username.isBlank()
                || username.contains("|")) {
            throw new IllegalArgumentException("Invalid username");
        }
        this.username=username.trim();
    }

    /**
     * Returns the username of the doctor.
     *
     * @return username of the doctor
     */
    public String getUsername(){
        return username;
    }
    /**
     * Compares this doctor with another object.
     *
     * Two doctors are considered equal when they have
     * the same username.
     *
     * @param obj object to compare with this doctor
     * @return true if obj is the same object or a Doctor with the same username,
     *         false if obj is not a Doctor or has a different username
     */
    @Override
    public boolean equals(Object obj){

        if(this==obj){
            return true;
        }

        if(!(obj instanceof server.models.Doctor other)){
            return false;
        }

        return username.equals(other.username);
    }

    /**
     * Generates a hash code based on the doctor username.
     *
     * Doctors considered equal produce the same hash code,
     * ensuring consistent behaviour in hash-based collections.
     *
     * @return hash code of the doctor
     */
    @Override
    public int hashCode(){
        return Objects.hash(username);
    }

    /**
     * Returns a textual representation of the doctor.
     *
     * @return doctor username
     */
    @Override
    public String toString(){
        return username;
    }
}
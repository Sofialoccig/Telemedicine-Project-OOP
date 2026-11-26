package doctor.model;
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
}
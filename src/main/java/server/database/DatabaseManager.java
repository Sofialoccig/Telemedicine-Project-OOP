package server.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import server.models.Patient;
import server.models.Doctor;
import server.models.symptoms.Symptoms;

/**
 * Manages SQLite persistence for patients, doctors,
 * monitoring sessions, symptoms, physiological acquisitions
 * and clinical notes.
 *
 * Supports a configurable database URL to allow isolated
 * and reproducible integration testing.
 */
public class DatabaseManager {
    /**
     * Default database URL used when no custom database is configured.
     */
    private static final String DEFAULT_URL =
            "jdbc:sqlite:telemedicine.db";

    /**
     * Opens a connection to the configured SQLite database.
     * Uses the default database when no custom URL is specified.
     * Enables foreign key constraints and configures a timeout
     * for concurrent database operations.
     *
     * @return an open database connection
     * @throws SQLException if the connection cannot be established
     */
    public static Connection connect() throws SQLException {

        String url = System.getProperty(
                "telemedicine.database.url", DEFAULT_URL);

        Connection connection = DriverManager.getConnection(url);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 10000");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    /**
     * Creates the tables of the database if they do not exist yet: patients, sessions, symptoms,
     * acquisitions, doctors and notes. The tables are related by foreign keys: each session
     * belongs to a patient, each symptom record and each acquisition belongs to a session, and
     * each note belongs to a doctor and to a patient. If a table already exists, it is not modified.
     *
     * Steps followed by the method:
     * 1. Creates the table patients, with the username and the password.
     * 2. Creates the table sessions, with the start and end time of each session of a patient.
     * 3. Creates the table symptoms, with the four symptoms and the date of each record.
     * 4. Creates the table acquisitions, with the times, the file path and the status of each
     *    acquisition of signals.
     * 5. Creates the table doctors, with the username and the hash of the password.
     * 6. Creates the table notes, with the doctor, the patient, the text and the date and time of
     *    each note. The notes are stored apart, so the original data of the patients are not modified.
     *
     * @throws SQLException if there is an error connecting to the database or creating a table
     */
    public static void createTables() throws SQLException {

        String sql = "CREATE TABLE IF NOT EXISTS patients (" +
                "username TEXT PRIMARY KEY, " +
                "password TEXT NOT NULL" +
                ")";

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(sql);
        }

        String sessionsSql = "CREATE TABLE IF NOT EXISTS sessions (" +
                "session_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT NOT NULL, " +
                "start_time TEXT NOT NULL, " +
                "end_time TEXT, " +
                "FOREIGN KEY(username) REFERENCES patients(username)" +
                ")";

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(sessionsSql);
        }

        String symptomsSql = "CREATE TABLE IF NOT EXISTS symptoms (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT NOT NULL, " +
                "session_id INTEGER NOT NULL, "+
                "daytime_sleepiness INTEGER NOT NULL, " +
                "morning_headache INTEGER NOT NULL, " +
                "nighttime_awakenings INTEGER NOT NULL, " +
                "non_restorative_sleep INTEGER NOT NULL, " +
                "date_time TEXT NOT NULL, " +
                "FOREIGN KEY(username) REFERENCES patients(username), " +
                "FOREIGN KEY(session_id) REFERENCES sessions(session_id)" +
                ")";

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(symptomsSql);
        }


        String acquisitionsSql = "CREATE TABLE IF NOT EXISTS acquisitions (" +
                "acquisition_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "session_id INTEGER NOT NULL, " +
                "start_time TEXT NOT NULL, " +
                "end_time TEXT, " +
                "file_path TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "FOREIGN KEY(session_id) REFERENCES sessions(session_id)" +
                ")";

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(acquisitionsSql);
        }
        String doctorsSql="CREATE TABLE IF NOT EXISTS doctors ("+
                "username TEXT PRIMARY KEY, "+
                "password TEXT NOT NULL"+
                ")";

        try (Connection connection=connect();
             Statement statement=connection.createStatement()) {

            statement.execute(doctorsSql);
        }

        String notesSql="CREATE TABLE IF NOT EXISTS notes ("+
                "note_id INTEGER PRIMARY KEY AUTOINCREMENT, "+
                "doctor_username TEXT NOT NULL, "+
                "patient_username TEXT NOT NULL, "+
                "content TEXT NOT NULL, "+
                "date_time TEXT NOT NULL, "+
                "FOREIGN KEY(doctor_username) REFERENCES doctors(username), "+
                "FOREIGN KEY(patient_username) REFERENCES patients(username)"+
                ")";

        try (Connection connection=connect();
             Statement statement=connection.createStatement()) {

            statement.execute(notesSql);
        }
    }
    /**
     * Creates a new session for a patient in the database. It stores the
     * username of the Patient object and the current date and time as the
     * start of the session, and returns the identifier generated by the database.
     *
     * Steps followed by the method:
     * 1. Prepares the insertion in the table sessions.
     * 2. Gets the username from the Patient object and sets the current time.
     * 3. Executes the insertion.
     * 4. Gets the identifier generated for the new session, using the same
     *    connection so it is not mixed up with the sessions of other patients.
     * 5. Returns the identifier of the session.
     *
     * @param patient patient who starts the session
     * @return the identifier (session_id) of the new session
     * @throws SQLException if there is an error accessing the database or the
     *                      generated identifier cannot be retrieved
     */
    public static int createSession(Patient patient) throws SQLException {

        String sql = "INSERT INTO sessions (username, start_time) VALUES (?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());
            statement.setString(2, LocalDateTime.now().toString());

            statement.executeUpdate();

            try (Statement idStatement = connection.createStatement();
                 ResultSet result = idStatement.executeQuery("SELECT last_insert_rowid()")) {

                if (result.next()) {
                    return result.getInt(1);
                }
            }

            throw new SQLException("Could not retrieve the generated session ID");
        }
    }
    /**
     * Ends a session in the database. It stores the current date and time as the end of the
     * session. If the session has already ended, it is not modified.
     *
     * Steps followed by the method:
     * 1. Prepares the update of the table sessions for the given session, only if it has no end time.
     * 2. Sets the current date and time as the end time.
     * 3. Executes the update.
     *
     * @param sessionId identifier of the session to end
     * @throws SQLException if there is an error accessing the database
     */
    public static void endSession(int sessionId) throws SQLException {

        String sql = "UPDATE sessions SET end_time = ? " +
                "WHERE session_id = ? AND end_time IS NULL";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, LocalDateTime.now().toString());
            statement.setInt(2, sessionId);

            statement.executeUpdate();
        }
    }
    /**
     * Creates a new acquisition in the database for a session. It stores the session, the
     * current date and time as the start of the acquisition, the path of the file where the
     * signals are saved and the status ACTIVE, and returns the identifier generated for the
     * acquisition.
     *
     * Steps followed by the method:
     * 1. Prepares the insertion in the table acquisitions.
     * 2. Sets the session, the start time, the file path and the status ACTIVE.
     * 3. Executes the insertion.
     * 4. Gets the identifier generated for the new acquisition, using the same connection.
     * 5. Returns the identifier of the acquisition.
     *
     * @param sessionId identifier of the session the acquisition belongs to
     * @param filePath  path of the file where the signals of the acquisition are saved
     * @return the identifier (acquisition_id) of the new acquisition
     * @throws SQLException if there is an error accessing the database or the generated
     *                      identifier cannot be retrieved
     */
    public static int createAcquisition(int sessionId, String filePath) throws SQLException {

        String sql = "INSERT INTO acquisitions (session_id, start_time, file_path, status) " +
                "VALUES (?, ?, ?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sessionId);
            statement.setString(2, LocalDateTime.now().toString());
            statement.setString(3, filePath);
            statement.setString(4, "ACTIVE");

            statement.executeUpdate();

            // Recuperamos el acquisition_id generado por SQLite en esta conexión
            try (Statement idStatement = connection.createStatement();
                 ResultSet result = idStatement.executeQuery("SELECT last_insert_rowid()")) {

                if (result.next()) {
                    return result.getInt(1);
                }
            }

            throw new SQLException("Could not retrieve the generated acquisition ID");
        }
    }
    /**
     * Ends an acquisition in the database. It stores the current date and time as the end of
     * the acquisition and its final status. If the acquisition has already ended, it is not
     * modified.
     *
     * Steps followed by the method:
     * 1. Prepares the update of the table acquisitions for the given acquisition, only if it has no end time.
     * 2. Sets the current date and time as the end time and the given status.
     * 3. Executes the update.
     *
     * @param acquisitionId identifier of the acquisition to end
     * @param status        final status of the acquisition
     * @throws SQLException if there is an error accessing the database
     */
    public static void endAcquisition(int acquisitionId, String status) throws SQLException {

        String sql = "UPDATE acquisitions SET end_time = ?, status = ? " +
                "WHERE acquisition_id = ? AND end_time IS NULL";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, LocalDateTime.now().toString());
            statement.setString(2, status);
            statement.setInt(3, acquisitionId);

            statement.executeUpdate();
        }
    }
    /**
     * Saves the symptoms of a patient in the database. It stores the username
     * of the Patient object, the session identifier, the four symptoms contained
     * in the Symptoms object and the current date and time.
     *
     * Steps followed by the method:
     * 1. Prepares the insertion in the table symptoms.
     * 2. Gets the username from the Patient object.
     * 3. Sets the session identifier.
     * 4. Gets the four symptom values from the Symptoms object.
     * 5. Sets the current date and time.
     * 6. Executes the insertion.
     *
     * @param patient   patient who reports the symptoms
     * @param sessionId identifier of the session in which the symptoms are sent
     * @param symptoms  object containing the four symptoms reported by the patient
     * @throws SQLException if there is an error accessing the database
     */
    public static void saveSymptoms(Patient patient,
                                    int sessionId,
                                    Symptoms symptoms) throws SQLException {

        String sql = "INSERT INTO symptoms " +
                "(username, session_id, daytime_sleepiness, morning_headache, " +
                "nighttime_awakenings, non_restorative_sleep, date_time) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());
            statement.setInt(2, sessionId);
            statement.setBoolean(3, symptoms.isDaytimeSleepiness());
            statement.setBoolean(4, symptoms.isMorningHeadache());
            statement.setBoolean(5, symptoms.isNighttimeAwakenings());
            statement.setBoolean(6, symptoms.isNonRestorativeSleep());
            statement.setString(7, LocalDateTime.now().toString());

            statement.executeUpdate();
        }
    }
    /**
     * Registers a new patient in the database. It stores the username of the
     * Patient object and the password in the table patients. If the username
     * already exists, the insertion fails and an exception is thrown.
     *
     * Steps followed by the method:
     * 1. Prepares the insertion in the table patients.
     * 2. Gets the username from the Patient object and sets the password.
     * 3. Executes the insertion.
     * 4. Returns true if the patient has been registered.
     *
     * @param patient  new patient to register
     * @param password password of the new patient
     * @return true if the patient has been registered
     * @throws SQLException if there is an error accessing the database or
     *                      the username already exists
     */
    public static boolean registerPatient(Patient patient, String password)
            throws SQLException {

        String sql = "INSERT INTO patients(username, password) VALUES(?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());
            statement.setString(2, password);

            statement.executeUpdate();

            return true;
        }
    }
    /**
     * Checks if the credentials of a patient are correct. It looks in the
     * table patients for a patient with the username contained in the Patient
     * object and the received password.
     *
     * Steps followed by the method:
     * 1. Prepares the query in the table patients.
     * 2. Gets the username from the Patient object and sets the password.
     * 3. Executes the query.
     * 4. Returns true if a patient has been found, and false otherwise.
     *
     * @param patient  patient whose credentials are checked
     * @param password password to check
     * @return true if the credentials are correct, false otherwise
     * @throws SQLException if there is an error accessing the database
     */
    public static boolean validateLogin(Patient patient, String password)
            throws SQLException {

        String sql = "SELECT * FROM patients WHERE username = ? AND password = ?";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());
            statement.setString(2, password);

            ResultSet result = statement.executeQuery();

            return result.next();
        }
    }

    public static void showSymptoms() throws SQLException {

        String sql = "SELECT * FROM symptoms";

        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            while (result.next()) {

                System.out.println(
                        "Patient: " + result.getString("username") +
                                " | Sleepiness: " + result.getBoolean("daytime_sleepiness") +
                                " | Headache: " + result.getBoolean("morning_headache") +
                                " | Awakenings: " + result.getBoolean("nighttime_awakenings") +
                                " | Non-restorative sleep: " + result.getBoolean("non_restorative_sleep") +
                                " | Date: " + result.getString("date_time")
                );
            }
        }
    }
    /**
     * Converts a password into its SHA-256 hash written in hexadecimal. A hash is a fixed code
     * calculated from the password that cannot be turned back into the password, so the database
     * never stores the password as plain text. The same password always gives the same hash,
     * which allows checking a login by comparing hashes.
     *
     * Steps followed by the method:
     * 1. Creates the SHA-256 algorithm.
     * 2. Converts the password into bytes using UTF-8.
     * 3. Calculates the hash of those bytes.
     * 4. Writes each byte of the hash as two hexadecimal characters.
     * 5. Returns the resulting text.
     * 6. If the algorithm is not available, throws an exception, because the program cannot
     * work safely without it.
     *
     * @param password password in plain text
     * @return hash of the password as a hexadecimal text
     */
    private static String hashPassword(String password) {

        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            byte[] hash=digest.digest(password.getBytes(StandardCharsets.UTF_8));

            StringBuilder text=new StringBuilder();
            for (byte value:hash) {
                text.append(String.format("%02x",value));
            }

            return text.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available",e);
        }
    }

    /**
     * Creates the account of a doctor using a Doctor object. Doctors do not
     * register themselves like patients: the administrator of the server
     * creates their accounts. The password is stored as a hash.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares the insertion of the doctor with its parameters.
     * 3. Gets the username from the Doctor object and sets the hash of the password.
     * 4. Executes the insertion.
     * 5. Returns true if the doctor has been created. If the username already
     *    exists, the database throws an SQLException.
     *
     * @param doctor   new doctor to register
     * @param password password of the new doctor in plain text
     * @return true if the doctor has been created
     * @throws SQLException if the username already exists or the database fails
     */
    public static boolean registerDoctor(Doctor doctor, String password)
            throws SQLException {

        String sql = "INSERT INTO doctors(username, password) VALUES(?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, doctor.getUsername());
            statement.setString(2, hashPassword(password));

            statement.executeUpdate();

            return true;
        }
    }

    /**
     * Checks if the credentials of a doctor are correct. The username is
     * obtained from the Doctor object, and the received password is converted
     * into its hash and compared with the hash stored in the database.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that looks for a doctor with the username contained
     *    in the Doctor object and the hash of the received password.
     * 3. Executes the query.
     * 4. Returns true if a row has been found, and false otherwise.
     *
     * @param doctor   doctor whose credentials are checked
     * @param password password of the doctor in plain text
     * @return true if the credentials are correct
     * @throws SQLException if the database fails
     */
    public static boolean validateDoctorLogin(Doctor doctor, String password)
            throws SQLException {

        String sql = "SELECT 1 FROM doctors WHERE username = ? AND password = ?";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, doctor.getUsername());
            statement.setString(2, hashPassword(password));

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Gets the usernames of all the registered patients, so a doctor can select one of them.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Executes a query that gets the usernames ordered alphabetically.
     * 3. Adds each username to a list.
     * 4. Returns the list, which is empty if there are no patients.
     *
     * @return list with the usernames of the patients
     * @throws SQLException if the database fails
     */
    public static List<String> listPatients() throws SQLException {

        String sql="SELECT username FROM patients ORDER BY username";

        List<String> patients=new ArrayList<>();

        try (Connection connection=connect();
             Statement statement=connection.createStatement();
             ResultSet result=statement.executeQuery(sql)) {

            while (result.next()) {
                patients.add(result.getString("username"));
            }
        }

        return patients;
    }

    /**
     * Checks if a patient represented by a Patient object is registered.
     * It is used before answering a request of a doctor about a patient,
     * to refuse requests about patients that do not exist.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that looks for the patient using the username
     *    contained in the Patient object.
     * 3. Executes the query.
     * 4. Returns true if a row has been found, and false otherwise.
     *
     * @param patient patient whose existence is checked
     * @return true if the patient exists
     * @throws SQLException if the database fails
     */
    public static boolean patientExists(Patient patient) throws SQLException {

        String sql = "SELECT 1 FROM patients WHERE username = ?";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Gets all the symptom reports that a patient has sent, from the oldest
     * to the newest, using the username contained in the Patient object.
     * Each report is an array with five texts: the date and time, daytime
     * sleepiness, morning headache, nighttime awakenings and non-restorative
     * sleep. The four symptoms are "true" or "false".
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that gets the symptoms using the username of the
     *    Patient object.
     * 3. Executes the query.
     * 4. For each row, creates an array with the date and the four symptoms
     *    as texts.
     * 5. Returns the list of arrays, which is empty if the patient has sent
     *    no reports.
     *
     * @param patient patient whose symptoms are requested
     * @return list of symptom reports
     * @throws SQLException if the database fails
     */
    public static List<String[]> getSymptoms(Patient patient) throws SQLException {

        String sql = "SELECT date_time, daytime_sleepiness, morning_headache, " +
                "nighttime_awakenings, non_restorative_sleep " +
                "FROM symptoms WHERE username = ? ORDER BY id";

        List<String[]> symptoms = new ArrayList<>();

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    symptoms.add(new String[]{
                            result.getString("date_time"),
                            String.valueOf(result.getBoolean("daytime_sleepiness")),
                            String.valueOf(result.getBoolean("morning_headache")),
                            String.valueOf(result.getBoolean("nighttime_awakenings")),
                            String.valueOf(result.getBoolean("non_restorative_sleep"))
                    });
                }
            }
        }

        return symptoms;
    }

    /**
     * Gets all the monitoring acquisitions of a patient represented by a
     * Patient object. Each acquisition is an array with four texts: the
     * identifier, the start time, the end time and the status. The end time
     * is an empty text if the acquisition has not finished.
     * The acquisitions are linked to the patient through the table of sessions.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that joins the acquisitions with the sessions of
     *    the patient.
     * 3. Gets the username from the Patient object and executes the query.
     * 4. For each row, creates an array with the identifier, the times and
     *    the status.
     * 5. Returns the list of arrays, which is empty if the patient has
     *    no acquisitions.
     *
     * @param patient patient whose acquisitions are requested
     * @return list of acquisitions
     * @throws SQLException if the database fails
     */
    public static List<String[]> getAcquisitions(Patient patient)
            throws SQLException {

        String sql = "SELECT a.acquisition_id, a.start_time, a.end_time, a.status " +
                "FROM acquisitions a JOIN sessions s ON a.session_id = s.session_id " +
                "WHERE s.username = ? ORDER BY a.acquisition_id";

        List<String[]> acquisitions = new ArrayList<>();

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {

                    String endTime = result.getString("end_time");

                    acquisitions.add(new String[]{
                            String.valueOf(result.getInt("acquisition_id")),
                            result.getString("start_time"),
                            endTime == null ? "" : endTime,
                            result.getString("status")
                    });
                }
            }
        }

        return acquisitions;
    }

    /**
     * Gets the path of the file of one acquisition, but only if the acquisition
     * belongs to the patient represented by the Patient object.
     * The doctor never sends a path, so he or she cannot request an arbitrary
     * file path from the server.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that looks for the acquisition with the given
     *    identifier among the sessions of the patient.
     * 3. Sets the acquisition identifier and the username obtained from
     *    the Patient object.
     * 4. Executes the query.
     * 5. If a row is found, returns the path of the file.
     * 6. If not, returns null.
     *
     * @param acquisitionId identifier of the acquisition
     * @param patient       patient that owns the acquisition
     * @return path of the file, or null if the acquisition does not exist
     *         or does not belong to the patient
     * @throws SQLException if the database fails
     */
    public static String getAcquisitionFilePath(int acquisitionId, Patient patient)
            throws SQLException {

        String sql = "SELECT a.file_path " +
                "FROM acquisitions a JOIN sessions s ON a.session_id = s.session_id " +
                "WHERE a.acquisition_id = ? AND s.username = ?";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, acquisitionId);
            statement.setString(2, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getString("file_path");
                }
            }
        }

        return null;
    }

    /**
     * Stores a clinical note written by a Doctor about a Patient.
     * The note goes in its own table, so the original symptoms and
     * measurements are not modified. The date and time of the note
     * are the moment in which it is stored.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares the insertion of the note with its parameters.
     * 3. Gets the usernames from the Doctor and Patient objects.
     * 4. Sets the content of the note and the current date and time.
     * 5. Executes the insertion.
     *
     * @param doctor  doctor who writes the note
     * @param patient patient the note is about
     * @param content text of the note
     * @throws SQLException if the database fails
     */
    public static void addNote(Doctor doctor, Patient patient, String content)
            throws SQLException {

        String sql = "INSERT INTO notes (doctor_username, patient_username, content, date_time) " +
                "VALUES (?, ?, ?, ?)";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, doctor.getUsername());
            statement.setString(2, patient.getUsername());
            statement.setString(3, content);
            statement.setString(4, LocalDateTime.now().toString());

            statement.executeUpdate();
        }
    }

    /**
     * Gets all the notes written about a patient represented by a Patient
     * object, from the oldest to the newest.
     * Each note is an array with three texts: the date and time,
     * the doctor who wrote it and the text.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that gets the notes of the patient.
     * 3. Gets the username from the Patient object and executes the query.
     * 4. For each row, creates an array with the date, the doctor and the text.
     * 5. Returns the list of arrays, which is empty if the patient has no notes.
     *
     * @param patient patient whose notes are requested
     * @return list of notes
     * @throws SQLException if the database fails
     */
    public static List<String[]> getNotes(Patient patient) throws SQLException {

        String sql = "SELECT date_time, doctor_username, content " +
                "FROM notes WHERE patient_username = ? ORDER BY note_id";

        List<String[]> notes = new ArrayList<>();

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    notes.add(new String[]{
                            result.getString("date_time"),
                            result.getString("doctor_username"),
                            result.getString("content")
                    });
                }
            }
        }

        return notes;
    }
    /**
     * Gets the file path of the most recent active acquisition for a patient
     * represented by a Patient object, or null if no acquisition is active.
     *
     * Steps followed by the method:
     * 1. Opens a connection with the database.
     * 2. Prepares a query that looks for active acquisitions belonging
     *    to the patient, ordered by acquisition identifier in descending order.
     * 3. Gets the username from the Patient object and executes the query.
     * 4. If an active acquisition is found, returns its file path.
     * 5. If no active acquisition is found, returns null.
     *
     * @param patient patient whose active acquisition is requested
     * @return path of the active acquisition file, or null if none is active
     * @throws SQLException if the database fails
     */
    public static String getActiveAcquisitionFilePath(Patient patient)
            throws SQLException {

        String sql = "SELECT a.file_path " +
                "FROM acquisitions a JOIN sessions s ON a.session_id = s.session_id " +
                "WHERE s.username = ? AND a.status = 'ACTIVE' " +
                "ORDER BY a.acquisition_id DESC LIMIT 1";

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, patient.getUsername());

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getString("file_path");
                }
            }
        }

        return null;
    }

}

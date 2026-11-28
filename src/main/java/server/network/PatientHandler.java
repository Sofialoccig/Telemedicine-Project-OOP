package server.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.Objects;


import server.database.DatabaseManager;
import server.HospitalServer;
import server.models.Patient;
import server.models.symptoms.SymptomType;
import server.models.symptoms.Symptoms;
import server.storage.PhysiologicalFileManager;

/**
 * Manages communication with an individual patient.
 *
 * Each patient connection is handled by an independent
 * thread, allowing multiple patients to communicate
 * with the hospital server simultaneously.
 */
public class PatientHandler implements Runnable {

    private static final int NO_ID = -1;
    private static final String SIGNAL_TYPES = "ECG,EMG";

    private final Socket patientSocket;

    private Patient currentPatient;

    private int sessionId = NO_ID;
    private int acquisitionId = NO_ID;

    private boolean receivingSignals;
    private boolean signalError;

    private String signalFileName;

    /**
     * Creates a handler for an individual patient connection.
     *
     * @param patientSocket socket assigned to the patient
     */
    public PatientHandler(Socket patientSocket) {
        this.patientSocket = Objects.requireNonNull(patientSocket);
    }

    /**
     * Reads incoming UTF-8 protocol messages and processes
     * them until the patient disconnects.
     *
     * Active acquisitions and sessions are closed when
     * the connection terminates.
     */
    @Override
    public void run() {

        try (Socket socket = patientSocket;

             BufferedReader input = new BufferedReader(
                     new InputStreamReader(
                             socket.getInputStream(),
                             StandardCharsets.UTF_8));

             PrintWriter output = new PrintWriter(
                     new OutputStreamWriter(
                             socket.getOutputStream(),
                             StandardCharsets.UTF_8), true)) {

            String message;

            while ((message = input.readLine()) != null) {

                if (!handleMessage(message, output)) {
                    break;
                }
            }

        } catch (IOException e) {

            System.err.println(
                    "Patient connection ended: " + e.getMessage());

        } finally {

            closeSession();

            HospitalServer.activeClients.decrementAndGet();

            System.out.println(
                    "Patient disconnected. Active clients: "
                            + HospitalServer.activeClients.get());
        }
    }

    /**
     * Identifies the protocol command and delegates its
     * processing to the corresponding method.
     *
     * @param message incoming protocol message
     * @param output writer used to send server responses
     * @return false when disconnection is requested
     */
    private boolean handleMessage(
            String message, PrintWriter output) {

        String[] parts = message.split("\\|", -1);

        switch (parts[0]) {

            case "REGISTER" ->
                    output.println(handleRegister(parts));

            case "LOGIN" ->
                    output.println(handleLogin(parts));

            case "SYMPTOMS" ->
                    output.println(handleSymptoms(parts));

            case "SIGNAL_START" ->
                    output.println(handleSignalStart(parts));

            case "SIGNAL_DATA" ->
                    handleSignalData(parts);

            case "SIGNAL_END", "SIGNAL_END_ERROR" ->
                    output.println(handleSignalEnd(parts));

            case "DISCONNECT" -> {
                return false;
            }

            default ->
                    output.println("ERROR_UNKNOWN_COMMAND");
        }

        return true;
    }

    /**
     * Registers a new patient after validating the
     * supplied credentials.
     *
     * @param parts registration message fields
     * @return registration protocol response
     */
    private String handleRegister(String[] parts) {

        if (parts.length != 3
                || !validCredentials(parts[1], parts[2])) {

            return "REGISTER_ERROR";
        }

        try {

            Patient patient = new Patient(parts[1]);

            DatabaseManager.registerPatient(
                    patient.getUsername(), parts[2]);

            return "REGISTER_OK";

        } catch (SQLException e) {

            return "REGISTER_ERROR";
        }
    }

    /**
     * Authenticates a patient and creates a monitoring session.
     *
     * @param parts login message fields
     * @return authentication protocol response
     */
    private String handleLogin(String[] parts) {

        if (parts.length != 3
                || sessionId != NO_ID
                || !validCredentials(parts[1], parts[2])) {

            return "LOGIN_ERROR";
        }

        try {

            Patient patient = new Patient(parts[1]);

            boolean valid = DatabaseManager.validateLogin(
                    patient.getUsername(), parts[2]);

            if (!valid) {
                return "LOGIN_ERROR";
            }

            sessionId = DatabaseManager.createSession(
                    patient.getUsername());

            currentPatient = patient;

            System.out.println(
                    "Patient " + currentPatient.getUsername()
                            + " logged in. Session ID: " + sessionId);

            return "LOGIN_OK";

        } catch (SQLException e) {

            System.err.println(
                    "Login error: " + e.getMessage());

            return "LOGIN_ERROR";
        }
    }

    /**
     * Checks whether a message belongs to the currently
     * authenticated patient.
     *
     * @param parts protocol message fields
     * @return true if the patient identity is valid
     */
    private boolean belongsToPatient(String[] parts) {

        return parts.length >= 2
                && currentPatient != null
                && sessionId != NO_ID
                && currentPatient.getUsername().equals(parts[1]);
    }

    /**
     * Processes a symptom report and stores it in the database.
     *
     * Available symptoms are obtained dynamically from
     * the SymptomType enumeration.
     *
     * @param parts symptom message fields
     * @return symptom submission protocol response
     */
    private String handleSymptoms(String[] parts) {

        if (!belongsToPatient(parts)
                || parts.length != 2 + SymptomType.values().length) {

            return "SYMPTOMS_ERROR";
        }

        try {

            EnumSet<SymptomType> selected =
                    EnumSet.noneOf(SymptomType.class);

            int index = 2;

            for (SymptomType type : SymptomType.values()) {

                boolean present = parseBooleanField(
                        parts[index++],
                        type.getProtocolKey());

                if (present) {
                    selected.add(type);
                }
            }

            Symptoms symptoms = new Symptoms(selected);

            DatabaseManager.saveSymptoms(
                    currentPatient.getUsername(),
                    sessionId,
                    symptoms.isDaytimeSleepiness(),
                    symptoms.isMorningHeadache(),
                    symptoms.isNighttimeAwakenings(),
                    symptoms.isNonRestorativeSleep());

            System.out.println("Symptoms saved successfully.");

            return "SYMPTOMS_OK";

        } catch (SQLException | IllegalArgumentException e) {

            System.err.println(
                    "Symptoms error: " + e.getMessage());

            return "SYMPTOMS_ERROR";
        }
    }

    /**
     * Starts a physiological signal acquisition.
     *
     * Creates the recording file and its corresponding
     * acquisition record in the database.
     *
     * @param parts acquisition start message fields
     * @return acquisition start protocol response
     */
    private String handleSignalStart(String[] parts) {

        if (parts.length != 3
                || !belongsToPatient(parts)
                || !SIGNAL_TYPES.equals(parts[2])
                || receivingSignals) {

            return "SIGNAL_START_ERROR";
        }

        try {

            signalFileName =
                    PhysiologicalFileManager.startSignalRecording(
                            currentPatient.getUsername(),
                            sessionId);

            acquisitionId = DatabaseManager.createAcquisition(
                    sessionId, signalFileName);

            receivingSignals = true;
            signalError = false;

            System.out.println(
                    "Acquisition started. ID: " + acquisitionId);

            return "SIGNAL_START_OK";

        } catch (IOException | SQLException e) {

            System.err.println(
                    "Error starting recording: " + e.getMessage());

            if (signalFileName != null
                    && acquisitionId == NO_ID) {

                try {

                    Files.deleteIfExists(Path.of(signalFileName));

                } catch (IOException ex) {

                    System.err.println(
                            "Error deleting incomplete recording: "
                                    + ex.getMessage());
                }
            }

            resetAcquisition();

            return "SIGNAL_START_ERROR";
        }
    }

    /**
     * Validates and stores a block of physiological samples.
     *
     * Rejects empty, non-numeric and non-finite values.
     * This command does not generate an immediate response.
     *
     * @param parts signal data message fields
     */
    private void handleSignalData(String[] parts) {

        if (parts.length != 4
                || !belongsToPatient(parts)
                || !receivingSignals
                || !("ECG".equals(parts[2])
                || "EMG".equals(parts[2]))) {

            signalError = true;

            System.err.println("Invalid SIGNAL_DATA message.");

            return;
        }

        try {

            String[] samples = parts[3].split(",", -1);

            for (String sample : samples) {

                double value = Double.parseDouble(sample);

                if (!Double.isFinite(value)) {

                    throw new IllegalArgumentException(
                            "Non-finite signal sample");
                }
            }

            PhysiologicalFileManager.appendSignalData(
                    signalFileName,
                    parts[2],
                    parts[3]);

            System.out.println(
                    "Received " + samples.length
                            + " samples of " + parts[2]);

        } catch (IOException | IllegalArgumentException e) {

            signalError = true;

            System.err.println(
                    "Error processing signal data: "
                            + e.getMessage());
        }
    }

    /**
     * Finalizes an active physiological acquisition.
     *
     * The acquisition is marked as interrupted if either
     * the client or the server detected an error.
     *
     * @param parts acquisition end message fields
     * @return acquisition end protocol response
     */
    private String handleSignalEnd(String[] parts) {

        if (parts.length != 3
                || !belongsToPatient(parts)
                || !receivingSignals
                || !SIGNAL_TYPES.equals(parts[2])) {

            return "SIGNAL_END_ERROR";
        }

        boolean interrupted = signalError
                || "SIGNAL_END_ERROR".equals(parts[0]);

        String status = interrupted
                ? "INTERRUPTED"
                : "COMPLETED";

        boolean saved = finishAcquisition(status);

        if (saved) {

            System.out.println(
                    "Acquisition finished: " + status);

            resetAcquisition();
        }

        return saved && !interrupted
                ? "SIGNAL_END_OK"
                : "SIGNAL_END_ERROR";
    }

    /**
     * Finalizes the recording file and its corresponding
     * database acquisition.
     *
     * @param status final acquisition status
     * @return true if both storage operations succeeded
     */
    private boolean finishAcquisition(String status) {

        boolean txtSaved = false;
        boolean dbSaved = false;

        try {

            PhysiologicalFileManager.endSignalRecording(
                    signalFileName, status);

            txtSaved = true;

        } catch (IOException e) {

            System.err.println(
                    "Error finishing TXT: " + e.getMessage());
        }

        try {

            DatabaseManager.endAcquisition(
                    acquisitionId, status);

            dbSaved = true;

        } catch (SQLException e) {

            System.err.println(
                    "Error finishing acquisition: "
                            + e.getMessage());
        }

        return txtSaved && dbSaved;
    }

    /**
     * Resets the state associated with the previous
     * physiological acquisition.
     */
    private void resetAcquisition() {

        acquisitionId = NO_ID;
        signalFileName = null;

        receivingSignals = false;
        signalError = false;
    }

    /**
     * Closes the current patient session.
     *
     * Any acquisition that remains active is marked
     * as interrupted before closing the session.
     */
    private void closeSession() {

        if (acquisitionId != NO_ID) {

            finishAcquisition("INTERRUPTED");
        }

        if (sessionId != NO_ID) {

            try {

                DatabaseManager.endSession(sessionId);

            } catch (SQLException e) {

                System.err.println(
                        "Error closing session: "
                                + e.getMessage());
            }
        }
    }

    /**
     * Validates and extracts a boolean symptom field.
     *
     * @param field field formatted as name=value
     * @param expectedName expected protocol field name
     * @return boolean value of the symptom
     * @throws IllegalArgumentException if the field is invalid
     */
    private boolean parseBooleanField(
            String field, String expectedName) {

        String[] parts = field.split("=", -1);

        if (parts.length != 2
                || !expectedName.equals(parts[0])
                || !("true".equals(parts[1])
                || "false".equals(parts[1]))) {

            throw new IllegalArgumentException(
                    "Invalid symptom field: " + expectedName);
        }

        return Boolean.parseBoolean(parts[1]);
    }

    /**
     * Validates patient credentials using the Patient
     * model and the restrictions of the text protocol.
     *
     * @param username patient username
     * @param password patient password
     * @return true if the credentials have a valid format
     */
    private boolean validCredentials(
            String username, String password) {

        try {

            new Patient(username);

        } catch (IllegalArgumentException e) {

            return false;
        }

        return password != null
                && !password.isEmpty()
                && !password.contains("|")
                && username.chars()
                .noneMatch(Character::isISOControl)
                && password.chars()
                .noneMatch(Character::isISOControl);
    }
}
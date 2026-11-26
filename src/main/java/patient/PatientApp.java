package patient;

import patient.bitalino.BitalinoManager;
import patient.model.Patient;
import patient.model.symptoms.Symptoms;
import patient.model.symptoms.SymptomType;
import patient.network.PatientClient;
import patient.network.PatientClientException;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Console application for patients in the telemonitoring system.
 *
 * Manages user interaction, authentication, symptom reporting
 * and physiological signal acquisition.
 *
 * Network communication is delegated to PatientClient and
 * physiological acquisition is delegated to BitalinoManager.
 */
public class PatientApp {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;
    private static final int SAMPLING_RATE = 100;
    private static final int BLOCK_SIZE = 500;

    private final Scanner scanner;
    private final PatientClient client;

    private Patient currentPatient;

    private boolean connected;
    private boolean running;

    /**
     * Creates a patient console application.
     *
     * @param scanner scanner used to read user input
     * @param client client responsible for network communication
     */
    public PatientApp(Scanner scanner, PatientClient client) {
        this.scanner = Objects.requireNonNull(scanner);
        this.client = Objects.requireNonNull(client);
        this.currentPatient = null;
        this.connected = false;
        this.running = true;
    }

    /**
     * Entry point of the patient console application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {

        try (Scanner scanner = new Scanner(System.in)) {

            PatientClient client = new PatientClient();

            PatientApp application =
                    new PatientApp(scanner, client);

            application.run();
        }
    }

    /**
     * Runs the application until the patient exits.
     *
     * Selects the appropriate menu according to the
     * connection and authentication states.
     */
    public void run() {

        try {

            while (running) {

                try {

                    if (!connected) {
                        showConnectionMenu();

                    } else if (currentPatient == null) {
                        showAuthenticationMenu();

                    } else {
                        showPatientMenu();
                    }

                } catch (PatientClientException ex) {
                    handleConnectionError();

                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    running = false;
                }
            }

        } finally {
            disconnectSafely();
        }

        System.out.println("Application closed");
    }

    /**
     * Displays the connection menu.
     *
     * Allows the user to connect to the hospital server
     * or exit the application.
     */
    private void showConnectionMenu() {

        System.out.println("\n===== CONNECTION MENU =====");
        System.out.println("1. Connect");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");

        String option = scanner.nextLine();

        switch (option) {

            case "1":
                connectToServer();
                break;

            case "0":
                running = false;
                break;

            default:
                System.out.println("Invalid option. Try again.");
        }
    }

    /**
     * Reads the server configuration and establishes
     * a connection with the hospital server.
     *
     * Default connection parameters are used when
     * the user leaves the corresponding fields empty.
     */
    private void connectToServer() {

        System.out.print(
                "Server address [" + DEFAULT_HOST + "]: ");

        String host = scanner.nextLine().strip();

        if (host.isEmpty()) {
            host = DEFAULT_HOST;
        }

        System.out.print(
                "Server port [" + DEFAULT_PORT + "]: ");

        String portInput = scanner.nextLine().strip();

        int port = DEFAULT_PORT;

        if (!portInput.isEmpty()) {

            try {
                port = Integer.parseInt(portInput);

                if (port < 1 || port > 65535) {
                    System.out.println("Invalid port number.");
                    return;
                }

            } catch (NumberFormatException ex) {
                System.out.println("Invalid port number.");
                return;
            }
        }

        try {

            client.connect(host, port);

            connected = true;
            currentPatient = null;

            System.out.println(
                    "Connected to hospital server.");

        } catch (PatientClientException ex) {

            connected = false;

            System.err.println(
                    "Connection failed: hospital server unavailable.");
        }
    }

    /**
     * Displays the authentication menu.
     *
     * @throws PatientClientException if communication fails
     */
    private void showAuthenticationMenu()
            throws PatientClientException {

        System.out.println("\n===== TELEMEDICINE SYSTEM =====");
        System.out.println("1. Register");
        System.out.println("2. Login");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");

        String option = scanner.nextLine();

        switch (option) {

            case "1":
                authenticate(true);
                break;

            case "2":
                authenticate(false);
                break;

            case "0":
                running = false;
                break;

            default:
                System.out.println("Invalid option. Try again.");
        }
    }

    /**
     * Registers or authenticates a patient.
     *
     * Creates a Patient object from the validated username.
     * Successful registration is followed by automatic login.
     *
     * @param registerFirst true to register before login
     * @throws PatientClientException if communication fails
     */
    private void authenticate(boolean registerFirst)
            throws PatientClientException {

        System.out.print("Username: ");
        String username = scanner.nextLine().strip();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        String error = validateCredentials(username, password);

        if (error != null) {
            System.out.println(error);
            return;
        }

        Patient patient = new Patient(username);

        if (registerFirst) {

            boolean registered =
                    client.register(patient, password);

            if (!registered) {
                System.out.println("Registration failed");
                return;
            }

            System.out.println("Registration successful");
        }

        boolean authenticated =
                client.login(patient, password);

        if (authenticated) {

            currentPatient = patient;

            System.out.println("Login successful");

        } else {

            System.out.println(registerFirst
                    ? "Automatic login failed"
                    : "Invalid credentials");
        }
    }

    /**
     * Displays the authenticated patient menu.
     *
     * @throws PatientClientException if communication fails
     * @throws InterruptedException if acquisition is interrupted
     */
    private void showPatientMenu()
            throws PatientClientException, InterruptedException {

        System.out.println("\n===== PATIENT MENU =====");

        System.out.println(
                "Welcome, " + currentPatient.getUsername());

        System.out.println("1. Send symptoms");
        System.out.println("2. Send signals");
        System.out.println("0. Disconnect");
        System.out.print("Select an option: ");

        String option = scanner.nextLine();

        switch (option) {

            case "1":
                reportSymptoms();
                break;

            case "2":
                acquireSignals();
                break;

            case "0":
                running = false;

                System.out.println(
                        "Disconnecting from hospital server...");
                break;

            default:
                System.out.println("Invalid option. Try again.");
        }
    }

    /**
     * Collects the patient's symptoms and sends them
     * to the hospital server.
     *
     * @throws PatientClientException if communication fails
     */
    private void reportSymptoms()
            throws PatientClientException {

        Symptoms symptoms = collectSymptoms(scanner);

        boolean response =
                client.sendSymptoms(symptoms, currentPatient);

        if (response) {

            System.out.println(
                    "Symptoms successfully stored on the server.");

        } else {

            System.out.println(
                    "Failed to store symptoms on the server.");
        }
    }

    /**
     * Collects symptoms dynamically using the SymptomType enum.
     *
     * Each symptom reported as present is added to an EnumSet.
     *
     * @param scanner scanner used to read patient responses
     * @return symptom report containing the selected symptoms
     */
    static Symptoms collectSymptoms(Scanner scanner) {

        EnumSet<SymptomType> selectedSymptoms =
                EnumSet.noneOf(SymptomType.class);

        System.out.println("\nEnter your symptoms:");

        for (SymptomType type : SymptomType.values()) {

            if (askYesNo(scanner, type.getDisplayName())) {
                selectedSymptoms.add(type);
            }
        }

        return new Symptoms(selectedSymptoms);
    }

    /**
     * Starts physiological signal acquisition using BITalino.
     *
     * Acquisition runs in a separate thread while the main
     * thread waits for the patient to stop the recording.
     *
     * @throws PatientClientException if communication fails
     * @throws InterruptedException if the waiting thread is interrupted
     */
    private void acquireSignals()
            throws PatientClientException, InterruptedException {

        System.out.print(
                "BITalino port (leave empty for automatic detection): ");

        String portInput = scanner.nextLine().strip();

        String port = portInput.isEmpty() ? null : portInput;

        Patient patient = currentPatient;

        BitalinoManager manager = new BitalinoManager();

        String response = client.sendSignalStart(patient);

        if (!"SIGNAL_START_OK".equals(response)) {

            System.out.println("Server: " + response);
            return;
        }

        AtomicBoolean acquiring = new AtomicBoolean(true);

        AtomicBoolean acquisitionError =
                new AtomicBoolean(false);

        Thread acquisitionThread = new Thread(() ->
                streamSignals(
                        manager,
                        patient,
                        port,
                        acquiring,
                        acquisitionError
                )
        );

        acquisitionThread.start();

        try {

            System.out.println(
                    "Acquiring signals... Press ENTER to stop.");

            scanner.nextLine();

        } finally {

            acquiring.set(false);
            acquisitionThread.join();
        }

        if (acquisitionError.get()) {

            response = client.sendSignalEndError(patient);

        } else {

            response = client.sendSignalEnd(patient);
        }

        System.out.println("Server: " + response);
    }

    /**
     * Acquires and transmits physiological signal blocks.
     *
     * The BITalino connection is closed when acquisition
     * finishes or an error occurs.
     *
     * @param manager BITalino communication manager
     * @param patient patient associated with the acquisition
     * @param port BITalino port or null for automatic detection
     * @param acquiring flag controlling the acquisition loop
     * @param acquisitionError flag indicating acquisition failure
     */
    private void streamSignals(
            BitalinoManager manager,
            Patient patient,
            String port,
            AtomicBoolean acquiring,
            AtomicBoolean acquisitionError) {

        try {

            manager.startStreaming(port, SAMPLING_RATE);

            while (acquiring.get()) {

                double[][] signals =
                        manager.streamSignals(BLOCK_SIZE);

                client.sendSignals(
                        patient,
                        signals[0],
                        signals[1]
                );
            }

        } catch (Throwable ex) {

            acquisitionError.set(true);

            System.err.println(
                    "Acquisition error: " + ex.getMessage());

        } finally {

            try {

                manager.stopStreaming();

            } catch (Exception ex) {

                acquisitionError.set(true);

                System.err.println(
                        "Error stopping BITalino: "
                                + ex.getMessage());
            }
        }
    }

    /**
     * Handles a network communication failure.
     *
     * Clears the connection and authentication states,
     * allowing the patient to reconnect manually.
     */
    private void handleConnectionError() {

        System.err.println(
                "Connection interrupted: hospital server unavailable.");

        disconnectSafely();
    }

    /**
     * Attempts to disconnect from the hospital server
     * and resets the local application state.
     */
    private void disconnectSafely() {

        try {

            client.disconnectPatient(currentPatient);

        } catch (PatientClientException ex) {

            System.err.println(
                    "Disconnect error: " + ex.getMessage());

        } finally {

            connected = false;
            currentPatient = null;
        }
    }

    /**
     * Asks a yes/no question until a valid answer is received.
     *
     * @param scanner scanner used to read user input
     * @param question question displayed to the patient
     * @return true for yes and false for no
     */
    private static boolean askYesNo(
            Scanner scanner, String question) {

        while (true) {

            System.out.print(question + " (y/n): ");

            String answer = scanner.nextLine().trim();

            if (answer.equalsIgnoreCase("y")) {
                return true;
            }

            if (answer.equalsIgnoreCase("n")) {
                return false;
            }

            System.out.println("Please enter y or n.");
        }
    }

    /**
     * Validates patient authentication credentials.
     *
     * Username validation is delegated to the Patient model.
     * Password validation ensures compatibility with the
     * text-based communication protocol.
     *
     * @param username patient username
     * @param password patient password
     * @return validation error message or null if valid
     */
    static String validateCredentials(
            String username, String password) {

        if (username == null || username.isBlank()) {
            return "Username cannot be empty";
        }

        if (password == null || password.isEmpty()) {
            return "Password cannot be empty";
        }

        if (username.contains("|") || password.contains("|")) {

            return "Username and password cannot contain the character: |";
        }

        if (username.chars().anyMatch(Character::isISOControl)
                || password.chars().anyMatch(Character::isISOControl)) {

            return "Credentials cannot contain control characters";
        }

        try {

            new Patient(username);

        } catch (IllegalArgumentException ex) {

            return "Invalid username";
        }

        return null;
    }
}
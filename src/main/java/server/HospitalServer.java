package server;

import server.database.DatabaseManager;
import server.models.Doctor;
import server.network.PatientHandler;

import java.io.*;
import java.net.*;
import java.sql.SQLException;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;
import server.network.DoctorHandler;

public class HospitalServer {

    // Administrator password stored as an environment variable
    private static final String ADMIN_PASSWORD =
            System.getenv("TELEMEDICINE_ADMIN_PASSWORD");

    private static final int DEFAULT_PATIENT_PORT = 8080;
    private static final int DEFAULT_DOCTOR_PORT = 8081;

    // Counter for connected patients
    public static AtomicInteger activeClients = new AtomicInteger(0);

    // Controls whether the server is running
    private static volatile boolean running = true;

    private static ServerSocket serverSocket;

    // Socket where the doctors connect
    private static ServerSocket doctorServerSocket;

    /**
     * Creates the account of a doctor. It is used by the administrator, because the doctors do
     * not register themselves. It checks that the username and the password are valid before
     * storing the doctor, and returns a message that tells the administrator what happened.
     *
     * Steps followed by the method:
     * 1. Checks that the username and the password are not empty.
     * 2. Checks that they do not contain the character "|", because it separates the fields of
     *    the messages of the protocol and the login of the doctor would fail.
     * 3. Stores the doctor in the database. The password is stored as a hash.
     * 4. Returns a message saying that the doctor has been created.
     * 5. If the database fails, for example because the username already exists, returns a
     *    message with the error.
     *
     * @param username username of the new doctor
     * @param password password of the new doctor in plain text
     * @return message with the result of the operation, to be shown to the administrator
     */
    public static String createDoctor(String username, String password) {

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return "The username and the password cannot be empty.";
        }

        if (username.contains("|") || password.contains("|")) {
            return "The character | is not allowed in the username or in the password.";
        }

        try {
            Doctor doc=new Doctor(username);
            DatabaseManager.registerDoctor(doc, password);
            return "Doctor " + username + " has been created.";

        } catch (SQLException | IllegalArgumentException e) {
            return "The doctor could not be created (the username may already exist): "
                    + e.getMessage();
        }
    }

    /**
     * Accepts incoming doctor connections using the previously
     * initialized doctor server socket.
     * It runs in a separate thread from the patient connection loop.
     *
     * Steps followed by the method:
     * 1. Displays the port on which doctor connections are accepted.
     * 2. Waits for incoming doctor connections while the server is running.
     * 3. Increments the active connections counter when a doctor connects.
     * 4. Creates a DoctorHandler for each connected doctor.
     * 5. Starts a separate thread to handle each doctor connection.
     * 6. Handles socket closure and network errors.
     *
     * @param doctorPort port where doctor connections are accepted
     */
    private static void acceptDoctors(int doctorPort) {

        try {

            System.out.println("Doctors can connect on port " + doctorPort);

            while (running) {

                Socket doctorSocket = doctorServerSocket.accept();

                activeClients.incrementAndGet();

                System.out.println(
                        "A doctor has connected from "
                                + doctorSocket.getInetAddress() + "!"
                );

                // Each doctor is handled in a separate thread
                DoctorHandler handler = new DoctorHandler(doctorSocket);

                Thread doctorThread = new Thread(handler);
                doctorThread.start();
            }

        } catch (SocketException e) {

            if (!running) {
                System.out.println("Doctor port has been closed.");
            } else {
                System.out.println(
                        "Error in doctor network: " + e.getMessage()
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Doctor server error: " + e.getMessage()
            );
        }
    }

    /**
     * Requests a communication port from the administrator.
     * If no value is entered, the default port is used.
     *
     * @param scanner scanner used to read administrator input
     * @param label description of the requested port
     * @param defaultPort default port value
     * @return valid communication port
     */
    private static int readPort(
            Scanner scanner, String label, int defaultPort) {

        while (true) {

            System.out.print(label
                    + " [default: " + defaultPort + "]: ");

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return defaultPort;
            }

            try {

                int port = Integer.parseInt(input);

                if (port >= 1 && port <= 65535) {
                    return port;
                }

            } catch (NumberFormatException e) {
                // Invalid numeric input
            }

            System.out.println(
                    "Invalid port. Enter a number between 1 and 65535.");
        }
    }

    /**
     * Main method of the hospital server. It initializes the database, starts a thread that lets
     * the administrator shut down the server from the console, and accepts the connections of the
     * patients, attending each of them in a separate thread.
     *
     * Steps followed by the method:
     * 1. Sets the port of the server.
     * 2. Creates the tables of the database. If it fails, the server does not start.
     * 3. Checks that the administrator password is configured. If not, the server does not start.
     * 4. Starts the administrator thread, which waits for the command "shutdown" in the console.
     * 5. When the command is entered, asks for the administrator password and, if patients are
     *    connected, asks for confirmation before closing the server.
     * 6. Creates the server socket and waits for patients to connect.
     * 7. For each patient that connects, counts it as an active client and starts a new
     *    PatientHandler in a separate thread.
     * 8. If the server socket is closed, it shows that the server has been turned off. Other
     *    network errors are shown on the console.
     * 9. Starts a thread that accepts the connections of the doctors in their own port, and lets
     *        the administrator create doctors with the command "createdoctor" in the console.
     *
     * @param args command line arguments (not used)
     */
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("""
            ==================================================
                      OSA TELEMEDICINE SYSTEM
                          HOSPITAL SERVER
            ==================================================
            """);

        int port = readPort(
                scanner, "Enter patient port", DEFAULT_PATIENT_PORT);

        int selectedDoctorPort;

        do {

            selectedDoctorPort = readPort(
                    scanner, "Enter doctor port", DEFAULT_DOCTOR_PORT);

            if (selectedDoctorPort == port) {
                System.out.println(
                        "Patient and doctor ports must be different.");
            }

        } while (selectedDoctorPort == port);

        final int doctorPort = selectedDoctorPort;

        System.out.println("\nInitializing server...");

        // Create database tables if they do not exist
        try {
            DatabaseManager.createTables();
            System.out.println("Database initialized successfully.");
        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            return;
        }

        // Check that the administrator password has been configured
        if (ADMIN_PASSWORD == null || ADMIN_PASSWORD.isBlank()) {
            System.err.println(
                    "ERROR: TELEMEDICINE_ADMIN_PASSWORD environment variable is not configured."
            );
            return;
        }

        try {

            serverSocket = new ServerSocket(port);
            doctorServerSocket = new ServerSocket(doctorPort);

        } catch (IOException e) {

            System.err.println(
                    "Unable to start server: " + e.getMessage());

            try {

                if (serverSocket != null) {
                    serverSocket.close();
                }

                if (doctorServerSocket != null) {
                    doctorServerSocket.close();
                }

            } catch (IOException closeError) {

                System.err.println(
                        "Error closing sockets: " + closeError.getMessage());
            }

            return;
        }

        // Admin thread
        Thread adminThread = new Thread(new Runnable() {

            @Override
            public void run() {

                while (running) {

                    String input = scanner.nextLine();

                    if ("shutdown".equalsIgnoreCase(input)) {

                        System.out.print("Enter admin password: ");
                        String password = scanner.nextLine();

                        // Check administrator password
                        if (ADMIN_PASSWORD.equals(password)) {

                            // If patients are connected, ask for confirmation
                            if (activeClients.get() > 0) {

                                System.out.println(
                                        "There are " + activeClients.get()
                                                + " connected patient(s)."
                                );

                                System.out.print(
                                        "Do you want to shut down the server anyway? (y/n): "
                                );

                                String confirmation = scanner.nextLine();

                                if (!confirmation.equalsIgnoreCase("y")) {
                                    System.out.println("Shutdown cancelled.");
                                    continue;
                                }
                            }

                            // Shut down server
                            System.out.println("Closing server safely...");
                            running = false;

                            try {

                                if (serverSocket != null) {
                                    serverSocket.close();
                                }

                                if (doctorServerSocket != null) {
                                    doctorServerSocket.close();
                                }

                            } catch (IOException e) {

                                System.out.println(
                                        "Error closing socket: " + e.getMessage()
                                );
                            }

                            System.exit(0);

                        } else {

                            System.out.println(
                                    "Incorrect password. Access denied."
                            );
                        }
                    }
                    else if ("createdoctor".equalsIgnoreCase(input)) {

                        System.out.print("Enter admin password: ");
                        String password = scanner.nextLine();

                        if (ADMIN_PASSWORD.equals(password)) {

                            System.out.print("Doctor username: ");
                            String doctorUsername = scanner.nextLine();

                            System.out.print("Doctor password: ");
                            String doctorPassword = scanner.nextLine();

                            System.out.println(createDoctor(doctorUsername, doctorPassword));

                        } else {

                            System.out.println(
                                    "Incorrect password. Access denied."
                            );
                        }
                    }
                }

                scanner.close();
            }
        });

        // Start administrator thread
        adminThread.start();

        // Start the thread that accepts the doctors
        Thread doctorAcceptThread = new Thread(new Runnable() {

            @Override
            public void run() {
                acceptDoctors(doctorPort);
            }
        });

        doctorAcceptThread.start();

        // Main server
        try {

            System.out.println("\nServer started successfully.");
            System.out.println("Patient port: " + port);
            System.out.println("Doctor port: " + doctorPort);

            System.out.println("""

        --------------- AVAILABLE COMMANDS ---------------
          createdoctor  - Create a new doctor account
          shutdown      - Shut down the hospital server
        --------------------------------------------------

        Waiting for incoming connections...
        """);

            while (running) {

                Socket patientSocket = serverSocket.accept();

                activeClients.incrementAndGet();

                System.out.println(
                        "A patient has connected from "
                                + patientSocket.getInetAddress() + "!"
                );

                // Each patient is handled in a separate thread
                PatientHandler handler = new PatientHandler(patientSocket);

                Thread clientThread = new Thread(handler);
                clientThread.start();
            }

        } catch (SocketException e) {

            if (!running) {
                System.out.println("Server has been turned off.");
            } else {
                System.out.println(
                        "Error in server network: " + e.getMessage()
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Server error: " + e.getMessage()
            );
        }
    }
}
package server;

import server.database.DatabaseManager;
import server.network.PatientHandler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import server.network.DoctorHandler;

public class ServerGUI extends JFrame {

    private static final int DEFAULT_PATIENT_PORT = 8080;
    private static final int DEFAULT_DOCTOR_PORT = 8081;

    private JTextField patientPortField;
    private JTextField doctorPortField;
    private static final String ADMIN_PASSWORD = System.getenv("TELEMEDICINE_ADMIN_PASSWORD");

    private volatile boolean running = false;
    private ServerSocket serverSocket;
    private ServerSocket doctorServerSocket;

    private JLabel statusLabel;
    private JLabel clientsLabel;
    private JButton startButton;
    private JButton shutdownButton;
    private JButton createDoctorButton;
    private JTextArea logArea;
    private Timer refreshTimer;
    /**
     * Creates the graphical interface of the hospital server.
     *
     * Steps followed by the constructor:
     * 1. Configures the main application window.
     * 2. Creates the server status and active connections indicators.
     * 3. Creates the patient and doctor port configuration fields
     *    with their default values.
     * 4. Creates the server administration buttons.
     * 5. Creates the server activity log.
     * 6. Configures the graphical components and their event listeners.
     */
    public ServerGUI() {
        setTitle("Telemedicine System - Hospital Server");
        setSize(750, 500);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Top panel: Status + Controls
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBorder(new EmptyBorder(15, 15, 5, 15));

        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        statusLabel = new JLabel("Status: Stopped");
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        statusLabel.setForeground(new Color(180, 40, 40));

        clientsLabel = new JLabel("Active Connections: 0");
        clientsLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));

        infoPanel.add(statusLabel);
        infoPanel.add(clientsLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        startButton = new JButton("Start Server");
        shutdownButton = new JButton("Shutdown Server");
        shutdownButton.setEnabled(false);
        createDoctorButton = new JButton("Create Doctor");
        createDoctorButton.setEnabled(false);

        startButton.addActionListener(e -> startServer());
        shutdownButton.addActionListener(e -> requestShutdown());
        createDoctorButton.addActionListener(e -> createDoctor());

        buttonPanel.add(startButton);
        buttonPanel.add(createDoctorButton);
        buttonPanel.add(shutdownButton);

        topPanel.add(infoPanel, BorderLayout.WEST);
        topPanel.add(buttonPanel, BorderLayout.EAST);

        JPanel portPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 5));

        patientPortField = new JTextField(
                String.valueOf(DEFAULT_PATIENT_PORT), 6);

        doctorPortField = new JTextField(
                String.valueOf(DEFAULT_DOCTOR_PORT), 6);

        portPanel.add(new JLabel("Patient port:"));
        portPanel.add(patientPortField);

        portPanel.add(new JLabel("Doctor port:"));
        portPanel.add(doctorPortField);

        topPanel.add(portPanel, BorderLayout.SOUTH);

        // Center panel: Server log
        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("Server Activity Log"));

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);
        add(logPanel, BorderLayout.CENTER);

        // Refresh active patients counter every 500 ms
        refreshTimer = new Timer(500, e ->
                clientsLabel.setText("Active Connections: " + HospitalServer.activeClients.get())
        );
        refreshTimer.start();

        // Safe close with window X button
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (running) {
                    requestShutdown();
                } else {
                    refreshTimer.stop();
                    System.exit(0);
                }
            }
        });

        // Capture System.out and System.err from PatientHandler into the GUI log
        redirectSystemStreams();
    }
    /**
     * Adds a message to the activity log of the window and scrolls to the last message.
     * The update is done in the Swing event thread, so it can be called safely from any thread.
     *
     * @param message message to show in the activity log
     */
    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    /**
     * Redirects the standard output and the standard error of the application to the activity
     * log of the window, so the messages written with System.out and System.err, for example
     * by the PatientHandler, are shown in the graphical interface.
     *
     * Steps followed by the method:
     * 1. Saves the original standard output and standard error.
     * 2. Replaces the standard output with a stream that writes in the activity log.
     * 3. Replaces the standard error with a stream that writes in the activity log.
     */
    private void redirectSystemStreams() {
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;

        System.setOut(new PrintStream(createGuiOutputStream(originalOut), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(createGuiOutputStream(originalErr), true, StandardCharsets.UTF_8));
    }
    /**
     * Creates an output stream that sends the text written in the console to the activity log
     * of the window. Each byte is also written in the original stream, so the console keeps
     * working. The bytes are stored in a buffer until the end of the line, and then the complete
     * line is shown in the log.
     *
     * Steps followed by the stream when a byte is written:
     * 1. Writes the byte in the original stream.
     * 2. If the byte is the end of a line, converts the buffer into text, empties it and shows
     *    the line in the activity log.
     * 3. Otherwise, stores the byte in the buffer, ignoring the carriage return.
     *
     * @param original original stream of the console where the bytes are also written
     * @return the output stream that sends the lines to the activity log
     */
    private OutputStream createGuiOutputStream(PrintStream original) {
        return new OutputStream() {
            private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

            @Override
            public synchronized void write(int b) {
                original.write(b);
                if (b == '\n') {
                    String line = buffer.toString(StandardCharsets.UTF_8);
                    buffer.reset();
                    log(line);
                } else if (b != '\r') {
                    buffer.write(b);
                }
            }
        };
    }
    /**
     * Starts the hospital server using the communication ports
     * selected by the administrator.
     *
     * Steps followed by the method:
     * 1. Validates the patient and doctor communication ports.
     * 2. Initializes the database.
     * 3. Checks that the administrator password is configured.
     * 4. Opens both server sockets.
     * 5. Updates the graphical interface and disables port editing.
     * 6. Starts a background thread to accept doctor connections.
     * 7. Starts a background thread to accept patient connections.
     * 8. Restores the graphical interface when the server stops.
     */
    private void startServer() {

        final int patientPort;
        final int doctorPort;

        // 1. Validate communication ports
        try {

            patientPort = Integer.parseInt(
                    patientPortField.getText().trim());

            doctorPort = Integer.parseInt(
                    doctorPortField.getText().trim());

            if (patientPort < 1 || patientPort > 65535
                    || doctorPort < 1 || doctorPort > 65535) {

                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ports must be numbers between 1 and 65535.",
                    "Invalid Ports",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        if (patientPort == doctorPort) {

            JOptionPane.showMessageDialog(
                    this,
                    "Patient and doctor ports must be different.",
                    "Invalid Ports",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        // 2. Initialize database
        try {

            DatabaseManager.createTables();

            log("Database initialized successfully.");

        } catch (SQLException e) {

            log("Error initializing database: " + e.getMessage());

            JOptionPane.showMessageDialog(
                    this,
                    "Error initializing database: " + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);

            return;
        }

        // 3. Check administrator password
        if (ADMIN_PASSWORD == null || ADMIN_PASSWORD.isBlank()) {

            String msg = "ERROR: TELEMEDICINE_ADMIN_PASSWORD "
                    + "environment variable is not configured.";

            log(msg);

            JOptionPane.showMessageDialog(
                    this,
                    msg,
                    "Configuration Error",
                    JOptionPane.ERROR_MESSAGE);

            return;
        }

        // 4. Open both server sockets
        try {

            serverSocket = new ServerSocket(patientPort);
            doctorServerSocket = new ServerSocket(doctorPort);

        } catch (IOException e) {

            closeServerSockets();

            log("Unable to start server: " + e.getMessage());

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to open server ports: " + e.getMessage(),
                    "Server Error",
                    JOptionPane.ERROR_MESSAGE);

            return;
        }

        // 5. Update graphical interface
        running = true;

        startButton.setEnabled(false);
        shutdownButton.setEnabled(true);
        createDoctorButton.setEnabled(true);

        patientPortField.setEnabled(false);
        doctorPortField.setEnabled(false);

        statusLabel.setText(
                "Status: Running (patients: " + patientPort
                        + ", doctors: " + doctorPort + ")");

        statusLabel.setForeground(new Color(0, 140, 60));

        log("Server started successfully.");
        log("Patient port: " + patientPort);
        log("Doctor port: " + doctorPort);

        // 6. Accept doctors in a background thread
        new Thread(this::acceptDoctors).start();

        // 7. Accept patients in a background thread
        new Thread(() -> {

            try {

                log("Waiting for patients...");

                while (running) {

                    Socket patientSocket = serverSocket.accept();

                    HospitalServer.activeClients.incrementAndGet();

                    log("Patient connected from "
                            + patientSocket.getInetAddress());

                    PatientHandler handler =
                            new PatientHandler(patientSocket);

                    new Thread(handler).start();
                }

            } catch (SocketException e) {

                if (!running) {

                    log("Server has been turned off.");

                } else {

                    log("Server network error: " + e.getMessage());
                }

            } catch (IOException e) {

                log("Server error: " + e.getMessage());

            } finally {

                running = false;

                closeServerSockets();

                SwingUtilities.invokeLater(() -> {

                    statusLabel.setText("Status: Stopped");
                    statusLabel.setForeground(new Color(180, 40, 40));

                    startButton.setEnabled(true);
                    shutdownButton.setEnabled(false);
                    createDoctorButton.setEnabled(false);

                    patientPortField.setEnabled(true);
                    doctorPortField.setEnabled(true);
                });
            }

        }).start();
    }
    /**
     * Handles the shutdown of the server from the graphical interface. It asks for the
     * administrator password and, if it is correct, closes the server socket and ends the
     * application. If there are connected patients, it asks for confirmation first.
     *
     * Steps followed by the method:
     * 1. Shows a dialog to enter the administrator password and stops if it is cancelled.
     * 2. Checks the password. If it is incorrect, shows an error and stops.
     * 3. If there are connected patients, shows a warning and asks for confirmation. If the
     *    administrator does not confirm, stops.
     * 4. Marks the server as not running and closes the server socket.
     * 5. Stops the timer that refreshes the active patients and ends the application.
     */
    private void requestShutdown() {
        JPasswordField passwordField = new JPasswordField();
        int option = JOptionPane.showConfirmDialog(
                this,
                passwordField,
                "Enter Admin Password to Shutdown",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String enteredPassword = new String(passwordField.getPassword());
        if (!ADMIN_PASSWORD.equals(enteredPassword)) {
            log("Incorrect admin password. Shutdown denied.");
            JOptionPane.showMessageDialog(this, "Incorrect password. Access denied.",
                    "Access Denied", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int active = HospitalServer.activeClients.get();
        if (active > 0) {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "There are still " + active + " active connection(s).\nDo you want to shut down the server anyway?",
                    "Active Patients Warning",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) {
                log("Shutdown cancelled.");
                return;
            }
        }

        log("Closing server safely...");
        running = false;
        closeServerSockets();

        refreshTimer.stop();
        System.exit(0);
    }
    /**
     * Accepts incoming doctor connections using the previously
     * initialized doctor server socket.
     *
     * Steps followed by the method:
     * 1. Displays the port on which doctor connections are accepted.
     * 2. Waits for incoming doctor connections while the server is running.
     * 3. Increments the active connections counter when a doctor connects.
     * 4. Creates a DoctorHandler for each connected doctor.
     * 5. Starts a separate thread to handle each doctor connection.
     * 6. Handles socket closure and network errors.
     */
    private void acceptDoctors() {
        try {
            log("Waiting for doctors on port "
                    + doctorServerSocket.getLocalPort() + ".");

            while (running) {
                Socket doctorSocket = doctorServerSocket.accept();
                HospitalServer.activeClients.incrementAndGet();
                log("Doctor connected from " + doctorSocket.getInetAddress());

                DoctorHandler handler = new DoctorHandler(doctorSocket);
                new Thread(handler).start();
            }

        } catch (SocketException e) {
            if (!running) {
                log("Doctor port has been closed.");
            } else {
                log("Doctor network error: " + e.getMessage());
            }
        } catch (IOException e) {
            log("Doctor server error: " + e.getMessage());
        }
    }
    /**
     * Closes the server socket of the patients and the server socket of the doctors, if they are
     * open. Closing them makes the threads that are waiting to accept connections end.
     *
     * Steps followed by the method:
     * 1. If the socket of the patients is open, closes it.
     * 2. If the socket of the doctors is open, closes it.
     * 3. If any of them fails to close, shows the error in the activity log.
     */
    private void closeServerSockets() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            if (doctorServerSocket != null && !doctorServerSocket.isClosed()) {
                doctorServerSocket.close();
            }
        } catch (IOException e) {
            log("Error closing socket: " + e.getMessage());
        }
    }
    /**
     * Lets the administrator create the account of a doctor from the graphical interface. The
     * doctors do not register themselves, so the administrator has to create them. It asks for
     * the administrator password and, if it is correct, for the username and the password of the
     * new doctor, and creates it.
     *
     * Steps followed by the method:
     * 1. Shows a dialog to enter the administrator password and stops if it is cancelled.
     * 2. Checks the password. If it is incorrect, shows an error and stops.
     * 3. Shows a dialog with two fields, the username and the password of the new doctor, and
     *    stops if it is cancelled.
     * 4. Creates the doctor and shows the result in the activity log and in a message.
     */
    private void createDoctor() {
        JPasswordField adminField = new JPasswordField();
        int option = JOptionPane.showConfirmDialog(
                this,
                adminField,
                "Enter Admin Password to Create a Doctor",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        if (!ADMIN_PASSWORD.equals(new String(adminField.getPassword()))) {
            log("Incorrect admin password. Doctor creation denied.");
            JOptionPane.showMessageDialog(this, "Incorrect password. Access denied.",
                    "Access Denied", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        Object[] fields = {"Doctor username:", usernameField, "Doctor password:", passwordField};

        int doctorOption = JOptionPane.showConfirmDialog(
                this,
                fields,
                "New Doctor",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (doctorOption != JOptionPane.OK_OPTION) {
            return;
        }

        String result = HospitalServer.createDoctor(
                usernameField.getText().trim(),
                new String(passwordField.getPassword())
        );

        log(result);
        JOptionPane.showMessageDialog(this, result, "Create Doctor", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ServerGUI gui = new ServerGUI();
            gui.setVisible(true);
        });
    }
}

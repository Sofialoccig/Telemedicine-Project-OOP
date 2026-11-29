package patient;

import patient.bitalino.BitalinoManager;
import patient.network.PatientClient;
import patient.network.PatientClientException;
import patient.model.Patient;
import patient.model.symptoms.Symptoms;
import patient.model.symptoms.SymptomType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Graphical patient application for authentication,
 * symptom reporting and physiological signal acquisition.
 */
public class PatientGUI extends JFrame {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;
    private static final int SAMPLING_RATE = 100;
    private static final int BLOCK_SIZE = 500;

    private final PatientClient client;

    private volatile boolean connected;
    private volatile Patient currentPatient;

    private final AtomicBoolean acquiring =
            new AtomicBoolean(false);

    private final AtomicBoolean acquisitionError =
            new AtomicBoolean(false);

    private final AtomicBoolean connectionLostHandled =
            new AtomicBoolean(false);

    private volatile Thread acquisitionThread;

    private boolean busy;

    private final CardLayout cardLayout = new CardLayout();

    private final JPanel mainPanel =
            new JPanel(cardLayout);

    // Authentication components
    private JTextField ipField;
    private JTextField portField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton registerButton;

    // Patient menu components
    private JLabel welcomeLabel;

    private final EnumMap<SymptomType, JCheckBox> symptomCheckBoxes =
            new EnumMap<>(SymptomType.class);

    private JButton sendSymptomsButton;
    private JTextField bitalinoPortField;
    private JButton startSignalsButton;
    private JButton stopSignalsButton;
    private JLabel signalStatusLabel;
    private JButton disconnectButton;

    // Waveform graphs
    private SignalGraphPanel ecgGraph;
    private SignalGraphPanel emgGraph;

    // Activity log
    private JTextArea logArea;

    /**
     * Creates the patient graphical application
     * with the default network client.
     */
    public PatientGUI() {
        this(new PatientClient());
    }

    /**
     * Creates the graphical application using an
     * injected network client.
     *
     * @param client network client used by the application
     */
    public PatientGUI(PatientClient client) {

        this.client = Objects.requireNonNull(client);

        setTitle("Telemedicine System - Patient Client");
        setSize(680, 740);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        mainPanel.add(buildAuthPanel(), "AUTH");
        mainPanel.add(buildPatientMenuPanel(), "MENU");

        add(mainPanel, BorderLayout.CENTER);
        add(buildLogPanel(), BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent e) {
                handleExit();
            }
        });

        cardLayout.show(mainPanel, "AUTH");
    }

    /**
     * Builds the authentication screen containing
     * the server configuration and patient credentials.
     *
     * @return authentication panel
     */
    private JPanel buildAuthPanel() {

        JPanel panel = new JPanel(new GridBagLayout());

        panel.setBorder(
                new EmptyBorder(20, 30, 20, 30));

        GridBagConstraints gbc =
                new GridBagConstraints();

        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel(
                "TELEMEDICINE SYSTEM",
                SwingConstants.CENTER);

        title.setFont(
                new Font("SansSerif", Font.BOLD, 20));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 20, 0);

        panel.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(6, 6, 6, 6);

        // Server IP
        gbc.gridx = 0;
        gbc.gridy = 1;

        panel.add(new JLabel("Server IP:"), gbc);

        ipField = new JTextField(DEFAULT_HOST, 18);

        gbc.gridx = 1;
        panel.add(ipField, gbc);

        // Server port
        gbc.gridx = 0;
        gbc.gridy = 2;

        panel.add(new JLabel("Server Port:"), gbc);

        portField = new JTextField(
                String.valueOf(DEFAULT_PORT), 18);

        gbc.gridx = 1;
        panel.add(portField, gbc);

        // Username
        gbc.gridx = 0;
        gbc.gridy = 3;

        panel.add(new JLabel("Username:"), gbc);

        usernameField = new JTextField(18);

        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        // Password
        gbc.gridx = 0;
        gbc.gridy = 4;

        panel.add(new JLabel("Password:"), gbc);

        passwordField = new JPasswordField(18);

        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        // Authentication buttons
        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 15, 10));

        loginButton = new JButton("Login");
        registerButton = new JButton("Register");

        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;

        panel.add(buttonPanel, gbc);

        loginButton.addActionListener(
                e -> handleAuth(false));

        registerButton.addActionListener(
                e -> handleAuth(true));

        return panel;
    }

    /**
     * Builds the authenticated patient screen.
     *
     * @return patient menu panel
     */
    private JPanel buildPatientMenuPanel() {

        JPanel container =
                new JPanel(new BorderLayout(10, 10));

        container.setBorder(
                new EmptyBorder(12, 18, 8, 18));

        JPanel headerPanel =
                new JPanel(new BorderLayout());

        welcomeLabel = new JLabel("Welcome, Patient");

        welcomeLabel.setFont(
                new Font("SansSerif", Font.BOLD, 16));

        disconnectButton = new JButton("Disconnect");

        disconnectButton.addActionListener(
                e -> handleDisconnect());

        headerPanel.add(
                welcomeLabel, BorderLayout.WEST);

        headerPanel.add(
                disconnectButton, BorderLayout.EAST);

        container.add(
                headerPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel();

        centerPanel.setLayout(
                new BoxLayout(centerPanel, BoxLayout.Y_AXIS));

        centerPanel.add(buildSymptomsPanel());

        centerPanel.add(Box.createVerticalStrut(8));

        centerPanel.add(buildSignalsPanel());

        container.add(
                centerPanel, BorderLayout.CENTER);

        return container;
    }

    /**
     * Builds the symptom reporting section.
     *
     * Checkboxes are generated dynamically from the
     * available values of the SymptomType enumeration.
     *
     * @return symptom reporting panel
     */
    private JPanel buildSymptomsPanel() {

        JPanel symptomsPanel =
                new JPanel(new BorderLayout(5, 5));

        symptomsPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "1. Daily Symptoms"));

        JPanel checksGrid =
                new JPanel(new GridLayout(0, 2, 8, 4));

        for (SymptomType type : SymptomType.values()) {

            JCheckBox checkBox =
                    new JCheckBox(type.getDisplayName());

            symptomCheckBoxes.put(type, checkBox);

            checksGrid.add(checkBox);
        }

        sendSymptomsButton =
                new JButton("Send Symptoms");

        sendSymptomsButton.addActionListener(
                e -> handleSendSymptoms());

        symptomsPanel.add(
                checksGrid, BorderLayout.CENTER);

        symptomsPanel.add(
                sendSymptomsButton, BorderLayout.SOUTH);

        return symptomsPanel;
    }

    /**
     * Builds the physiological signal acquisition section.
     *
     * Includes BITalino configuration, acquisition controls,
     * status information and live ECG and EMG graphs.
     *
     * @return physiological signals panel
     */
    private JPanel buildSignalsPanel() {

        JPanel signalsPanel =
                new JPanel(new BorderLayout(8, 8));

        signalsPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "2. Physiological Signals (BITalino)"));

        JPanel controlsRow = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 4));

        controlsRow.add(new JLabel("Port:"));

        bitalinoPortField = new JTextField("", 8);

        bitalinoPortField.setToolTipText(
                "Leave empty for automatic port detection");

        controlsRow.add(bitalinoPortField);

        startSignalsButton =
                new JButton("Start Acquisition");

        stopSignalsButton =
                new JButton("Stop Acquisition");

        stopSignalsButton.setEnabled(false);

        startSignalsButton.addActionListener(
                e -> handleStartSignals());

        stopSignalsButton.addActionListener(
                e -> handleStopSignals());

        controlsRow.add(startSignalsButton);
        controlsRow.add(stopSignalsButton);

        signalStatusLabel = new JLabel("Status: Idle");

        JPanel graphsPanel =
                new JPanel(new GridLayout(2, 1, 6, 6));

        ecgGraph = new SignalGraphPanel(
                "ECG Signal", new Color(0, 120, 215));

        emgGraph = new SignalGraphPanel(
                "EMG Signal", new Color(0, 150, 80));

        graphsPanel.add(ecgGraph);
        graphsPanel.add(emgGraph);

        signalsPanel.add(
                controlsRow, BorderLayout.NORTH);

        signalsPanel.add(
                graphsPanel, BorderLayout.CENTER);

        signalsPanel.add(
                signalStatusLabel, BorderLayout.SOUTH);

        return signalsPanel;
    }

    /**
     * Builds the read-only activity log.
     *
     * @return activity log panel
     */
    private JPanel buildLogPanel() {

        JPanel panel =
                new JPanel(new BorderLayout());

        panel.setBorder(
                BorderFactory.createTitledBorder(
                        "Activity Log"));

        logArea = new JTextArea(6, 40);

        logArea.setEditable(false);

        logArea.setFont(
                new Font("Monospaced", Font.PLAIN, 12));

        JScrollPane scrollPane =
                new JScrollPane(logArea);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Adds a message to the activity log on the
     * Swing Event Dispatch Thread.
     *
     * @param message message to display
     */
    private void log(String message) {

        SwingUtilities.invokeLater(() -> {

            logArea.append(message + "\n");

            logArea.setCaretPosition(
                    logArea.getDocument().getLength());
        });
    }

    /**
     * Establishes a connection to the hospital server
     * if a connection is not already active.
     *
     * @param host server hostname or IP address
     * @param port server TCP port
     * @throws PatientClientException if connection fails
     */
    private void ensureConnected(String host, int port)
            throws PatientClientException {

        if (!connected) {

            client.connect(host, port);

            connected = true;

            log("Connected to server at "
                    + host + ":" + port);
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
    private static String validateCredentials(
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

    /**
     * Handles registration and authentication.
     *
     * Network operations are performed in a background
     * thread to keep the graphical interface responsive.
     *
     * @param isRegister true to register before login
     */
    private void handleAuth(boolean isRegister) {

        if (busy) {
            return;
        }

        String username =
                usernameField.getText().strip();

        String password =
                new String(passwordField.getPassword());

        String validationError =
                validateCredentials(
                        username, password);

        if (validationError != null) {

            JOptionPane.showMessageDialog(
                    this,
                    validationError,
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        String host = ipField.getText().trim();

        int port;

        try {

            port = Integer.parseInt(
                    portField.getText().trim());

            if (port < 1 || port > 65535) {

                throw new NumberFormatException(
                        "Port outside valid range");
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Invalid server port.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        if (host.isBlank()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Server IP cannot be empty.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        Patient patient = new Patient(username);

        busy = true;

        connectionLostHandled.set(false);

        setAuthButtonsEnabled(false);

        new Thread(() -> {

            try {

                ensureConnected(host, port);

                if (isRegister) {

                    boolean registered =
                            client.register(patient, password);

                    log(registered
                            ? "Registration successful."
                            : "Registration failed.");

                    if (!registered) {

                        SwingUtilities.invokeLater(() ->
                                JOptionPane.showMessageDialog(
                                        this,
                                        "Registration failed "
                                                + "(username may already exist).",
                                        "Error",
                                        JOptionPane.ERROR_MESSAGE));

                        return;
                    }
                }

                boolean loggedIn =
                        client.login(patient, password);

                if (loggedIn) {

                    currentPatient = patient;

                    log("Login successful as: "
                            + patient.getUsername());

                    SwingUtilities.invokeLater(() -> {

                        welcomeLabel.setText(
                                "Welcome, "
                                        + patient.getUsername());

                        passwordField.setText("");

                        cardLayout.show(mainPanel, "MENU");
                    });

                } else {

                    log("Invalid credentials.");

                    SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Invalid credentials.",
                                    "Login Failed",
                                    JOptionPane.ERROR_MESSAGE));
                }

            } catch (PatientClientException ex) {

                log("Connection error: "
                        + ex.getMessage());

                handleConnectionLost();

            } finally {

                SwingUtilities.invokeLater(() -> {

                    if (!connectionLostHandled.get()) {

                        busy = false;

                        setAuthButtonsEnabled(true);
                    }
                });
            }

        }, "Patient-Authentication").start();
    }

    /**
     * Collects the selected symptoms from the interface.
     *
     * @return symptom report containing selected symptoms
     */
    private Symptoms collectSelectedSymptoms() {

        EnumSet<SymptomType> selected =
                EnumSet.noneOf(SymptomType.class);

        for (SymptomType type : SymptomType.values()) {

            JCheckBox checkBox =
                    symptomCheckBoxes.get(type);

            if (checkBox.isSelected()) {

                selected.add(type);
            }
        }

        return new Symptoms(selected);
    }

    /**
     * Sends the patient's symptom report to the server.
     */
    private void handleSendSymptoms() {

        if (busy || currentPatient == null) {
            return;
        }

        Patient patient = currentPatient;

        Symptoms symptoms = collectSelectedSymptoms();

        busy = true;

        sendSymptomsButton.setEnabled(false);
        startSignalsButton.setEnabled(false);
        disconnectButton.setEnabled(false);

        new Thread(() -> {

            try {

                boolean saved =
                        client.sendSymptoms(symptoms, patient);

                if (saved) {

                    log("Symptoms successfully stored on the server.");

                    SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Symptoms saved successfully!",
                                    "Success",
                                    JOptionPane.INFORMATION_MESSAGE));

                } else {

                    log("Failed to store symptoms.");

                    SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Failed to store symptoms.",
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE));
                }

            } catch (PatientClientException ex) {

                log("Error sending symptoms: "
                        + ex.getMessage());

                handleConnectionLost();

            } finally {

                SwingUtilities.invokeLater(() -> {

                    if (!connectionLostHandled.get()) {

                        restoreIdleControls();
                    }
                });
            }

        }, "Patient-Symptoms").start();
    }

    /**
     * Requests the start of a physiological acquisition
     * and launches BITalino streaming if accepted.
     */
    private void handleStartSignals() {

        if (busy || currentPatient == null) {
            return;
        }

        Patient patient = currentPatient;

        String configuredPort =
                bitalinoPortField.getText().trim();

        String bitalinoPort = configuredPort.isEmpty()
                ? null
                : configuredPort;

        busy = true;

        startSignalsButton.setEnabled(false);
        sendSymptomsButton.setEnabled(false);
        disconnectButton.setEnabled(false);
        bitalinoPortField.setEnabled(false);

        signalStatusLabel.setText("Status: Starting...");

        ecgGraph.clear();
        emgGraph.clear();

        new Thread(() -> {

            try {

                String response =
                        client.sendSignalStart(patient);

                log("Server: " + response);

                if (!"SIGNAL_START_OK".equals(response)) {

                    SwingUtilities.invokeLater(() -> {

                        restoreIdleControls();

                        signalStatusLabel.setText(
                                "Status: Failed to start");
                    });

                    return;
                }

                acquiring.set(true);
                acquisitionError.set(false);

                acquisitionThread = new Thread(
                        () -> streamSignals(patient, bitalinoPort),
                        "Patient-Acquisition");

                acquisitionThread.start();

                SwingUtilities.invokeLater(() -> {

                    stopSignalsButton.setEnabled(true);

                    signalStatusLabel.setText(
                            "Status: Acquiring...");
                });

            } catch (PatientClientException ex) {

                log("Error starting signals: "
                        + ex.getMessage());

                handleConnectionLost();
            }

        }, "Patient-Start-Acquisition").start();
    }

    /**
     * Acquires physiological signals from BITalino,
     * sends sample blocks to the server and updates
     * the live waveform graphs.
     *
     * @param patient authenticated patient
     * @param port BITalino port or null for automatic detection
     */
    private void streamSignals(Patient patient, String port) {

        BitalinoManager manager = null;

        try {

            manager = new BitalinoManager();

            manager.startStreaming(port, SAMPLING_RATE);

            log("BITalino streaming started using "
                    + (port == null
                    ? "automatic port detection"
                    : port));

            while (acquiring.get()) {

                double[][] signals =
                        manager.streamSignals(BLOCK_SIZE);

                client.sendSignals(
                        patient,
                        signals[0],
                        signals[1]);

                ecgGraph.updateData(signals[0]);
                emgGraph.updateData(signals[1]);

                log("Sent block of "
                        + signals[0].length
                        + " ECG/EMG samples.");
            }

        } catch (Throwable ex) {

            acquisitionError.set(true);

            acquiring.set(false);

            log("Acquisition error: "
                    + ex.getMessage());

            SwingUtilities.invokeLater(() -> {

                signalStatusLabel.setText(
                        "Status: Acquisition interrupted. Press Stop.");
            });

        } finally {

            if (manager != null) {

                try {

                    manager.stopStreaming();

                } catch (Exception ex) {

                    acquisitionError.set(true);

                    log("Error stopping BITalino: "
                            + ex.getMessage());
                }
            }
        }
    }

    /**
     * Stops the acquisition, waits for the streaming
     * thread and notifies the hospital server.
     */
    private void handleStopSignals() {

        if (currentPatient == null) {
            return;
        }

        Patient patient = currentPatient;

        stopSignalsButton.setEnabled(false);

        signalStatusLabel.setText("Status: Stopping...");

        acquiring.set(false);

        new Thread(() -> {

            try {

                if (acquisitionThread != null) {

                    acquisitionThread.join();
                }

                String response;

                if (acquisitionError.get()) {

                    response =
                            client.sendSignalEndError(patient);

                } else {

                    response =
                            client.sendSignalEnd(patient);
                }

                log("Server: " + response);

            } catch (PatientClientException ex) {

                log("Error stopping acquisition: "
                        + ex.getMessage());

                handleConnectionLost();

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();

                log("Acquisition stopping interrupted.");

                handleConnectionLost();

            } finally {

                acquisitionThread = null;

                SwingUtilities.invokeLater(() -> {

                    if (!connectionLostHandled.get()) {

                        restoreIdleControls();
                    }
                });
            }

        }, "Patient-Stop-Acquisition").start();
    }

    /**
     * Handles communication failures and allows the
     * patient to reconnect manually.
     */
    private void handleConnectionLost() {

        if (!connectionLostHandled.compareAndSet(
                false, true)) {

            return;
        }

        acquiring.set(false);

        log("Connection interrupted: hospital server unavailable.");

        SwingUtilities.invokeLater(() -> {

            JOptionPane.showMessageDialog(
                    this,
                    "Connection interrupted.\n"
                            + "The hospital server may be unavailable.\n"
                            + "Please reconnect.",
                    "Connection Lost",
                    JOptionPane.WARNING_MESSAGE);

            handleDisconnect();
        });
    }

    /**
     * Disconnects the current patient and returns
     * the application to the authentication screen.
     */
    private void handleDisconnect() {

        busy = true;

        disconnectButton.setEnabled(false);
        startSignalsButton.setEnabled(false);
        stopSignalsButton.setEnabled(false);
        sendSymptomsButton.setEnabled(false);

        setAuthButtonsEnabled(false);

        new Thread(() -> {

            try {

                client.disconnectPatient(currentPatient);

            } catch (PatientClientException ex) {

                log("Disconnect error: "
                        + ex.getMessage());

            } finally {

                connected = false;
                currentPatient = null;

                acquiring.set(false);
                acquisitionError.set(false);

                log("Disconnected from server.");

                SwingUtilities.invokeLater(() -> {

                    usernameField.setText("");
                    passwordField.setText("");

                    clearSymptoms();

                    restoreIdleControls();

                    setAuthButtonsEnabled(true);

                    ecgGraph.clear();
                    emgGraph.clear();

                    cardLayout.show(mainPanel, "AUTH");
                });
            }

        }, "Patient-Disconnect").start();
    }

    /**
     * Clears all symptom selections.
     */
    private void clearSymptoms() {

        for (JCheckBox checkBox : symptomCheckBoxes.values()) {

            checkBox.setSelected(false);
        }
    }

    /**
     * Handles the safe closing of the graphical application.
     */
    private void handleExit() {

        if (busy || acquiring.get()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please finish the current operation before closing.",
                    "Operation Active",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        busy = true;

        new Thread(() -> {

            try {

                if (connected) {

                    client.disconnectPatient(currentPatient);
                }

            } catch (PatientClientException ex) {

                System.err.println(
                        "Disconnect error: " + ex.getMessage());

            } finally {

                System.exit(0);
            }

        }, "Patient-Exit").start();
    }

    /**
     * Enables or disables the authentication controls.
     *
     * @param enabled true to enable the controls
     */
    private void setAuthButtonsEnabled(boolean enabled) {

        loginButton.setEnabled(enabled);
        registerButton.setEnabled(enabled);

        ipField.setEnabled(enabled);
        portField.setEnabled(enabled);
        usernameField.setEnabled(enabled);
        passwordField.setEnabled(enabled);
    }

    /**
     * Restores the patient controls after an operation.
     *
     * Must be executed on the Swing Event Dispatch Thread.
     */
    private void restoreIdleControls() {

        busy = false;

        stopSignalsButton.setEnabled(false);
        startSignalsButton.setEnabled(true);
        sendSymptomsButton.setEnabled(true);
        disconnectButton.setEnabled(true);
        bitalinoPortField.setEnabled(true);

        signalStatusLabel.setText("Status: Idle");
    }

    /**
     * Swing component responsible for displaying
     * a physiological waveform in real time.
     */
    private static class SignalGraphPanel extends JPanel {

        private final String title;
        private final Color lineColor;

        private double[] samples = new double[0];

        /**
         * Creates a waveform visualization panel.
         *
         * @param title signal title
         * @param lineColor waveform color
         */
        public SignalGraphPanel(
                String title, Color lineColor) {

            this.title = title;
            this.lineColor = lineColor;

            setPreferredSize(new Dimension(560, 120));

            setBackground(Color.WHITE);

            setBorder(
                    BorderFactory.createLineBorder(
                            Color.LIGHT_GRAY));
        }

        /**
         * Updates the waveform using a defensive copy
         * of the acquired samples.
         *
         * @param newSamples acquired signal samples
         */
        public void updateData(double[] newSamples) {

            if (newSamples == null) {
                return;
            }

            double[] copy = newSamples.clone();

            SwingUtilities.invokeLater(() -> {

                this.samples = copy;

                repaint();
            });
        }

        /**
         * Removes all displayed samples.
         */
        public void clear() {

            SwingUtilities.invokeLater(() -> {

                this.samples = new double[0];

                repaint();
            });
        }

        /**
         * Draws the waveform using automatic amplitude scaling.
         *
         * @param g graphical drawing context
         */
        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            try {

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();

                // Horizontal reference line
                g2.setColor(new Color(235, 235, 235));

                g2.drawLine(
                        0, height / 2,
                        width, height / 2);

                // Signal title
                g2.setColor(Color.DARK_GRAY);

                g2.setFont(
                        new Font("SansSerif", Font.BOLD, 11));

                g2.drawString(title, 8, 15);

                if (samples.length < 2) {

                    g2.setColor(Color.GRAY);

                    g2.setFont(
                            new Font(
                                    "SansSerif",
                                    Font.ITALIC,
                                    11));

                    g2.drawString(
                            "Waiting for signal data...",
                            8,
                            height / 2 - 4);

                    return;
                }

                double min = samples[0];
                double max = samples[0];

                for (double value : samples) {

                    if (value < min) {
                        min = value;
                    }

                    if (value > max) {
                        max = value;
                    }
                }

                double range = max - min;

                if (range == 0) {
                    range = 1.0;
                }

                int topPadding = 22;
                int bottomPadding = 10;

                int plotHeight =
                        height - topPadding - bottomPadding;

                if (plotHeight <= 0) {
                    return;
                }

                g2.setColor(lineColor);

                g2.setStroke(new BasicStroke(1.5f));

                double xStep =
                        (double) (width - 1)
                                / (samples.length - 1);

                for (int i = 0; i < samples.length - 1; i++) {

                    int x1 = (int) (i * xStep);

                    int x2 = (int) ((i + 1) * xStep);

                    int y1 = topPadding + (int) (
                            (1.0 - (samples[i] - min) / range)
                                    * plotHeight);

                    int y2 = topPadding + (int) (
                            (1.0 - (samples[i + 1] - min) / range)
                                    * plotHeight);

                    g2.drawLine(x1, y1, x2, y2);
                }

            } finally {

                g2.dispose();
            }
        }
    }

    /**
     * Launches the graphical patient application
     * on the Swing Event Dispatch Thread.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {

        Locale.setDefault(Locale.ENGLISH);

        SwingUtilities.invokeLater(() -> {

            PatientGUI gui = new PatientGUI();

            gui.setVisible(true);
        });
    }
}
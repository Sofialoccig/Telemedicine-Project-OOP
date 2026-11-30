
package doctor;

import doctor.network.DoctorClient;
import doctor.network.DoctorClientException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Locale;
import doctor.model.Doctor;
import doctor.model.Patient;
import doctor.model.symptoms.SymptomType;
import doctor.model.symptoms.Symptoms;

/**
 * Graphical doctor portal for authentication, patient history, clinical notes
 * and periodic monitoring of active ECG and EMG acquisitions.
 * Uses a DoctorClient to communicate with the hospital server.
 */
public class DoctorGUI extends JFrame {

    private final DoctorClient client = new DoctorClient();
    private boolean connected = false;

    // Navigation
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainPanel = new JPanel(cardLayout);

    // Login components
    private JTextField ipField;
    private JTextField portField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;

    // Dashboard components
    private JLabel welcomeLabel;
    private JComboBox<Patient> patientCombo;
    private JButton refreshPatientsButton;
    private JButton disconnectButton;

    // Live monitoring components
    private JButton startLiveButton;
    private JButton stopLiveButton;
    private JLabel liveStatusLabel;
    private SignalGraphPanel liveEcgGraph;
    private SignalGraphPanel liveEmgGraph;
    private Timer liveTimer;

    // Clinical records & notes
    private JTextArea recordsArea;
    private JTextField noteField;
    private JButton addNoteButton;

    /**
     * Creates the doctor portal and initializes its login and dashboard views.
     */
    public DoctorGUI() {
        setTitle("Telemedicine System - Doctor Portal");
        setSize(740, 760);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        mainPanel.add(buildLoginPanel(), "LOGIN");
        mainPanel.add(buildDashboardPanel(), "DASHBOARD");

        add(mainPanel, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopLiveMonitoring();
                disconnectSafely();
                System.exit(0);
            }
        });

        cardLayout.show(mainPanel, "LOGIN");
    }

    /**
     * Builds the server connection and doctor authentication form.
     *
     * @return the login panel
     */
    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("DOCTOR PORTAL - TELEMEDICINE", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 20, 0);
        panel.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(6, 6, 6, 6);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Server IP:"), gbc);
        ipField = new JTextField("localhost", 18);
        gbc.gridx = 1;
        panel.add(ipField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Doctor Port:"), gbc);
        portField = new JTextField("8081", 18);
        gbc.gridx = 1;
        panel.add(portField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("Doctor Username:"), gbc);
        usernameField = new JTextField(18);
        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("Password:"), gbc);
        passwordField = new JPasswordField(18);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        loginButton = new JButton("Connect & Login");
        loginButton.addActionListener(e -> handleLogin());
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        panel.add(loginButton, gbc);

        return panel;
    }

    /**
     * Builds the patient selector, live signal graphs and clinical records view.
     *
     * @return the dashboard panel
     */
    private JPanel buildDashboardPanel() {
        JPanel container = new JPanel(new BorderLayout(10, 10));
        container.setBorder(new EmptyBorder(12, 16, 12, 16));

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        welcomeLabel = new JLabel("Doctor Dashboard");
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        disconnectButton = new JButton("Disconnect");
        disconnectButton.addActionListener(e -> handleDisconnect());
        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(disconnectButton, BorderLayout.EAST);

        // Patient selector bar
        JPanel selectorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        selectorPanel.setBorder(BorderFactory.createTitledBorder("Select Patient"));
        patientCombo = new JComboBox<>();
        patientCombo.setPreferredSize(new Dimension(180, 26));
        refreshPatientsButton = new JButton("Refresh List");
        JButton loadRecordsButton = new JButton("Load History");

        refreshPatientsButton.addActionListener(e -> loadPatients());
        loadRecordsButton.addActionListener(e -> loadPatientHistory());

        selectorPanel.add(new JLabel("Patient:"));
        selectorPanel.add(patientCombo);
        selectorPanel.add(refreshPatientsButton);
        selectorPanel.add(loadRecordsButton);

        JPanel northWrapper = new JPanel(new BorderLayout(5, 5));
        northWrapper.add(topBar, BorderLayout.NORTH);
        northWrapper.add(selectorPanel, BorderLayout.SOUTH);
        container.add(northWrapper, BorderLayout.NORTH);

        // Center: Live monitoring + History
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));

        // 1. Real-time monitoring panel
        JPanel livePanel = new JPanel(new BorderLayout(6, 6));
        livePanel.setBorder(BorderFactory.createTitledBorder("Real-Time Physician Monitoring (Active Session)"));

        JPanel liveControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        startLiveButton = new JButton("Start Live Monitoring");
        stopLiveButton = new JButton("Stop Live Monitoring");
        stopLiveButton.setEnabled(false);
        liveStatusLabel = new JLabel("Status: Inactive");

        startLiveButton.addActionListener(e -> startLiveMonitoring());
        stopLiveButton.addActionListener(e -> stopLiveMonitoring());

        liveControls.add(startLiveButton);
        liveControls.add(stopLiveButton);
        liveControls.add(liveStatusLabel);

        JPanel graphsGrid = new JPanel(new GridLayout(2, 1, 6, 6));
        liveEcgGraph = new SignalGraphPanel("Live ECG Signal", new Color(0, 120, 215));
        liveEmgGraph = new SignalGraphPanel("Live EMG Signal", new Color(0, 150, 80));
        graphsGrid.add(liveEcgGraph);
        graphsGrid.add(liveEmgGraph);

        livePanel.add(liveControls, BorderLayout.NORTH);
        livePanel.add(graphsGrid, BorderLayout.CENTER);

        // 2. Clinical records & notes panel
        JPanel recordsPanel = new JPanel(new BorderLayout(6, 6));
        recordsPanel.setBorder(BorderFactory.createTitledBorder("Symptoms, Sessions & Clinical Notes"));

        recordsArea = new JTextArea(10, 45);
        recordsArea.setEditable(false);
        recordsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        recordsPanel.add(new JScrollPane(recordsArea), BorderLayout.CENTER);

        JPanel addNotePanel = new JPanel(new BorderLayout(6, 6));
        noteField = new JTextField();
        addNoteButton = new JButton("Add Clinical Note");
        addNoteButton.addActionListener(e -> handleAddNote());
        addNotePanel.add(new JLabel("New Note:"), BorderLayout.WEST);
        addNotePanel.add(noteField, BorderLayout.CENTER);
        addNotePanel.add(addNoteButton, BorderLayout.EAST);
        recordsPanel.add(addNotePanel, BorderLayout.SOUTH);

        centerPanel.add(livePanel);
        centerPanel.add(Box.createVerticalStrut(8));
        centerPanel.add(recordsPanel);

        container.add(centerPanel, BorderLayout.CENTER);
        return container;
    }

    /**
     * Validates the username and port, then attempts authentication
     * in a background thread.
     */
    private void handleLogin() {
        String ip = ipField.getText().trim();
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());

        Doctor doctor;
        try {
            doctor = new Doctor(user);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid port number.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        loginButton.setEnabled(false);

        new Thread(() -> {
            try {
                client.connect(ip, port);
                connected = true;

                if (client.login(doctor.getUsername(), pass)) {
                    SwingUtilities.invokeLater(() -> {
                        welcomeLabel.setText("Doctor: " + doctor.getUsername());
                        cardLayout.show(mainPanel, "DASHBOARD");
                    });
                    loadPatients();
                } else {
                    disconnectSafely();
                    SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(this, "Incorrect username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE));
                }
            } catch (DoctorClientException ex) {
                disconnectSafely();
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Connection Error", JOptionPane.ERROR_MESSAGE));
            } finally {
                SwingUtilities.invokeLater(() -> loginButton.setEnabled(true));
            }
        }).start();
    }

    /**
     * Retrieves the registered patients from the hospital server
     * and updates the patient selection component.
     * Loads the history of the selected patient when the list is not empty.
     */
    private void loadPatients() {
        new Thread(() -> {
            try {
                List<Patient> patients = client.listPatients();
                SwingUtilities.invokeLater(() -> {
                    patientCombo.removeAllItems();
                    for (Patient p : patients) {
                        patientCombo.addItem(p);
                    }
                    if (!patients.isEmpty()) {
                        loadPatientHistory();
                    }
                });
            } catch (DoctorClientException ex) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, "Error loading patients: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    /**
     * Retrieves the selected patient's symptoms, physiological acquisition
     * records and clinical notes from the hospital server.
     * Formats the retrieved information and displays it in the records area.
     */
    private void loadPatientHistory() {
        Patient selected = (Patient) patientCombo.getSelectedItem();
        if (selected == null) return;
        String patient = selected.getUsername();

        new Thread(() -> {
            try {
                List<String[]> symptoms = client.getSymptoms(patient);
                List<String[]> acquisitions = client.getAcquisitions(patient);
                List<String[]> notes = client.getNotes(patient);

                StringBuilder sb = new StringBuilder();
                sb.append("=== SYMPTOMS (").append(patient).append(") ===\n");
                if (symptoms.isEmpty()) {
                    sb.append("No symptoms reported.\n");
                } else {
                    for (String[] s : symptoms) {
                        Symptoms parsed = DoctorClient.toSymptoms(s);
                        sb.append(DoctorClient.formatDateTime(s[0]));
                        for (SymptomType type : SymptomType.values()) {
                            sb.append(" | ").append(type.getDisplayName()).append(": ")
                                    .append(parsed.hasSymptom(type) ? "yes" : "no");
                        }
                        sb.append("\n");
                    }
                }

                sb.append("\n=== MONITORING SESSIONS ===\n");
                if (acquisitions.isEmpty()) {
                    sb.append("No monitoring sessions.\n");
                } else {
                    for (String[] a : acquisitions) {
                        String end = a[2].isEmpty() ? "-" : DoctorClient.formatDateTime(a[2]);
                        sb.append("Session #").append(a[0])
                                .append(" | Start: ").append(DoctorClient.formatDateTime(a[1]))
                                .append(" | End: ").append(end)
                                .append(" | Status: ").append(a[3]).append("\n");
                    }
                }

                sb.append("\n=== CLINICAL NOTES ===\n");
                if (notes.isEmpty()) {
                    sb.append("No clinical notes yet.\n");
                } else {
                    for (String[] n : notes) {
                        sb.append(DoctorClient.formatDateTime(n[0]))
                                .append(" [").append(n[1]).append("]: ")
                                .append(n[2]).append("\n");
                    }
                }

                SwingUtilities.invokeLater(() -> {
                    recordsArea.setText(sb.toString());
                    recordsArea.setCaretPosition(0);
                });

            } catch (DoctorClientException ex) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, "Error loading history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    /**
     * Submits a clinical note for the selected patient
     * and refreshes the patient history.
     */
    private void handleAddNote() {
        Patient selected = (Patient) patientCombo.getSelectedItem();
        if (selected == null) return;
        String patient = selected.getUsername();
        String text = noteField.getText();

        addNoteButton.setEnabled(false);

        new Thread(() -> {
            try {
                client.addNote(patient, text);
                SwingUtilities.invokeLater(() -> noteField.setText(""));
                loadPatientHistory();
            } catch (DoctorClientException ex) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Note", JOptionPane.WARNING_MESSAGE));
            } finally {
                SwingUtilities.invokeLater(() -> addNoteButton.setEnabled(true));
            }
        }).start();
    }

    /**
     * Starts polling the selected patient every two seconds
     * and updates the monitoring controls.
     */
    private void startLiveMonitoring() {
        Patient selected = (Patient) patientCombo.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a patient first.", "No Patient", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String patient = selected.getUsername();

        startLiveButton.setEnabled(false);
        stopLiveButton.setEnabled(true);
        patientCombo.setEnabled(false);
        liveStatusLabel.setText("Status: Polling live stream for " + patient + "...");
        liveEcgGraph.clear();
        liveEmgGraph.clear();

        // Refresh every 2 seconds while monitoring is active
        liveTimer = new Timer(2000, e -> fetchLiveSignal(patient));
        liveTimer.setInitialDelay(0);
        liveTimer.start();
    }

    /**
     * Requests the active recording and displays up to
     * the latest 500 samples per signal.
     *
     * @param patient username of the monitored patient
     */
    private void fetchLiveSignal(String patient) {
        new Thread(() -> {
            try {
                List<String> lines = client.getActiveSignal(patient);
                if (lines == null) {
                    SwingUtilities.invokeLater(() ->
                            liveStatusLabel.setText("Status: Waiting for " + patient + " to start acquisition..."));
                    return;
                }

                List<Double> ecg = DoctorClient.extractSamples(lines, "ECG");
                List<Double> emg = DoctorClient.extractSamples(lines, "EMG");

                double[] latestEcg = tailArray(ecg, 500);
                double[] latestEmg = tailArray(emg, 500);

                SwingUtilities.invokeLater(() -> {
                    liveStatusLabel.setText("Status: LIVE (" + ecg.size() + " samples received)");
                    liveEcgGraph.updateData(latestEcg);
                    liveEmgGraph.updateData(latestEmg);
                });

            } catch (DoctorClientException ex) {
                SwingUtilities.invokeLater(() -> {
                    liveStatusLabel.setText("Status: Stream error - " + ex.getMessage());
                    stopLiveMonitoring();
                });
            }
        }).start();
    }

    /**
     * Copies the most recent samples into a primitive array.
     *
     * @param list source samples
     * @param maxPoints maximum number of samples to copy (non-negative)
     * @return an array containing the most recent samples in their original order
     */
    private double[] tailArray(List<Double> list, int maxPoints) {
        int start = Math.max(0, list.size() - maxPoints);
        int len = list.size() - start;
        double[] arr = new double[len];
        for (int i = 0; i < len; i++) {
            arr[i] = list.get(start + i);
        }
        return arr;
    }

    /**
     * Stops the polling timer and restores the inactive monitoring controls.
     */
    private void stopLiveMonitoring() {
        if (liveTimer != null) {
            liveTimer.stop();
            liveTimer = null;
        }
        startLiveButton.setEnabled(true);
        stopLiveButton.setEnabled(false);
        patientCombo.setEnabled(true);
        liveStatusLabel.setText("Status: Inactive");
    }

    /**
     * Stops monitoring, disconnects the client and returns to the login view.
     */
    private void handleDisconnect() {
        stopLiveMonitoring();
        disconnectSafely();
        passwordField.setText("");
        recordsArea.setText("");
        liveEcgGraph.clear();
        liveEmgGraph.clear();
        cardLayout.show(mainPanel, "LOGIN");
    }

    /**
     * Attempts to disconnect an active client
     * and resets the local connection flag.
     */
    private void disconnectSafely() {
        if (connected) {
            try {
                client.disconnect();
            } catch (DoctorClientException ignored) {
            }
            connected = false;
        }
    }

    /**
     * Swing component that draws a signal waveform
     * using automatic amplitude scaling.
     */
    private static class SignalGraphPanel extends JPanel {

        private final String title;
        private final Color lineColor;
        private double[] samples = new double[0];

        /**
         * Creates a graph panel with the specified title and waveform color.
         *
         * @param title graph title
         * @param lineColor waveform color
         */
        public SignalGraphPanel(String title, Color lineColor) {
            this.title = title;
            this.lineColor = lineColor;
            setPreferredSize(new Dimension(640, 120));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        }

        /**
         * Copies the supplied samples and requests a repaint.
         * Null input is ignored.
         *
         * @param newSamples samples to display
         */
        public void updateData(double[] newSamples) {
            if (newSamples == null) return;
            this.samples = newSamples.clone();
            repaint();
        }

        /**
         * Removes the displayed samples and requests a repaint.
         */
        public void clear() {
            this.samples = new double[0];
            repaint();
        }

        /**
         * Draws the title, reference line and waveform,
         * or a waiting message if data is insufficient.
         *
         * @param g graphics context supplied by Swing
         */
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            g2.setColor(new Color(235, 235, 235));
            g2.drawLine(0, height / 2, width, height / 2);

            g2.setColor(Color.DARK_GRAY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString(title, 8, 15);

            if (samples.length < 2) {
                g2.setColor(Color.GRAY);
                g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
                g2.drawString("Waiting for active patient signal...", 8, height / 2 - 4);
                return;
            }

            double min = samples[0];
            double max = samples[0];
            for (double v : samples) {
                if (v < min) min = v;
                if (v > max) max = v;
            }
            double range = max - min;
            if (range == 0) range = 1.0;

            int topPad = 22;
            int bottomPad = 10;
            int plotHeight = height - topPad - bottomPad;

            g2.setColor(lineColor);
            g2.setStroke(new BasicStroke(1.5f));

            double xStep = (double) width / (samples.length - 1);
            for (int i = 0; i < samples.length - 1; i++) {
                int x1 = (int) (i * xStep);
                int x2 = (int) ((i + 1) * xStep);
                int y1 = topPad + (int) ((1.0 - (samples[i] - min) / range) * plotHeight);
                int y2 = topPad + (int) ((1.0 - (samples[i + 1] - min) / range) * plotHeight);
                g2.drawLine(x1, y1, x2, y2);
            }
        }
    }

    /**
     * Configures English interface labels and launches the doctor portal
     * on the Swing event dispatch thread.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        Locale.setDefault(Locale.ENGLISH);
        JComponent.setDefaultLocale(Locale.ENGLISH);
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.cancelButtonText", "Cancel");
        UIManager.put("OptionPane.yesButtonText", "Yes");
        UIManager.put("OptionPane.noButtonText", "No");

        SwingUtilities.invokeLater(() -> new DoctorGUI().setVisible(true));
    }
}


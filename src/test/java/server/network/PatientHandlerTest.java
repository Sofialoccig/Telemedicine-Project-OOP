
package server.network;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;

import server.HospitalServer;
import server.database.DatabaseManager;
import server.models.Patient;

import java.io.*;
import java.net.*;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the patient communication protocol.
 *
 * Tests authentication requirements, symptom validation,
 * physiological signal transmission and unexpected disconnections.
 *
 * Each test uses an independent temporary SQLite database
 * and a temporary directory for physiological recordings.
 */
@Isolated
public class PatientHandlerTest {

    private static final String USERNAME =
            "test_" + UUID.randomUUID();

    private static final String PASSWORD = "test123";

    @TempDir
    Path tempDirectory;

    private String previousDatabaseUrl;
    private String previousSignalsDirectory;
    private int initialActiveClients;

    /**
     * Configures isolated storage and registers a test patient
     * before each test.
     *
     * @throws Exception if the test environment cannot be initialized
     */
    @BeforeEach
    void prepareDatabase() throws Exception {

        initialActiveClients =
                HospitalServer.activeClients.get();

        previousDatabaseUrl = System.getProperty(
                "telemedicine.database.url");

        previousSignalsDirectory = System.getProperty(
                "telemedicine.signals.directory");

        System.setProperty(
                "telemedicine.database.url",
                "jdbc:sqlite:" + tempDirectory.resolve("test.db"));

        System.setProperty(
                "telemedicine.signals.directory",
                tempDirectory.resolve("signals").toString());

        DatabaseManager.createTables();

        Patient patient = new Patient(USERNAME);

        assertTrue(DatabaseManager.registerPatient(
                patient, PASSWORD));
    }

    /**
     * Restores the original application configuration
     * and verifies that the active client counter
     * returns to its initial value.
     */
    @AfterEach
    void restoreConfiguration() {

        restoreProperty(
                "telemedicine.database.url",
                previousDatabaseUrl);

        restoreProperty(
                "telemedicine.signals.directory",
                previousSignalsDirectory);

        assertEquals(
                initialActiveClients,
                HospitalServer.activeClients.get(),
                "The active client counter was not restored");
    }

    /**
     * Restores a system property to its previous value.
     *
     * @param key property name
     * @param previousValue original value, or null if undefined
     */
    private void restoreProperty(
            String key, String previousValue) {

        if (previousValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previousValue);
        }
    }

    /**
     * Encapsulates a reusable TCP connection between a test
     * client and a real PatientHandler instance.
     *
     * Implements AutoCloseable to ensure that network resources
     * are released after each test.
     */
    private static class TestConnection implements AutoCloseable {

        private final ServerSocket serverSocket;
        private final Socket clientSocket;
        private final Thread serverThread;
        private final PrintWriter output;
        private final BufferedReader input;

        /**
         * Creates a local TCP connection using an automatically
         * assigned port and starts a patient handler.
         *
         * @throws IOException if the connection cannot be created
         */
        TestConnection() throws IOException {

            serverSocket = new ServerSocket(0);

            serverThread = new Thread(() -> {

                try (Socket socket = serverSocket.accept()) {

                    PatientHandler handler =
                            new PatientHandler(socket);

                    // Reproduce the hospital server's
                    // active client registration.
                    HospitalServer.activeClients.incrementAndGet();

                    handler.run();

                } catch (IOException e) {

                    if (!serverSocket.isClosed()) {
                        e.printStackTrace();
                    }
                }
            });

            serverThread.setDaemon(true);
            serverThread.start();

            clientSocket = new Socket(
                    "localhost", serverSocket.getLocalPort());

            clientSocket.setSoTimeout(15000);

            output = new PrintWriter(
                    clientSocket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8);

            input = new BufferedReader(
                    new InputStreamReader(
                            clientSocket.getInputStream(),
                            StandardCharsets.UTF_8));
        }

        /**
         * Sends a protocol message to the server.
         *
         * @param message protocol message
         */
        void send(String message) {

            output.println(message);

            assertFalse(output.checkError(),
                    "The protocol message could not be sent");
        }

        /**
         * Receives a protocol response from the server.
         *
         * @return server response
         * @throws IOException if the response cannot be read
         */
        String receive() throws IOException {
            return input.readLine();
        }

        /**
         * Authenticates the test patient and verifies
         * that the login is successful.
         *
         * @throws IOException if communication fails
         */
        void login() throws IOException {

            send("LOGIN|" + USERNAME + "|" + PASSWORD);

            assertEquals("LOGIN_OK", receive());
        }

        /**
         * Starts a physiological acquisition and verifies
         * that the server accepts the request.
         *
         * @throws IOException if communication fails
         */
        void startAcquisition() throws IOException {

            send("SIGNAL_START|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_START_OK", receive());
        }

        /**
         * Simulates an unexpected client disconnection.
         *
         * @throws IOException if the socket cannot be closed
         */
        void disconnectUnexpectedly() throws IOException {
            clientSocket.close();
        }

        /**
         * Waits for the patient handler to terminate.
         *
         * @return true if the handler has terminated
         * @throws InterruptedException if the waiting thread
         *                              is interrupted
         */
        boolean waitForHandler() throws InterruptedException {

            serverThread.join(15000);

            return !serverThread.isAlive();
        }

        /**
         * Releases network resources and verifies that the
         * patient handler terminates before test cleanup.
         *
         * @throws Exception if resource cleanup fails
         */
        @Override
        public void close() throws Exception {

            try {
                clientSocket.close();
            } finally {

                serverSocket.close();

                assertTrue(waitForHandler(),
                        "PatientHandler did not terminate");
            }
        }
    }

    /**
     * Verifies that an unauthenticated patient cannot
     * submit symptoms.
     */
    @Test
    void symptomsWithoutLoginShouldReturnError() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.send(
                    "SYMPTOMS|" + USERNAME +
                            "|daytimeSleepiness=true" +
                            "|morningHeadache=false" +
                            "|nighttimeAwakenings=true" +
                            "|nonRestorativeSleep=false");

            assertEquals("SYMPTOMS_ERROR", connection.receive());
        }
    }

    /**
     * Verifies that an incomplete symptom message is rejected.
     */
    @Test
    void malformedSymptomsShouldReturnError() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();

            connection.send(
                    "SYMPTOMS|" + USERNAME +
                            "|daytimeSleepiness=true");

            assertEquals("SYMPTOMS_ERROR", connection.receive());
        }
    }

    /**
     * Verifies that invalid boolean symptom values are rejected.
     */
    @Test
    void invalidSymptomValueShouldReturnError() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();

            connection.send(
                    "SYMPTOMS|" + USERNAME +
                            "|daytimeSleepiness=maybe" +
                            "|morningHeadache=false" +
                            "|nighttimeAwakenings=true" +
                            "|nonRestorativeSleep=false");

            assertEquals("SYMPTOMS_ERROR", connection.receive());
        }
    }

    /**
     * Verifies that a valid symptom report is accepted
     * and stored in the database.
     */
    @Test
    void validSymptomsShouldReturnOk() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();

            connection.send(
                    "SYMPTOMS|" + USERNAME +
                            "|daytimeSleepiness=true" +
                            "|morningHeadache=false" +
                            "|nighttimeAwakenings=true" +
                            "|nonRestorativeSleep=false");

            assertEquals("SYMPTOMS_OK", connection.receive());
        }

        var symptoms = DatabaseManager.getSymptoms(
                new Patient(USERNAME));

        assertEquals(1, symptoms.size());

        String[] report = symptoms.get(0);

        assertEquals("true", report[1]);
        assertEquals("false", report[2]);
        assertEquals("true", report[3]);
        assertEquals("false", report[4]);
    }

    /**
     * Verifies that an unauthenticated patient cannot
     * start a physiological acquisition.
     */
    @Test
    void signalStartWithoutLoginShouldReturnError() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.send(
                    "SIGNAL_START|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_START_ERROR",
                    connection.receive());
        }
    }

    /**
     * Verifies that an authenticated patient can start,
     * transmit and complete a physiological acquisition
     * using simulated ECG and EMG samples.
     */
    @Test
    void signalStartAfterLoginShouldReturnOk() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();

            connection.send(
                    "SIGNAL_DATA|" + USERNAME +
                            "|ECG|512.0,515.0,518.0");

            connection.send(
                    "SIGNAL_DATA|" + USERNAME +
                            "|EMG|340.0,352.0,361.0");

            connection.send(
                    "SIGNAL_END|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_END_OK", connection.receive());
        }

        var acquisitions = DatabaseManager.getAcquisitions(
                new Patient(USERNAME));

        assertEquals(1, acquisitions.size());
        assertEquals("COMPLETED", acquisitions.get(0)[3]);
    }

    /**
     * Verifies that invalid physiological samples cause
     * the acquisition to finish with an error response.
     */
    @Test
    void invalidSignalDataShouldEndAcquisitionWithError()
            throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();

            connection.send(
                    "SIGNAL_DATA|" + USERNAME +
                            "|ECG|512.0,INVALID,518.0");

            connection.send(
                    "SIGNAL_END|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_END_ERROR",
                    connection.receive());
        }

        var acquisitions = DatabaseManager.getAcquisitions(
                new Patient(USERNAME));

        assertEquals(1, acquisitions.size());
        assertEquals("INTERRUPTED", acquisitions.get(0)[3]);
    }

    /**
     * Verifies that an unexpected client disconnection
     * during an acquisition is handled correctly.
     */
    @Test
    void disconnectDuringAcquisitionShouldBeHandled()
            throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();
            connection.disconnectUnexpectedly();

            assertTrue(connection.waitForHandler(),
                    "The handler should terminate after disconnection");
        }

        var acquisitions = DatabaseManager.getAcquisitions(
                new Patient(USERNAME));

        assertEquals(1, acquisitions.size());
        assertEquals("INTERRUPTED", acquisitions.get(0)[3]);
    }
}

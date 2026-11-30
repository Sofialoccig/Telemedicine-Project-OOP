
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;

import server.HospitalServer;
import server.database.DatabaseManager;
import server.models.Patient;
import server.network.PatientHandler;

import java.io.*;
import java.net.Socket;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for concurrent patient connections.
 *
 * Verifies that the hospital server can authenticate and
 * handle multiple independent patients simultaneously.
 *
 * Each test uses an isolated temporary SQLite database
 * and automatically registers its simulated patients.
 */
@Isolated
public class MultiplePatientsTest {

    private static final String PASSWORD = "test123";

    @TempDir
    Path tempDirectory;

    private String previousDatabaseUrl;
    private String previousSignalsDirectory;
    private int initialActiveClients;

    /**
     * Initializes an independent database and storage
     * directory before each test.
     *
     * @throws Exception if initialization fails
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
     * Restores a system property to its original value.
     *
     * @param key property name
     * @param previousValue original property value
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
     * Registers independent simulated patients.
     *
     * @param numberOfPatients number of patients to register
     * @return list of registered patients
     * @throws Exception if registration fails
     */
    private List<Patient> registerPatients(
            int numberOfPatients) throws Exception {

        List<Patient> patients = new ArrayList<>();

        for (int i = 1; i <= numberOfPatients; i++) {

            Patient patient = new Patient("test_patient_" + i);

            assertTrue(DatabaseManager.registerPatient(
                    patient, PASSWORD));

            patients.add(patient);
        }

        return patients;
    }

    /**
     * Represents a simulated hospital server that accepts
     * multiple TCP connections and creates a real
     * PatientHandler for each connected patient.
     *
     * Implements AutoCloseable to release network resources
     * when a test finishes.
     */
    private static class TestServer implements AutoCloseable {

        private final ServerSocket serverSocket;
        private final Thread serverThread;

        private final ExecutorService handlers =
                Executors.newCachedThreadPool();

        private final List<Socket> patientSockets =
                new CopyOnWriteArrayList<>();

        private volatile IOException serverError;

        /**
         * Starts the test server on an available TCP port.
         *
         * @throws IOException if the server cannot be started
         */
        TestServer() throws IOException {

            serverSocket = new ServerSocket(0);

            serverThread = new Thread(() -> {

                try {

                    while (!serverSocket.isClosed()) {

                        Socket patientSocket =
                                serverSocket.accept();

                        patientSockets.add(patientSocket);

                        handlers.submit(() -> {

                            try (Socket socket = patientSocket) {

                                PatientHandler handler =
                                        new PatientHandler(socket);

                                // Register the connection as in
                                // the real hospital server.
                                HospitalServer.activeClients
                                        .incrementAndGet();

                                handler.run();

                            } catch (IOException e) {

                                throw new UncheckedIOException(e);
                            }
                        });
                    }

                } catch (IOException e) {

                    if (!serverSocket.isClosed()) {
                        serverError = e;
                    }
                }
            });

            serverThread.setDaemon(true);
            serverThread.start();
        }

        /**
         * Returns the TCP port assigned to the test server.
         *
         * @return local server port
         */
        int getPort() {
            return serverSocket.getLocalPort();
        }

        /**
         * Closes the server and all accepted connections.
         * Waits for the patient handlers to terminate.
         *
         * @throws Exception if resource cleanup fails
         */
        @Override
        public void close() throws Exception {

            serverSocket.close();

            serverThread.join(15000);

            assertFalse(serverThread.isAlive(),
                    "The server thread did not terminate");

            try {

                for (Socket socket : patientSockets) {
                    socket.close();
                }

            } finally {

                handlers.shutdown();

                if (!handlers.awaitTermination(
                        15, TimeUnit.SECONDS)) {

                    handlers.shutdownNow();

                    fail("Patient handlers did not terminate");
                }
            }

            assertNull(serverError,
                    "The test server encountered a network error");
        }
    }

    /**
     * Represents an independent simulated patient
     * connected to the test server.
     */
    private static class TestPatientConnection
            implements AutoCloseable {

        private final Patient patient;
        private final Socket socket;
        private final PrintWriter output;
        private final BufferedReader input;

        /**
         * Creates a TCP connection for a simulated patient.
         *
         * @param patient patient associated with the connection
         * @param port test server port
         * @throws IOException if the connection fails
         */
        TestPatientConnection(Patient patient, int port)
                throws IOException {

            this.patient = patient;

            socket = new Socket("localhost", port);
            socket.setSoTimeout(20000);

            output = new PrintWriter(
                    socket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8);

            input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8));
        }

        /**
         * Authenticates the patient.
         *
         * @return server login response
         * @throws IOException if communication fails
         */
        String login() throws IOException {

            output.println(
                    "LOGIN|" + patient.getUsername()
                            + "|" + PASSWORD);

            return input.readLine();
        }

        /**
         * Sends a valid symptom report.
         *
         * @return server response
         * @throws IOException if communication fails
         */
        String sendSymptoms() throws IOException {

            output.println(
                    "SYMPTOMS|" + patient.getUsername() +
                            "|daytimeSleepiness=true" +
                            "|morningHeadache=false" +
                            "|nighttimeAwakenings=true" +
                            "|nonRestorativeSleep=false");

            return input.readLine();
        }

        /**
         * Disconnects the patient and closes the socket.
         *
         * @throws IOException if the socket cannot be closed
         */
        @Override
        public void close() throws IOException {

            if (!socket.isClosed()) {

                try {

                    output.println(
                            "DISCONNECT|" + patient.getUsername());

                } finally {

                    socket.close();
                }
            }
        }
    }

    /**
     * Verifies that ten independent patients can authenticate
     * and submit symptoms while connected simultaneously.
     *
     * A synchronization barrier ensures that all patients
     * remain connected until every login has completed.
     */
    @Test
    void testMultiplePatientsConnection() throws Exception {

        int numberOfPatients = 10;

        List<Patient> patients =
                registerPatients(numberOfPatients);

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfPatients);

        CountDownLatch startSignal = new CountDownLatch(1);

        CyclicBarrier loginBarrier =
                new CyclicBarrier(numberOfPatients);

        List<Future<Boolean>> results = new ArrayList<>();

        try (TestServer server = new TestServer()) {

            try {

                for (Patient patient : patients) {

                    Future<Boolean> result =
                            executor.submit(() -> {

                                startSignal.await();

                                try (TestPatientConnection connection =
                                             new TestPatientConnection(
                                                     patient,
                                                     server.getPort())) {

                                    assertEquals(
                                            "LOGIN_OK",
                                            connection.login());

                                    // Keep all authenticated patients
                                    // connected until every login completes.
                                    loginBarrier.await(
                                            30, TimeUnit.SECONDS);

                                    assertEquals(
                                            "SYMPTOMS_OK",
                                            connection.sendSymptoms());

                                    return true;
                                }
                            });

                    results.add(result);
                }

                startSignal.countDown();

                for (Future<Boolean> result : results) {

                    assertTrue(
                            result.get(60, TimeUnit.SECONDS),
                            "A patient could not complete communication");
                }

            } finally {

                executor.shutdownNow();

                assertTrue(
                        executor.awaitTermination(
                                30, TimeUnit.SECONDS),
                        "Client threads did not terminate");
            }
        }

        // Verify that each patient has an independent
        // symptom record in the database.
        for (Patient patient : patients) {

            var symptoms =
                    DatabaseManager.getSymptoms(patient);

            assertEquals(
                    1,
                    symptoms.size(),
                    "Incorrect symptom storage for "
                            + patient.getUsername());
        }
    }

    /**
     * Verifies that the server accepts new patients
     * while previously authenticated patients remain connected.
     */
    @Test
    void testGradualPatientConnections() throws Exception {

        int numberOfPatients = 5;

        List<Patient> patients =
                registerPatients(numberOfPatients);

        List<TestPatientConnection> connections =
                new ArrayList<>();

        try (TestServer server = new TestServer()) {

            try {

                // Connect patients progressively without
                // disconnecting previously connected patients.
                for (Patient patient : patients) {

                    TestPatientConnection connection =
                            new TestPatientConnection(
                                    patient, server.getPort());

                    connections.add(connection);

                    assertEquals(
                            "LOGIN_OK",
                            connection.login());
                }

                assertEquals(
                        numberOfPatients,
                        connections.size());

                // Verify that every previously connected
                // patient can still communicate.
                for (TestPatientConnection connection
                        : connections) {

                    assertEquals(
                            "SYMPTOMS_OK",
                            connection.sendSymptoms());
                }

            } finally {

                for (TestPatientConnection connection
                        : connections) {

                    connection.close();
                }
            }
        }

        // Verify independent persistence for every patient.
        for (Patient patient : patients) {

            assertEquals(
                    1,
                    DatabaseManager.getSymptoms(patient).size());
        }
    }
}

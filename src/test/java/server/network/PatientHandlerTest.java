
package server.network;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import server.database.DatabaseManager;
import server.models.Patient;

import java.io.*;
import java.net.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class PatientHandlerTest {

    private static final String USERNAME =
            "test_" + UUID.randomUUID().toString();

    private static final String PASSWORD = "test123";

    @BeforeAll
    static void prepareDatabase() throws Exception {
        DatabaseManager.createTables();
        Patient patient = new Patient(USERNAME);
        DatabaseManager.registerPatient(patient, PASSWORD);
    }

    // Reusable connection for integration tests
    private static class TestConnection implements AutoCloseable {

        private final ServerSocket serverSocket;
        private final Socket clientSocket;
        private final Thread serverThread;
        private final PrintWriter output;
        private final BufferedReader input;

        TestConnection() throws IOException {

            serverSocket = new ServerSocket(0);

            serverThread = new Thread(() -> {
                try (Socket socket = serverSocket.accept()) {
                    PatientHandler handler = new PatientHandler(socket);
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

            clientSocket.setSoTimeout(5000);

            output = new PrintWriter(
                    clientSocket.getOutputStream(), true);

            input = new BufferedReader(
                    new InputStreamReader(
                            clientSocket.getInputStream()));
        }

        void send(String message) {
            output.println(message);
        }

        String receive() throws IOException {
            return input.readLine();
        }

        void login() throws IOException {
            send("LOGIN|" + USERNAME + "|" + PASSWORD);
            assertEquals("LOGIN_OK", receive());
        }

        void startAcquisition() throws IOException {
            send("SIGNAL_START|" + USERNAME + "|ECG,EMG");
            assertEquals("SIGNAL_START_OK", receive());
        }

        void disconnectUnexpectedly() throws IOException {
            clientSocket.close();
        }

        boolean waitForHandler() throws InterruptedException {
            serverThread.join(5000);
            return !serverThread.isAlive();
        }

        @Override
        public void close() throws Exception {
            try {
                clientSocket.close();
            } finally {
                serverSocket.close();
                serverThread.join(5000);
            }
        }
    }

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
    }

    @Test
    void signalStartWithoutLoginShouldReturnError() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.send(
                    "SIGNAL_START|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_START_ERROR", connection.receive());
        }
    }

    @Test
    void signalStartAfterLoginShouldReturnOk() throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();

            connection.send(
                    "SIGNAL_DATA|" + USERNAME + "|ECG|512.0,515.0,518.0");

            connection.send(
                    "SIGNAL_DATA|" + USERNAME + "|EMG|340.0,352.0,361.0");

            connection.send(
                    "SIGNAL_END|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_END_OK", connection.receive());
        }
    }

    @Test
    void invalidSignalDataShouldEndAcquisitionWithError()
            throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();

            connection.send(
                    "SIGNAL_DATA|" + USERNAME + "|ECG|512.0,INVALID,518.0");

            connection.send(
                    "SIGNAL_END|" + USERNAME + "|ECG,EMG");

            assertEquals("SIGNAL_END_ERROR", connection.receive());
        }
    }

    @Test
    void disconnectDuringAcquisitionShouldBeHandled()
            throws Exception {

        try (TestConnection connection = new TestConnection()) {

            connection.login();
            connection.startAcquisition();

            connection.disconnectUnexpectedly();

            assertTrue(connection.waitForHandler());
        }
    }
}

package doctor.network;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import patient.model.Patient;
import patient.model.symptoms.Symptoms;
import org.junit.jupiter.api.function.Executable;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

public class DoctorClientTest {

    @Test
    public void loginSuccessAndFailure() throws Exception {
        try (ServerSocket serverSocket = new ServerSocket(0)) {
            int port = serverSocket.getLocalPort();

            Thread serverThread = new Thread(() -> {
                try (Socket socket = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                    String first = in.readLine();
                    if ("DOCTOR_LOGIN|drsmith|pass123".equals(first)) {
                        out.println("DOCTOR_LOGIN_OK");
                    } else {
                        out.println("DOCTOR_LOGIN_ERROR");
                    }

                    String second = in.readLine();
                    if ("DOCTOR_LOGIN|drsmith|wrong".equals(second)) {
                        out.println("DOCTOR_LOGIN_ERROR");
                    }
                } catch (Exception ignored) {
                }
            });
            serverThread.start();

            DoctorClient client = new DoctorClient();
            client.connect("localhost", port);

            assertTrue(client.login("drsmith", "pass123"));
            assertFalse(client.login("drsmith", "wrong"));

            client.disconnect();
            serverThread.join(3000);
        }
    }

    @Test
    public void listPatientsAndReviewClinicalData() throws Exception {
        try (ServerSocket serverSocket = new ServerSocket(0)) {
            int port = serverSocket.getLocalPort();

            Thread serverThread = new Thread(() -> {
                try (Socket socket = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.equals("LIST_PATIENTS")) {
                            out.println("PATIENTS|manuela;laura");
                        } else if (line.equals("GET_SYMPTOMS|manuela")) {
                            out.println("SYMPTOMS_LIST|2026-11-22T13:36:03.306510700,true,false,true,true");
                        } else if (line.equals("GET_ACQUISITIONS|manuela")) {
                            out.println("ACQUISITIONS_LIST|1,2026-11-22T10:00:00,2026-11-22T10:05:00,COMPLETED");
                        } else if (line.equals("GET_SIGNAL|manuela|1")) {
                            out.println("SIGNAL_FILE|4");
                            out.println("Patient: manuela");
                            out.println("Channels: ECG, EMG");
                            out.println("ECG|100.0,200.5,300.0");
                            out.println("EMG|10.0,20.0");
                        } else if (line.equals("DISCONNECT")) {
                            break;
                        }
                    }
                } catch (Exception ignored) {
                }
            });
            serverThread.start();

            DoctorClient client = new DoctorClient();
            client.connect("localhost", port);

            // 1. Patients list
            List<Patient> patients = client.listPatients();
            assertEquals(List.of(new Patient("manuela"), new Patient("laura")), patients);

            // 2. Symptoms
            List<String[]> symptoms = client.getSymptoms("manuela");
            assertEquals(1, symptoms.size());
            assertEquals("2026-11-22 13:36:03", DoctorClient.formatDateTime(symptoms.get(0)[0]));
            assertEquals("true", symptoms.get(0)[1]);
            assertEquals("false", symptoms.get(0)[2]);

            // 3. Monitoring sessions
            List<String[]> acquisitions = client.getAcquisitions("manuela");
            assertEquals(1, acquisitions.size());
            assertEquals("1", acquisitions.get(0)[0]);
            assertEquals("COMPLETED", acquisitions.get(0)[3]);

            // 4. Signal lines & sample extraction
            List<String> signalLines = client.getSignal("manuela", 1);
            assertEquals(4, signalLines.size());
            assertEquals(List.of(100.0, 200.5, 300.0), DoctorClient.extractSamples(signalLines, "ECG"));
            assertEquals(List.of(10.0, 20.0), DoctorClient.extractSamples(signalLines, "EMG"));

            client.disconnect();
            serverThread.join(3000);
        }
    }

    @Test
    public void addAndGetClinicalNotesWithValidation() throws Exception {
        try (ServerSocket serverSocket = new ServerSocket(0)) {
            int port = serverSocket.getLocalPort();

            Thread serverThread = new Thread(() -> {
                try (Socket socket = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.equals("ADD_NOTE|manuela|Normal sinus rhythm, mild apnea events")) {
                            out.println("ADD_NOTE_OK");
                        } else if (line.equals("GET_NOTES|manuela")) {
                            out.println("NOTES_LIST|2026-11-22T22:15:00,drsmith,Normal sinus rhythm, mild apnea events");
                        } else if (line.equals("DISCONNECT")) {
                            break;
                        }
                    }
                } catch (Exception ignored) {
                }
            });
            serverThread.start();

            DoctorClient client = new DoctorClient();
            client.connect("localhost", port);

            // Valid note (contains comma, must stay intact in one note)
            client.addNote("manuela", "Normal sinus rhythm, mild apnea events");

            List<String[]> notes = client.getNotes("manuela");
            assertEquals(1, notes.size());
            assertEquals("drsmith", notes.get(0)[1]);
            assertEquals("Normal sinus rhythm, mild apnea events", notes.get(0)[2]);

            // Invalid notes rejected before sending
            assertThrows(DoctorClientException.class, () -> client.addNote("manuela", "   "));
            assertThrows(DoctorClientException.class, () -> client.addNote("manuela", "bad;note"));
            assertThrows(DoctorClientException.class, () -> client.addNote("manuela", "bad|note"));
            assertThrows(DoctorClientException.class, () -> client.addNote("manuela", "a".repeat(DoctorClient.MAX_NOTE_LENGTH + 1)));

            client.disconnect();
            serverThread.join(3000);
        }
    }

    @Test
    public void handlesServerUnavailableAndDisconnect() {
        DoctorClient client = new DoctorClient();

        // Not connected yet
        assertThrows(DoctorClientException.class, client::listPatients);

        // Closed / unavailable port
        assertThrows(DoctorClientException.class, () -> client.connect("localhost", 59999));
    }
    // ---------- Helpers ----------

    private interface ClientAction {
        void run(DoctorClient client) throws Exception;
    }

    /** Runs the action with a client connected to a fake server that answers each request. */
    private void withServer(Function<String,List<String>> answer,ClientAction action) throws Exception {
        runWithServer(answer,false,action);
    }

    /** Same as withServer, but the server closes the connection after the first request. */
    private void withServerThatCloses(Function<String,List<String>> answer,ClientAction action) throws Exception {
        runWithServer(answer,true,action);
    }

    private void runWithServer(Function<String,List<String>> answer,boolean closeAfterFirstRequest,
                               ClientAction action) throws Exception {

        try (ServerSocket serverSocket=new ServerSocket(0)) {

            Thread server=new Thread(()->{
                try (Socket socket=serverSocket.accept();
                     BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
                     PrintWriter out=new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8),true)) {

                    String line;

                    while ((line=in.readLine())!=null) {
                        if (line.equals("DISCONNECT")) {
                            break;
                        }

                        for (String answerLine:answer.apply(line)) {
                            out.println(answerLine);
                        }

                        if (closeAfterFirstRequest) {
                            break;
                        }
                    }
                } catch (Exception ignored) {
                }
            });
            server.start();

            DoctorClient client=new DoctorClient();
            client.connect("localhost",serverSocket.getLocalPort());

            try {
                action.run(client);
            } finally {
                client.disconnect();
                server.join(3000);
            }
        }
    }

    private static String errorOf(Executable executable) {
        return assertThrows(DoctorClientException.class,executable).getMessage();
    }

    // ---------- listPatients ----------

    @Test
    public void listPatientsIgnoresEmptyUsernames() throws Exception {
        withServer(request->List.of("PATIENTS|manuela;;laura;"),client->
                assertEquals(List.of(new Patient("manuela"),new Patient("laura")),client.listPatients()));
    }

    @Test
    public void listPatientsWithoutPatientsReturnsEmptyList() throws Exception {
        withServer(request->List.of("PATIENTS|"),client->
                assertTrue(client.listPatients().isEmpty()));
    }

    @Test
    public void listPatientsWithInvalidUsernameThrowsException() throws Exception {
        withServer(request->List.of("PATIENTS|bad|name"),client->
                assertEquals("The server sent an invalid username",errorOf(client::listPatients)));
    }

    // ---------- toSymptoms and getSymptoms ----------

    @Test
    public void toSymptomsConvertsEachSymptom() {
        Symptoms symptoms=DoctorClient.toSymptoms(
                new String[]{"2026-11-22T13:36:03","true","false","true","false"});

        assertTrue(symptoms.isDaytimeSleepiness());
        assertFalse(symptoms.isMorningHeadache());
        assertTrue(symptoms.isNighttimeAwakenings());
        assertFalse(symptoms.isNonRestorativeSleep());
        assertEquals(2,symptoms.getSymptomCount());
    }

    @Test
    public void toSymptomsTreatsAnyOtherTextAsFalse() {
        Symptoms symptoms=DoctorClient.toSymptoms(
                new String[]{"2026-11-22T13:36:03","yes","1","","abc"});

        assertEquals(0,symptoms.getSymptomCount());
    }

    @Test
    public void getSymptomsReturnsEveryReportAndIgnoresIncompleteOnes() throws Exception {
        withServer(request->List.of("SYMPTOMS_LIST|2026-11-22T13:36:03,true,false,false,false;"
                +"2026-11-23T08:00:00,false,true,false,false;2026-11-24T08:00:00,true"),client->{
            List<String[]> symptoms=client.getSymptoms("manuela");

            assertEquals(2,symptoms.size());
            assertEquals("2026-11-23T08:00:00",symptoms.get(1)[0]);
        });
    }

    @Test
    public void getSymptomsWithoutReportsReturnsEmptyList() throws Exception {
        withServer(request->List.of("SYMPTOMS_LIST|"),client->
                assertTrue(client.getSymptoms("manuela").isEmpty()));
    }

    // ---------- getAcquisitions ----------

    @Test
    public void getAcquisitionsKeepsTheEmptyEndOfAnUnfinishedSession() throws Exception {
        withServer(request->List.of("ACQUISITIONS_LIST|2,2026-11-22T10:00:00,,RUNNING"),client->{
            List<String[]> acquisitions=client.getAcquisitions("manuela");

            assertEquals(1,acquisitions.size());
            assertEquals("",acquisitions.get(0)[2]);
            assertEquals("RUNNING",acquisitions.get(0)[3]);
        });
    }

    // ---------- getSignal ----------

    @Test
    public void getSignalWithInvalidNumberOfLinesThrowsException() throws Exception {
        withServer(request->List.of("SIGNAL_FILE|abc"),client->{
            DoctorClientException ex=assertThrows(DoctorClientException.class,
                    ()->client.getSignal("manuela",1));

            assertEquals("The server sent an invalid number of lines",ex.getMessage());
            assertNotNull(ex.getCause());
        });
    }

    @Test
    public void getSignalWhenServerClosesBeforeSendingAllLinesThrowsException() throws Exception {
        withServerThatCloses(request->List.of("SIGNAL_FILE|3","line1"),client->
                assertEquals("Communication error while reading the signal",
                        errorOf(()->client.getSignal("manuela",1))));
    }

    // ---------- getActiveSignal ----------

    @Test
    public void getActiveSignalWithoutActiveSessionReturnsNull() throws Exception {
        withServer(request->List.of("NO_ACTIVE_SIGNAL"),client->
                assertNull(client.getActiveSignal("manuela")));
    }

    @Test
    public void getActiveSignalReturnsTheLines() throws Exception {
        withServer(request->List.of("ACTIVE_SIGNAL_FILE|2","ECG|1.0,2.0","EMG|3.0"),client->
                assertEquals(List.of("ECG|1.0,2.0","EMG|3.0"),client.getActiveSignal("manuela")));
    }

    @Test
    public void getActiveSignalWithInvalidNumberOfLinesThrowsException() throws Exception {
        withServer(request->List.of("ACTIVE_SIGNAL_FILE|abc"),client->
                assertEquals("Invalid number of lines from server",
                        errorOf(()->client.getActiveSignal("manuela"))));
    }

    // ---------- Server errors ----------

    @Test
    public void serverErrorsAreReportedWithTheirMessage() throws Exception {
        withServer(request->List.of("ERROR"),client->{
            assertEquals("The list of patients could not be obtained",errorOf(client::listPatients));
            assertEquals("The symptoms could not be obtained",errorOf(()->client.getSymptoms("manuela")));
            assertEquals("The acquisitions could not be obtained",errorOf(()->client.getAcquisitions("manuela")));
            assertEquals("The signal could not be obtained",errorOf(()->client.getSignal("manuela",1)));
            assertEquals("The notes could not be obtained",errorOf(()->client.getNotes("manuela")));
            assertEquals("Could not retrieve active signal",errorOf(()->client.getActiveSignal("manuela")));
        });
    }

    @Test
    public void serverClosingTheConnectionDuringARequestThrowsCommunicationError() throws Exception {
        withServerThatCloses(request->List.of(),client->{
            DoctorClientException ex=assertThrows(DoctorClientException.class,
                    ()->client.login("drsmith","pass123"));

            assertEquals("Communication error",ex.getMessage());
            assertEquals("Server disconnected",ex.getCause().getMessage());
        });
    }

    // ---------- extractSamples and formatDateTime ----------

    @Test
    public void extractSamplesIgnoresValuesThatAreNotNumbers() {
        List<String> lines=List.of("ECG|1.0,abc,2.0","EMG|5.0","ECG|3.0, ,4.0");

        assertEquals(List.of(1.0,2.0,3.0,4.0),DoctorClient.extractSamples(lines,"ECG"));
    }

    @Test
    public void extractSamplesOfAnotherTypeReturnsEmptyList() {
        assertTrue(DoctorClient.extractSamples(List.of("ECG|1.0,2.0"),"EMG").isEmpty());
    }

    @Test
    public void formatDateTimeShowsDateAndTimeWithoutDecimals() {
        assertEquals("",DoctorClient.formatDateTime(null));
        assertEquals("",DoctorClient.formatDateTime(""));
        assertEquals("2026-11-22 13:36:03",DoctorClient.formatDateTime("2026-11-22T13:36:03.306510700"));
        assertEquals("2026-11-22 13:36:03",DoctorClient.formatDateTime("2026-11-22T13:36:03"));
        assertEquals("2026-11-22",DoctorClient.formatDateTime("2026-11-22"));
    }

    // ---------- Notes ----------

    @Test
    public void getNotesWithoutNotesReturnsEmptyList() throws Exception {
        withServer(request->List.of("NOTES_LIST|"),client->
                assertTrue(client.getNotes("manuela").isEmpty()));
    }

    @Test
    public void addNoteSendsTheTrimmedText() throws Exception {
        withServer(request->List.of(request.equals("ADD_NOTE|manuela|review in a month")
                ?"ADD_NOTE_OK":"ADD_NOTE_ERROR"),client->
                client.addNote("manuela","   review in a month  "));
    }

    @Test
    public void addNoteWithMaximumLengthIsAccepted() throws Exception {
        withServer(request->List.of("ADD_NOTE_OK"),client->
                client.addNote("manuela","a".repeat(DoctorClient.MAX_NOTE_LENGTH)));
    }

    @Test
    public void addNoteRejectedByServerThrowsException() throws Exception {
        withServer(request->List.of("ADD_NOTE_ERROR"),client->
                assertEquals("The server did not accept the note",
                        errorOf(()->client.addNote("manuela","valid note"))));
    }

    @Test
    public void addNoteWithNullTextThrowsException() {
        assertEquals("The note cannot be empty",
                errorOf(()->new DoctorClient().addNote("manuela",null)));
    }

    // ---------- Validation before sending ----------

    @Test
    public void loginWithInvalidFieldsThrowsWithoutSendingAnything() {
        DoctorClient client=new DoctorClient();

        assertEquals("The username cannot be empty",errorOf(()->client.login("  ","pass")));
        assertEquals("The username cannot contain the character |",errorOf(()->client.login("dr|smith","pass")));
        assertEquals("The password cannot be empty",errorOf(()->client.login("drsmith","")));
    }

    @Test
    public void patientWithInvalidCharactersIsRejectedBeforeSending() {
        DoctorClient client=new DoctorClient();

        assertEquals("The patient cannot contain the character |",errorOf(()->client.getSymptoms("man|uela")));
        assertEquals("The patient cannot be empty",errorOf(()->client.getNotes("  ")));
        assertEquals("The patient cannot contain the character |",errorOf(()->client.getSignal("a|b",1)));
    }

    // ---------- Connection ----------

    @Test
    public void requestWithoutConnectionThrowsException() {
        assertEquals("The client is not connected to the server",
                errorOf(()->new DoctorClient().login("drsmith","pass123")));
    }

    @Test
    public void disconnectWithoutConnectingDoesNothing() {
        assertDoesNotThrow(()->new DoctorClient().disconnect());
    }
}


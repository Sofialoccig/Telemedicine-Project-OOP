package doctor.network;

import patient.model.Patient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import patient.model.symptoms.Symptoms;


//comunicación cliente-servidor con sockets TCP, mensajes de texto y una respuesta por petición.
/**
 * Communication of the doctor application with the hospital server through the network. It
 * offers one method for each thing that the doctor can do: log in, list the patients, review
 * their symptoms, acquisitions and signals, and read and add notes. The doctor can only read
 * the data of the patients and add notes, so the original measurements are never modified.
 */
public class DoctorClient {

    /** Maximum number of characters of a note. It is the same limit that the server applies. */
    public static final int MAX_NOTE_LENGTH=500;

    private Socket socket;
    private PrintWriter printWriter;
    private BufferedReader bufferedReader;

    /**
     * Connects the doctor client to the hospital server. It creates the socket with the given
     * IP and port, sets a read timeout of 10 seconds and creates the streams used to send and
     * receive text with the server.
     *
     * Steps followed by the method:
     * 1. Creates the socket to the server.
     * 2. Sets the read timeout to 10 seconds.
     * 3. Creates the writer to send text to the server (with automatic flush).
     * 4. Creates the reader to receive text from the server.
     *
     * @param ip   IP address of the server
     * @param port port where the server attends the doctors
     * @throws DoctorClientException if the connection to the server cannot be established
     */
    public void connect(String ip,int port) throws DoctorClientException {
        try {
            socket=new Socket(ip,port);
            socket.setSoTimeout(10000);
            printWriter=new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8),true);
            bufferedReader=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new DoctorClientException("Could not connect to the server at "+ip+":"+port,ex);
        }
    }

    /**
     * Sends a request to the server and waits for its answer.
     *
     * Steps followed by the method:
     * 1. Checks that the client is connected.
     * 2. Sends the request to the server.
     * 3. Checks that the request has been sent without errors.
     * 4. Reads the answer of the server.
     * 5. Checks that the server has not disconnected.
     * 6. Returns the answer.
     *
     * @param request message to send to the server
     * @return the answer of the server (one line of text)
     * @throws DoctorClientException if the client is not connected, the request cannot be sent,
     *                               the answer cannot be read or the server has disconnected
     */
    private String sendRequest(String request) throws DoctorClientException {

        if (printWriter==null||bufferedReader==null) {
            throw new DoctorClientException("The client is not connected to the server");
        }

        try {
            printWriter.println(request);

            if (printWriter.checkError()) {
                throw new IOException("Error sending request");
            }

            String response=bufferedReader.readLine();

            if (response==null) {
                throw new IOException("Server disconnected");
            }

            return response;

        } catch (IOException ex) {
            throw new DoctorClientException("Communication error",ex);
        }
    }

    /**
     * Checks that a text can be sent as a field of a message. A field cannot be empty and cannot
     * contain the character "|", because it separates the fields of the messages of the protocol.
     *
     * @param value text to check
     * @param name  name of the field, used in the error message
     * @throws DoctorClientException if the text is empty or contains "|"
     */
    private void checkField(String value,String name) throws DoctorClientException {

        if (value==null||value.isBlank()) {
            throw new DoctorClientException("The "+name+" cannot be empty");
        }

        if (value.contains("|")) {
            throw new DoctorClientException("The "+name+" cannot contain the character |");
        }
    }

    /**
     * Gets the content of an answer of the server after its prefix. It checks that the answer
     * has the expected prefix; if it has not, the server has answered with an error.
     *
     * @param response     answer of the server
     * @param prefix       expected beginning of the answer, for example PATIENTS|
     * @param errorMessage message of the exception if the answer does not have the prefix
     * @return the text that goes after the prefix
     * @throws DoctorClientException if the answer does not start with the prefix
     */
    private String getContent(String response,String prefix,String errorMessage) throws DoctorClientException {

        if (!response.startsWith(prefix)) {
            throw new DoctorClientException(errorMessage);
        }

        return response.substring(prefix.length());
    }

    /**
     * Converts the content of a list answer into records. The records are separated by ";" and
     * the fields of each record by ",". The last field keeps any "," that it contains, so a note
     * with commas is not split. An empty content gives an empty list.
     *
     * Steps followed by the method:
     * 1. If the content is empty, returns an empty list.
     * 2. Splits the content into records by ";".
     * 3. Splits each record into the given number of fields by ",".
     * 4. Keeps the records that have all their fields.
     *
     * @param content        content of the answer after its prefix
     * @param numberOfFields number of fields that each record has
     * @return list of records, each one an array of fields
     */
    private List<String[]> parseRecords(String content,int numberOfFields) {

        List<String[]> records=new ArrayList<>();

        if (content.isEmpty()) {
            return records;
        }

        for (String record:content.split(";")) {
            String[] fields=record.split(",",numberOfFields);

            if (fields.length==numberOfFields) {
                records.add(fields);
            }
        }

        return records;
    }

    /**
     * Logs the doctor in the server. It sends the username and the password and checks the
     * answer of the server. The rest of the operations only work after a correct login.
     *
     * Steps followed by the method:
     * 1. Checks that the username and the password are valid fields.
     * 2. Sends DOCTOR_LOGIN with the username and the password and gets the answer.
     * 3. Checks that the answer is DOCTOR_LOGIN_OK.
     *
     * @param username username of the doctor
     * @param password password of the doctor
     * @return true if the server accepts the credentials, false otherwise
     * @throws DoctorClientException if the data are not valid or there is an error communicating with the server
     */
    public boolean login(String username,String password) throws DoctorClientException {

        checkField(username,"username");
        checkField(password,"password");

        String response=sendRequest("DOCTOR_LOGIN|"+username+"|"+password);

        return "DOCTOR_LOGIN_OK".equals(response);
    }

    /**
     * Gets the patients registered in the hospital, so the doctor can select one of them. The
     * empty usernames are ignored.
     *
     * Steps followed by the method:
     * 1. Sends LIST_PATIENTS and gets the answer.
     * 2. Checks that the answer starts with PATIENTS|.
     * 3. Splits the usernames by ";", ignores the empty ones and creates a patient for each one.
     *
     * @return list with the patients
     * @throws DoctorClientException if the server answers with an error, sends an invalid username or there is an error communicating with it
     */
    public List<Patient> listPatients() throws DoctorClientException {

        String response=sendRequest("LIST_PATIENTS");

        String content=getContent(response,"PATIENTS|","The list of patients could not be obtained");

        List<Patient> patients=new ArrayList<>();

        for (String username:content.split(";")) {
            if (!username.isBlank()) {
                try {
                    patients.add(new Patient(username));
                } catch (IllegalArgumentException ex) {
                    throw new DoctorClientException("The server sent an invalid username",ex);
                }
            }
        }

        return patients;
    }

    /**
     * Gets the symptoms that a patient has reported, with the date and time of each report.
     * Each report is an array with five texts: the date and time, daytime sleepiness, morning
     * headache, nighttime awakenings and non restorative sleep. The four symptoms are "true"
     * or "false".
     *
     * Steps followed by the method:
     * 1. Checks that the name of the patient is a valid field.
     * 2. Sends GET_SYMPTOMS and gets the answer.
     * 3. Checks that the answer starts with SYMPTOMS_LIST|.
     * 4. Converts the content into records of five fields.
     *
     * @param patient username of the patient
     * @return list of symptom reports
     * @throws DoctorClientException if the server answers with an error or there is an error communicating with it
     */
    public List<String[]> getSymptoms(String patient) throws DoctorClientException {

        checkField(patient,"patient");

        String response=sendRequest("GET_SYMPTOMS|"+patient);

        String content=getContent(response,"SYMPTOMS_LIST|","The symptoms could not be obtained");

        return parseRecords(content,5);
    }
    /**
     * Converts a symptom report sent by the server, as returned by getSymptoms, into the
     * symptoms that it contains. The date and time, which is the first text, is ignored.
     *
     * @param report array with the date and time and the four symptoms as "true" or "false"
     * @return the symptoms reported
     */
    public static Symptoms toSymptoms(String[] report) {
        return new Symptoms(
                Boolean.parseBoolean(report[1]),
                Boolean.parseBoolean(report[2]),
                Boolean.parseBoolean(report[3]),
                Boolean.parseBoolean(report[4]));
    }

    /**
     * Gets the previous monitoring sessions (acquisitions) of a patient. Each one is an array
     * with four texts: the identifier, the start date and time, the end date and time and the
     * status. The end time is empty if the acquisition has not finished.
     *
     * Steps followed by the method:
     * 1. Checks that the name of the patient is a valid field.
     * 2. Sends GET_ACQUISITIONS and gets the answer.
     * 3. Checks that the answer starts with ACQUISITIONS_LIST|.
     * 4. Converts the content into records of four fields.
     *
     * @param patient username of the patient
     * @return list of acquisitions
     * @throws DoctorClientException if the server answers with an error or there is an error communicating with it
     */
    public List<String[]> getAcquisitions(String patient) throws DoctorClientException {

        checkField(patient,"patient");

        String response=sendRequest("GET_ACQUISITIONS|"+patient);

        String content=getContent(response,"ACQUISITIONS_LIST|","The acquisitions could not be obtained");

        return parseRecords(content,4);
    }

    /**
     * Gets the recorded signal of one acquisition of a patient. The server answers with the
     * number of lines of the recording file and then sends those lines. The lines are returned
     * as they are in the file, without interpreting them.
     *
     * Steps followed by the method:
     * 1. Checks that the name of the patient is a valid field.
     * 2. Sends GET_SIGNAL with the patient and the identifier of the acquisition.
     * 3. Checks that the answer starts with SIGNAL_FILE| and reads the number of lines.
     * 4. Reads that number of lines from the server and stores them in a list.
     *
     * @param patient       username of the patient
     * @param acquisitionId identifier of the acquisition
     * @return the lines of the recording file
     * @throws DoctorClientException if the server answers with an error or there is an error communicating with it
     */
    public List<String> getSignal(String patient,int acquisitionId) throws DoctorClientException {

        checkField(patient,"patient");

        String response=sendRequest("GET_SIGNAL|"+patient+"|"+acquisitionId);

        String content=getContent(response,"SIGNAL_FILE|","The signal could not be obtained");

        int numberOfLines;

        try {
            numberOfLines=Integer.parseInt(content.trim());
        } catch (NumberFormatException ex) {
            throw new DoctorClientException("The server sent an invalid number of lines",ex);
        }

        List<String> lines=new ArrayList<>();

        try {
            for (int i=0;i<numberOfLines;i++) {
                String line=bufferedReader.readLine();

                if (line==null) {
                    throw new IOException("Server disconnected");
                }

                lines.add(line);
            }

        } catch (IOException ex) {
            throw new DoctorClientException("Communication error while reading the signal",ex);
        }

        return lines;
    }

    /**
     * Gets the values of one signal (ECG or EMG) from the lines of a recording file. In the file,
     * each block of samples is a line with the format TYPE|value,value,value. The values of all
     * the blocks of that type are joined in the order in which they were recorded. The values
     * that are not numbers are ignored.
     *
     * Steps followed by the method:
     * 1. Goes through the lines of the file.
     * 2. Selects the lines that start with the type of signal followed by "|".
     * 3. Splits each selected line into values by ",".
     * 4. Converts each value into a number and adds it to the list.
     *
     * @param lines      lines of the recording file
     * @param signalType type of signal to extract (ECG or EMG)
     * @return list with the values of that signal
     */
    public static List<Double> extractSamples(List<String> lines,String signalType) {

        List<Double> samples=new ArrayList<>();
        String prefix=signalType+"|";

        for (String line:lines) {
            if (line.startsWith(prefix)) {
                for (String value:line.substring(prefix.length()).split(",")) {
                    String text=value.trim();

                    if (!text.isEmpty()) {
                        try {
                            samples.add(Double.parseDouble(text));
                        } catch (NumberFormatException ex) {
                            // A value that is not a number is ignored
                        }
                    }
                }
            }
        }

        return samples;
    }

    /**
     * Adds a clinical note about a patient. The note is stored in the server apart from the
     * original data of the patient, with the date and time. The text cannot be empty, cannot be
     * longer than the maximum length and cannot contain the characters ";" or "|", because they
     * separate the data in the messages of the protocol.
     *
     * Steps followed by the method:
     * 1. Checks that the name of the patient is a valid field.
     * 2. Removes the spaces at the beginning and at the end of the text.
     * 3. Checks that the text is not empty, is not too long and does not contain ";" or "|".
     * 4. Sends ADD_NOTE with the patient and the text and gets the answer.
     * 5. Checks that the answer is ADD_NOTE_OK.
     *
     * @param patient username of the patient the note is about
     * @param text    text of the note
     * @throws DoctorClientException if the note is not valid, the server does not accept it or there is an error communicating with the server
     */
    public void addNote(String patient,String text) throws DoctorClientException {

        checkField(patient,"patient");

        String note=text==null?"":text.trim();

        if (note.isEmpty()) {
            throw new DoctorClientException("The note cannot be empty");
        }

        if (note.length()>MAX_NOTE_LENGTH) {
            throw new DoctorClientException("The note cannot have more than "+MAX_NOTE_LENGTH+" characters");
        }

        if (note.contains(";")||note.contains("|")) {
            throw new DoctorClientException("The note cannot contain the characters ; or |");
        }

        String response=sendRequest("ADD_NOTE|"+patient+"|"+note);

        if (!"ADD_NOTE_OK".equals(response)) {
            throw new DoctorClientException("The server did not accept the note");
        }
    }

    /**
     * Gets the notes written about a patient, with the date and time of each one. Each note is
     * an array with three texts: the date and time, the doctor who wrote it and the text.
     *
     * Steps followed by the method:
     * 1. Checks that the name of the patient is a valid field.
     * 2. Sends GET_NOTES and gets the answer.
     * 3. Checks that the answer starts with NOTES_LIST|.
     * 4. Converts the content into records of three fields.
     *
     * @param patient username of the patient
     * @return list of notes
     * @throws DoctorClientException if the server answers with an error or there is an error communicating with it
     */
    public List<String[]> getNotes(String patient) throws DoctorClientException {

        checkField(patient,"patient");

        String response=sendRequest("GET_NOTES|"+patient);

        String content=getContent(response,"NOTES_LIST|","The notes could not be obtained");

        return parseRecords(content,3);
    }
    /**
     * Retrieves the lines of a currently active recording session for real-time monitoring.
     *
     * @param patient username of the patient being monitored
     * @return list of lines from the active signal file, or {@code null} if no session is active
     * @throws DoctorClientException if the patient name is invalid or communication with the server fails
     */

    public List<String> getActiveSignal(String patient) throws DoctorClientException {
        checkField(patient, "patient");

        String response = sendRequest("GET_ACTIVE_SIGNAL|" + patient);

        if ("NO_ACTIVE_SIGNAL".equals(response)) {
            return null;
        }

        String content = getContent(response, "ACTIVE_SIGNAL_FILE|", "Could not retrieve active signal");

        int numberOfLines;
        try {
            numberOfLines = Integer.parseInt(content.trim());
        } catch (NumberFormatException ex) {
            throw new DoctorClientException("Invalid number of lines from server", ex);
        }

        List<String> lines = new ArrayList<>();
        try {
            for (int i = 0; i < numberOfLines; i++) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    throw new IOException("Server disconnected");
                }
                lines.add(line);
            }
        } catch (IOException ex) {
            throw new DoctorClientException("Communication error while reading active signal", ex);
        }

        return lines;
    }


    /**
     * Converts a date and time of the server into a shorter text to show it to the doctor. It
     * changes the "T" that separates the date and the time for a space and removes the decimals
     * of the seconds, so 2026-11-22T13:36:03.306510700 becomes 2026-11-22 13:36:03.
     *
     * @param dateTime date and time as the server sends it
     * @return the date and time ready to be shown, or an empty text if there is none
     */
    public static String formatDateTime(String dateTime) {

        if (dateTime==null||dateTime.isEmpty()) {
            return "";
        }

        String text=dateTime.replace('T',' ');

        return text.length()>19?text.substring(0,19):text;
    }

    /**
     * Disconnects the client from the hospital server. It tells the server that the doctor is
     * leaving and then closes the socket.
     *
     * Steps followed by the method:
     * 1. Checks that the socket exists and is not already closed.
     * 2. Sends the DISCONNECT message to the server.
     * 3. Closes the socket.
     *
     * @throws DoctorClientException if there is an error closing the connection
     */
    public void disconnect() throws DoctorClientException {

        try {
            if (socket!=null&&!socket.isClosed()) {
                printWriter.println("DISCONNECT");
                socket.close();
            }

        } catch (IOException ex) {
            throw new DoctorClientException("Error closing the connection",ex);
        }
    }
}

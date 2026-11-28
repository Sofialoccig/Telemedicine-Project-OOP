package server.network;

import server.HospitalServer;
import server.database.DatabaseManager;
import server.storage.PhysiologicalFileManager;
import server.models.Doctor;
import server.models.Patient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Task that attends one doctor connected to the hospital server. The server creates one
 * DoctorHandler for each doctor that connects, and each one runs in its own thread, so
 * several doctors can work at the same time without blocking each other.
 *
 * The communication uses text messages. The doctor sends one line with a command and the
 * server answers with one line. The fields of a message are separated by "|".
 *
 * Messages that the server understands:
 * DOCTOR_LOGIN|username|password: starts the session of the doctor.
 * LIST_PATIENTS: asks for the usernames of all the patients.
 * GET_SYMPTOMS|patient: asks for the symptoms that the patient has reported.
 * GET_ACQUISITIONS|patient: asks for the monitoring sessions of the patient.
 * GET_SIGNAL|patient|acquisitionId: asks for the recorded signal of one monitoring session.
 * ADD_NOTE|patient|text: adds a clinical note about the patient.
 * GET_NOTES|patient: asks for the notes written about the patient.
 * DISCONNECT: closes the connection.
 *
 * The doctor can only read the data of the patients and add notes. There is no message that
 * modifies the symptoms, the acquisitions or the signal files, so the original measurements
 * are never changed. The notes are stored in their own table with the date and time.
 */
public class DoctorHandler implements Runnable {

    private static final int MAX_NOTE_LENGTH=500;

    private final Socket doctorSocket;

    private Doctor currentDoctor;

    /**
     * Creates the handler that will attend one doctor. It validates and
     * stores the socket, ensuring that it is not null. The communication
     * starts when the thread calls the run method.
     *
     * @param doctorSocket socket connected to the doctor, obtained from
     *                     the accept method of the server
     * @throws NullPointerException if doctorSocket is null
     */
    public DoctorHandler(Socket doctorSocket) {
        this.doctorSocket = Objects.requireNonNull(doctorSocket);
    }

    /**
     * Attends one doctor connected to the server. It reads the messages sent by the doctor
     * until he or she disconnects, and answers each of them according to the protocol.
     *
     * Steps followed by the method:
     * 1. Opens the reader and the writer of the socket of the doctor. They are declared in a
     * try-with-resources, so the socket and the streams are closed automatically at the end.
     * 2. Reads the messages one by one until the doctor disconnects or the connection ends.
     * 3. DOCTOR_LOGIN: validates the credentials and answers DOCTOR_LOGIN_OK or DOCTOR_LOGIN_ERROR.
     * 4. DISCONNECT: ends the loop, which closes the connection.
     * 5. Any other message when the doctor has not logged in: answers ERROR_NOT_AUTHENTICATED.
     * 6. LIST_PATIENTS, GET_SYMPTOMS, GET_ACQUISITIONS, GET_SIGNAL, ADD_NOTE and GET_NOTES:
     * delegates the message to its own method, which answers the doctor.
     * 7. Any other message: answers ERROR_UNKNOWN_COMMAND.
     * 8. If the connection fails or is closed abruptly, writes the error on the console.
     * 9. At the end, in every case, subtracts the doctor from the number of active clients.
     */
    @Override
    public void run() {
        String threadName=Thread.currentThread().getName();
        System.out.println("["+threadName+"] Doctor Handler initiated.");

        try (Socket socket=doctorSocket;
             BufferedReader input=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
             PrintWriter output=new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8),true)) {

            String message;

            while ((message=input.readLine())!=null) {

                if (message.startsWith("DOCTOR_LOGIN|")) {
                    handleLogin(message,output,threadName);
                }
                else if (message.equals("DISCONNECT")||message.startsWith("DISCONNECT|")) {

                    if (currentDoctor != null) {
                        System.out.println("[" + threadName + "] Doctor "
                                + currentDoctor.getUsername() + " requested disconnection.");
                    } else {
                        System.out.println("[" + threadName
                                + "] Unauthenticated doctor requested disconnection.");
                    }

                    break;
                }
                else if (currentDoctor == null) {
                    output.println("ERROR_NOT_AUTHENTICATED");
                }
                else if (message.equals("LIST_PATIENTS")) {
                    handleListPatients(output,threadName);
                }
                else if (message.startsWith("GET_SYMPTOMS|")) {
                    handleGetSymptoms(message,output,threadName);
                }
                else if (message.startsWith("GET_ACQUISITIONS|")) {
                    handleGetAcquisitions(message,output,threadName);
                }
                else if (message.startsWith("GET_SIGNAL|")) {
                    handleGetSignal(message,output,threadName);
                }

                else if (message.startsWith("ADD_NOTE|")) {
                    handleAddNote(message,output,threadName);
                }
                else if (message.startsWith("GET_NOTES|")) {
                    handleGetNotes(message,output,threadName);
                }
                else if (message.startsWith("GET_ACTIVE_SIGNAL|")) {
                    handleGetActiveSignal(message,output,threadName);
                }
                else {
                    output.println("ERROR_UNKNOWN_COMMAND");
                }

            }

        } catch (SocketException e) {
            System.out.println("["+threadName+"] Doctor disconnected abruptly (restarted connection).");
        } catch (IOException e) {
            System.err.println("["+threadName+"] Doctor connection error: "+e.getMessage());
        } finally {
            HospitalServer.activeClients.decrementAndGet();

            System.out.println("["+threadName
                    +"] Doctor disconnected. Active clients: "
                    +HospitalServer.activeClients.get());
        }
    }

    /**
     * Handles the message DOCTOR_LOGIN|username|password. It creates a Doctor
     * object and checks the doctor's credentials in the database.
     * If the login is correct, the Doctor object is stored in this handler
     * as the authenticated doctor, which unlocks the rest of the commands
     * for the connection.
     *
     * Steps followed by the method:
     * 1. Splits the message by "|" into its three parts.
     * 2. If the message does not have exactly three parts, or the doctor has
     *    already logged in, answers DOCTOR_LOGIN_ERROR and finishes.
     * 3. Creates a Doctor object using the received username.
     * 4. Asks the database if the doctor's username and password are valid.
     * 5. If they are valid, stores the Doctor object in currentDoctor
     *    and answers DOCTOR_LOGIN_OK.
     * 6. If the credentials are not valid, answers DOCTOR_LOGIN_ERROR.
     * 7. If the database fails or the username is invalid, writes the error
     *    on the console and answers DOCTOR_LOGIN_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   DOCTOR_LOGIN|username|password
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleLogin(String message,PrintWriter output,String threadName) {

        String[] parts=message.split("\\|");

        if (parts.length!=3||currentDoctor !=null) {
            output.println("DOCTOR_LOGIN_ERROR");
            return;
        }

        try {
            Doctor doctor = new Doctor(parts[1]);

            if (DatabaseManager.validateDoctorLogin(doctor,parts[2])) {
                currentDoctor = doctor;
                System.out.println("["+threadName+"] The doctor "+currentDoctor.getUsername()+" has logged in.");
                output.println("DOCTOR_LOGIN_OK");
            } else {
                output.println("DOCTOR_LOGIN_ERROR");
            }

        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("["+threadName+"] Error during doctor login: "+e.getMessage());
            output.println("DOCTOR_LOGIN_ERROR");
        }
    }

    /**
     * Handles the message LIST_PATIENTS. It lets the doctor see which patients exist, so he or she
     * can select one of them. The answer is PATIENTS| followed by the usernames separated by ";".
     * If there are no patients the answer is PATIENTS| with nothing after it.
     *
     * Steps followed by the method:
     * 1. Asks the database for the usernames of all the patients.
     * 2. Joins them in one text separated by ";".
     * 3. Sends the answer PATIENTS|name1;name2;name3.
     * 4. If the database fails, writes the error on the console and answers LIST_PATIENTS_ERROR.
     *
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleListPatients(PrintWriter output,String threadName) {

        try {
            output.println("PATIENTS|"+String.join(";",DatabaseManager.listPatients()));

        } catch (SQLException e) {
            System.err.println("["+threadName+"] Error listing patients: "+e.getMessage());
            output.println("LIST_PATIENTS_ERROR");
        }
    }

    /**
     * Handles the message GET_SYMPTOMS|patient. It creates a Patient object
     * and lets the doctor review the symptoms that the patient reported,
     * with the date of each report. The answer is SYMPTOMS_LIST| followed
     * by the records separated by ";". Each record has the date, daytime
     * sleepiness, morning headache, nighttime awakenings and non-restorative
     * sleep, separated by ",".
     *
     * Steps followed by the method:
     * 1. Splits the message by "|".
     * 2. If the message does not have exactly two parts, answers
     *    GET_SYMPTOMS_ERROR and finishes.
     * 3. Creates a Patient object using the received username.
     * 4. Checks if the patient exists in the database. If not, answers
     *    GET_SYMPTOMS_ERROR and finishes.
     * 5. Asks the database for the symptoms using the Patient object.
     * 6. Joins the records and sends SYMPTOMS_LIST|record1;record2.
     * 7. If the database fails or the username is invalid, writes the error
     *    on the console and answers GET_SYMPTOMS_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   GET_SYMPTOMS|patient
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleGetSymptoms(String message, PrintWriter output, String threadName) {

        String[] parts = message.split("\\|", -1);

        try {

            if (parts.length != 2) {
                output.println("GET_SYMPTOMS_ERROR");
                return;
            }

            Patient patient = new Patient(parts[1]);

            if (!DatabaseManager.patientExists(patient)) {
                output.println("GET_SYMPTOMS_ERROR");
                return;
            }

            output.println("SYMPTOMS_LIST|"
                    + joinRecords(DatabaseManager.getSymptoms(patient)));

        } catch (SQLException | IllegalArgumentException e) {

            System.err.println("[" + threadName + "] Error getting symptoms: "
                    + e.getMessage());

            output.println("GET_SYMPTOMS_ERROR");
        }
    }

    /**
     * Handles the message GET_ACQUISITIONS|patient. It creates a Patient
     * object and lets the doctor review the monitoring acquisitions of
     * that patient. The answer is ACQUISITIONS_LIST| followed by the
     * acquisitions separated by ";". Each record has the identifier,
     * the start date and time, the end date and time and the status
     * (ACTIVE, COMPLETED or INTERRUPTED), separated by ",".
     * The end time is empty if the acquisition has not finished.
     *
     * Steps followed by the method:
     * 1. Splits the message by "|".
     * 2. If the message does not have exactly two parts, answers
     *    GET_ACQUISITIONS_ERROR and finishes.
     * 3. Creates a Patient object using the received username.
     * 4. Checks if the patient exists in the database. If not, answers
     *    GET_ACQUISITIONS_ERROR and finishes.
     * 5. Asks the database for the acquisitions using the Patient object.
     * 6. Joins the records and sends ACQUISITIONS_LIST|record1;record2.
     * 7. If the database fails or the username is invalid, writes the
     *    error on the console and answers GET_ACQUISITIONS_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   GET_ACQUISITIONS|patient
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleGetAcquisitions(String message, PrintWriter output, String threadName) {

        String[] parts = message.split("\\|", -1);

        try {

            if (parts.length != 2) {
                output.println("GET_ACQUISITIONS_ERROR");
                return;
            }

            Patient patient = new Patient(parts[1]);

            if (!DatabaseManager.patientExists(patient)) {
                output.println("GET_ACQUISITIONS_ERROR");
                return;
            }

            output.println("ACQUISITIONS_LIST|"
                    + joinRecords(DatabaseManager.getAcquisitions(patient)));

        } catch (SQLException | IllegalArgumentException e) {

            System.err.println("[" + threadName + "] Error getting acquisitions: "
                    + e.getMessage());

            output.println("GET_ACQUISITIONS_ERROR");
        }
    }

    /**
     * Handles the message GET_SIGNAL|patient|acquisitionId. It lets the doctor
     * see the signal recorded in one acquisition. The signal is in a file,
     * which has many lines, so the answer has two parts: first SIGNAL_FILE|N,
     * where N is the number of lines, and then the N lines of the file.
     * With the number of lines the doctor knows exactly how many lines to read.
     *
     * For security, the doctor does not send the path of the file. The server
     * obtains it from the database using the acquisition identifier and the
     * Patient object, and only if the acquisition belongs to that patient.
     * This prevents the doctor from requesting arbitrary file paths.
     *
     * Steps followed by the method:
     * 1. Splits the message by "|". If it does not have exactly three parts,
     *    answers GET_SIGNAL_ERROR and finishes.
     * 2. Converts the identifier of the acquisition into a number.
     * 3. Creates a Patient object using the received username.
     * 4. Asks the database for the file path using the acquisition identifier
     *    and the Patient object.
     * 5. If no file path is found, answers GET_SIGNAL_ERROR and finishes.
     * 6. Reads all the lines of the file.
     * 7. Sends SIGNAL_FILE|N followed by the N lines of the file.
     * 8. If the identifier or username is invalid, or the database or the
     *    file fail, writes the error on the console and answers GET_SIGNAL_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   GET_SIGNAL|patient|acquisitionId
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleGetSignal(String message, PrintWriter output, String threadName) {

        String[] parts = message.split("\\|", -1);

        if (parts.length != 3) {
            output.println("GET_SIGNAL_ERROR");
            return;
        }

        try {

            int acquisitionId = Integer.parseInt(parts[2]);

            Patient patient = new Patient(parts[1]);

            String filePath = DatabaseManager.getAcquisitionFilePath(
                    acquisitionId, patient);

            if (filePath == null) {
                output.println("GET_SIGNAL_ERROR");
                return;
            }

            List<String> lines = PhysiologicalFileManager.readSignalFile(filePath);

            output.println("SIGNAL_FILE|" + lines.size());

            for (String line : lines) {
                output.println(line);
            }

        } catch (IllegalArgumentException | SQLException | IOException e) {

            System.err.println("[" + threadName + "] Error getting signal: "
                    + e.getMessage());

            output.println("GET_SIGNAL_ERROR");
        }
    }

    /**
     * Handles the message ADD_NOTE|patient|text. It lets the authenticated
     * doctor add a clinical comment about a patient using Doctor and Patient
     * objects. The note is stored in its own table, together with the doctor,
     * the patient and the date and time, so the original measurements and
     * symptoms are not modified.
     *
     * The text is rejected if it is empty, if it is longer than the maximum
     * length, or if it contains the character ";", because that character
     * separates the notes when they are sent back with GET_NOTES.
     *
     * Steps followed by the method:
     * 1. Splits the message by "|". If it does not have exactly three parts,
     *    answers ADD_NOTE_ERROR and finishes.
     * 2. Removes the spaces at the beginning and at the end of the text.
     * 3. If the text is empty, too long or contains ";", answers
     *    ADD_NOTE_ERROR and finishes.
     * 4. Creates a Patient object using the received username.
     * 5. Checks if the patient exists in the database. If not, answers
     *    ADD_NOTE_ERROR and finishes.
     * 6. Stores the note in the database using the authenticated Doctor
     *    object, the Patient object and the text of the note.
     * 7. Writes on the console who added the note and answers ADD_NOTE_OK.
     * 8. If the database fails or the username is invalid, writes the error
     *    on the console and answers ADD_NOTE_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   ADD_NOTE|patient|text
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleAddNote(String message, PrintWriter output, String threadName) {

        String[] parts = message.split("\\|", -1);

        if (parts.length != 3) {
            output.println("ADD_NOTE_ERROR");
            return;
        }

        String note = parts[2].trim();

        if (note.isEmpty() || note.length() > MAX_NOTE_LENGTH || note.contains(";")) {
            output.println("ADD_NOTE_ERROR");
            return;
        }

        try {

            Patient patient = new Patient(parts[1]);

            if (!DatabaseManager.patientExists(patient)) {
                output.println("ADD_NOTE_ERROR");
                return;
            }

            DatabaseManager.addNote(currentDoctor, patient, note);

            System.out.println("[" + threadName + "] Note added by "
                    + currentDoctor.getUsername() + " about "
                    + patient.getUsername() + ".");

            output.println("ADD_NOTE_OK");

        } catch (SQLException | IllegalArgumentException e) {

            System.err.println("[" + threadName + "] Error adding note: "
                    + e.getMessage());

            output.println("ADD_NOTE_ERROR");
        }
    }

    /**
     * Handles the message GET_NOTES|patient. It creates a Patient object
     * and lets the doctor review all the clinical notes written about
     * that patient. The answer is NOTES_LIST| followed by the records
     * separated by ";". Each record contains the date, the username of
     * the doctor who wrote the note and its content, separated by ",".
     *
     * Steps followed by the method:
     * 1. Splits the message by "|".
     * 2. If the message does not have exactly two parts, answers
     *    GET_NOTES_ERROR and finishes.
     * 3. Creates a Patient object using the received username.
     * 4. Checks if the patient exists in the database. If not, answers
     *    GET_NOTES_ERROR and finishes.
     * 5. Asks the database for the notes using the Patient object.
     * 6. Joins the records and sends NOTES_LIST|record1;record2.
     * 7. If the database fails or the username is invalid, writes the error
     *    on the console and answers GET_NOTES_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   GET_NOTES|patient
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleGetNotes(String message, PrintWriter output, String threadName) {

        String[] parts = message.split("\\|", -1);

        try {

            if (parts.length != 2) {
                output.println("GET_NOTES_ERROR");
                return;
            }

            Patient patient = new Patient(parts[1]);

            if (!DatabaseManager.patientExists(patient)) {
                output.println("GET_NOTES_ERROR");
                return;
            }

            output.println("NOTES_LIST|"
                    + joinRecords(DatabaseManager.getNotes(patient)));

        } catch (SQLException | IllegalArgumentException e) {

            System.err.println("[" + threadName + "] Error getting notes: "
                    + e.getMessage());

            output.println("GET_NOTES_ERROR");
        }
    }
    /**
     * Handles the message GET_ACTIVE_SIGNAL|patient. It retrieves the
     * latest recorded lines of an active acquisition so the doctor
     * can visualize ECG and EMG in real time.
     *
     * Steps followed by the method:
     * 1. Splits the message by "|".
     * 2. If the message does not have exactly two parts, answers
     *    GET_ACTIVE_SIGNAL_ERROR and finishes.
     * 3. Creates a Patient object using the received username.
     * 4. Asks the database for the active acquisition file path.
     * 5. If there is no active acquisition, answers NO_ACTIVE_SIGNAL
     *    and finishes.
     * 6. Reads all the lines of the file.
     * 7. Sends ACTIVE_SIGNAL_FILE|N followed by the N lines.
     * 8. If the username is invalid, or the database or file fail,
     *    writes the error on the console and answers
     *    GET_ACTIVE_SIGNAL_ERROR.
     *
     * @param message    message received from the doctor, with the format
     *                   GET_ACTIVE_SIGNAL|patient
     * @param output     writer used to answer the doctor
     * @param threadName name of the thread, used in the console messages
     */
    private void handleGetActiveSignal(String message,PrintWriter output,String threadName) {

        String[] parts=message.split("\\|",-1);

        if (parts.length!=2) {
            output.println("GET_ACTIVE_SIGNAL_ERROR");
            return;
        }

        try {
            Patient pat=new Patient(parts[1]);
            String filePath=DatabaseManager.getActiveAcquisitionFilePath(pat);

            if (filePath==null) {
                output.println("NO_ACTIVE_SIGNAL");
                return;
            }

            List<String> lines=PhysiologicalFileManager.readSignalFile(filePath);

            output.println("ACTIVE_SIGNAL_FILE|"+lines.size());
            for (String line:lines) {
                output.println(line);
            }

        } catch (SQLException | IOException | IllegalArgumentException e) {
            System.err.println("["+threadName+"] Error getting active signal: "+e.getMessage());
            output.println("GET_ACTIVE_SIGNAL_ERROR");
        }
    }

    /**
     * Converts a list of records into one text that can be sent in a single line. The fields of
     * each record are separated by "," and the records are separated by ";". It is used by the
     * methods that answer with a list (symptoms, acquisitions and notes).
     *
     * Steps followed by the method:
     * 1. Creates an empty text.
     * 2. Goes through the records one by one.
     * 3. From the second record on, adds ";" before it to separate it from the previous one.
     * 4. Joins the fields of the record with "," and adds them to the text.
     * 5. Returns the final text. If there are no records, the text is empty.
     *
     * @param records list of records, each one an array of fields
     * @return the text with all the records separated by ";"
     */
    private String joinRecords(List<String[]> records) {

        StringBuilder text=new StringBuilder();

        for (int i=0;i<records.size();i++) {
            if (i>0) {
                text.append(";");
            }
            text.append(String.join(",",records.get(i)));
        }

        return text.toString();
    }
}

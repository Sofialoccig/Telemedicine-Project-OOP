package patient.network;

import patient.model.Patient;
import patient.model.symptoms.Symptoms;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Manages network communication between the patient application
 * and the hospital server.
 *
 * Uses a TCP connection and a text-based application protocol
 * encoded in UTF-8.
 *
 * Supports patient authentication, symptom reporting,
 * physiological signal transmission and disconnection.
 */
public class PatientClient {

    private Socket socket;
    private PrintWriter printWriter;
    private BufferedReader bufferedReader;

    private static final int READ_TIMEOUT = 10000;
    private static final String SIGNAL_TYPES = "ECG,EMG";

    /**
     * Establishes a TCP connection with the hospital server.
     *
     * @param ip server IP address
     * @param port server port
     * @throws PatientClientException if the connection fails
     */
    public void connect(String ip, int port)
            throws PatientClientException {

        try {
            socket = new Socket(ip, port);
            socket.setSoTimeout(READ_TIMEOUT);

            printWriter = new PrintWriter(
                    new OutputStreamWriter(
                            socket.getOutputStream(),
                            StandardCharsets.UTF_8), true);

            bufferedReader = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8));

            System.out.println("Connection established");

        } catch (IOException ex) {
            throw new PatientClientException(
                    "Could not connect to the server at "
                            + ip + ":" + port, ex);
        }
    }

    /**
     * Registers a patient using a Patient object.
     *
     * @param patient patient to register
     * @param password patient password
     * @return true if registration succeeds
     * @throws PatientClientException if communication fails
     */
    public boolean register(Patient patient, String password)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return register(patient.getUsername(), password);
    }

    /**
     * Registers a patient using a username and password.
     *
     * @param username patient username
     * @param password patient password
     * @return true if registration succeeds
     * @throws PatientClientException if communication fails
     */
    public boolean register(String username, String password)
            throws PatientClientException {

        String message = "REGISTER|" + username + "|" + password;

        return "REGISTER_OK".equals(sendRequest(message));
    }

    /**
     * Authenticates a patient using a Patient object.
     *
     * @param patient patient to authenticate
     * @param password patient password
     * @return true if authentication succeeds
     * @throws PatientClientException if communication fails
     */
    public boolean login(Patient patient, String password)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return login(patient.getUsername(), password);
    }

    /**
     * Authenticates a patient using a username and password.
     *
     * @param username patient username
     * @param password patient password
     * @return true if authentication succeeds
     * @throws PatientClientException if communication fails
     */
    public boolean login(String username, String password)
            throws PatientClientException {

        String message = "LOGIN|" + username + "|" + password;

        return "LOGIN_OK".equals(sendRequest(message));
    }

    /**
     * Sends a symptom report associated with a Patient object.
     *
     * @param symptoms reported symptoms
     * @param patient patient reporting the symptoms
     * @return true if the server accepts the report
     * @throws PatientClientException if communication fails
     */
    public boolean sendSymptoms(Symptoms symptoms, Patient patient)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return sendSymptoms(symptoms, patient.getUsername());
    }

    /**
     * Sends a symptom report associated with a patient username.
     *
     * @param symptoms reported symptoms
     * @param patientName patient username
     * @return true if the server accepts the report
     * @throws IllegalArgumentException if symptoms are null
     * @throws PatientClientException if communication fails
     */
    public boolean sendSymptoms(Symptoms symptoms, String patientName)
            throws PatientClientException {

        if (symptoms == null) {
            throw new IllegalArgumentException(
                    "Symptoms cannot be null");
        }

        String message = buildSymptomsMessage(
                symptoms, patientName);

        return "SYMPTOMS_OK".equals(sendRequest(message));
    }

    /**
     * Converts a symptom report into the application protocol format.
     *
     * Keeps protocol serialization separate from the domain model.
     *
     * @param symptoms reported symptoms
     * @param patientName patient username
     * @return formatted protocol message
     */
    private String buildSymptomsMessage(
            Symptoms symptoms, String patientName) {

        return "SYMPTOMS|" + patientName
                + "|daytimeSleepiness="
                + symptoms.isDaytimeSleepiness()
                + "|morningHeadache="
                + symptoms.isMorningHeadache()
                + "|nighttimeAwakenings="
                + symptoms.isNighttimeAwakenings()
                + "|nonRestorativeSleep="
                + symptoms.isNonRestorativeSleep();
    }

    /**
     * Requests the start of physiological signal acquisition.
     *
     * @param patient patient starting the acquisition
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalStart(Patient patient)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return sendSignalStart(patient.getUsername());
    }

    /**
     * Requests the start of ECG and EMG acquisition.
     *
     * @param patientName patient username
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalStart(String patientName)
            throws PatientClientException {

        return sendRequest(
                "SIGNAL_START|" + patientName + "|" + SIGNAL_TYPES);
    }

    /**
     * Sends physiological signals associated with a Patient object.
     *
     * @param patient patient associated with the signals
     * @param ecg ECG samples
     * @param emg EMG samples
     * @throws PatientClientException if transmission fails
     */
    public void sendSignals(
            Patient patient, double[] ecg, double[] emg)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        sendSignals(patient.getUsername(), ecg, emg);
    }

    /**
     * Sends ECG and EMG samples as separate protocol messages.
     *
     * SIGNAL_DATA messages do not require individual acknowledgements.
     *
     * @param patientName patient username
     * @param ecg ECG samples
     * @param emg EMG samples
     * @throws PatientClientException if transmission fails
     */
    public void sendSignals(
            String patientName, double[] ecg, double[] emg)
            throws PatientClientException {

        String ecgData = serializeSamples(ecg);
        String emgData = serializeSamples(emg);

        printWriter.println(
                "SIGNAL_DATA|" + patientName + "|ECG|" + ecgData);

        printWriter.println(
                "SIGNAL_DATA|" + patientName + "|EMG|" + emgData);

        if (printWriter.checkError()) {
            throw new PatientClientException(
                    "Error sending signal data",
                    new IOException("Error writing to socket"));
        }
    }

    /**
     * Converts an array of physiological samples into
     * a comma-separated string.
     *
     * @param samples physiological signal samples
     * @return serialized samples
     */
    private String serializeSamples(double[] samples) {

        Objects.requireNonNull(samples, "Samples cannot be null");

        StringJoiner joiner = new StringJoiner(",");

        for (double sample : samples) {
            joiner.add(Double.toString(sample));
        }

        return joiner.toString();
    }

    /**
     * Notifies the server that a patient's acquisition has finished.
     *
     * @param patient patient associated with the acquisition
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalEnd(Patient patient)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return sendSignalEnd(patient.getUsername());
    }

    /**
     * Notifies the server of normal acquisition termination.
     *
     * @param patientName patient username
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalEnd(String patientName)
            throws PatientClientException {

        return sendRequest(
                "SIGNAL_END|" + patientName + "|" + SIGNAL_TYPES);
    }

    /**
     * Notifies the server that a patient's acquisition was interrupted.
     *
     * @param patient patient associated with the acquisition
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalEndError(Patient patient)
            throws PatientClientException {

        Objects.requireNonNull(patient, "Patient cannot be null");

        return sendSignalEndError(patient.getUsername());
    }

    /**
     * Notifies the server of an acquisition error.
     *
     * @param patientName patient username
     * @return server response
     * @throws PatientClientException if communication fails
     */
    public String sendSignalEndError(String patientName)
            throws PatientClientException {

        return sendRequest(
                "SIGNAL_END_ERROR|" + patientName + "|" + SIGNAL_TYPES);
    }

    /**
     * Sends a protocol request and waits for the server response.
     *
     * @param request protocol message
     * @return server response
     * @throws PatientClientException if communication fails
     */
    private String sendRequest(String request)
            throws PatientClientException {

        try {
            printWriter.println(request);

            if (printWriter.checkError()) {
                throw new IOException("Error sending request");
            }

            String response = bufferedReader.readLine();

            if (response == null) {
                throw new IOException("Server disconnected");
            }

            return response;

        } catch (IOException ex) {
            throw new PatientClientException(
                    "Communication error", ex);
        }
    }

    /**
     * Disconnects the client associated with a Patient object.
     *
     * @param patient authenticated patient, or null if not authenticated
     * @throws PatientClientException if disconnection fails
     */
    public void disconnectPatient(Patient patient)
            throws PatientClientException {

        disconnect(patient == null ? null : patient.getUsername());
    }

    /**
     * Notifies the server of disconnection and closes the socket.
     *
     * @param username authenticated username, or null if not authenticated
     * @throws PatientClientException if disconnection fails
     */
    public void disconnect(String username)
            throws PatientClientException {

        try {
            if (socket != null && !socket.isClosed()) {

                if (username != null) {
                    printWriter.println("DISCONNECT|" + username);
                } else {
                    printWriter.println("DISCONNECT");
                }

                socket.close();
            }

            System.out.println("Disconnected from hospital server");

        } catch (IOException ex) {
            throw new PatientClientException(
                    "Error closing the connection", ex);
        }
    }
}
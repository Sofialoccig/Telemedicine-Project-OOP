package doctor;

import doctor.model.Patient;
import doctor.model.symptoms.SymptomType;
import doctor.model.symptoms.Symptoms;
import doctor.network.DoctorClient;
import doctor.network.DoctorClientException;
import doctor.model.Doctor;

import java.util.List;
import java.util.Scanner;

/**
 * Console application of the doctor. It connects to the hospital server and lets a simulated
 * healthcare professional log in, select a patient, review the symptoms, the previous monitoring
 * sessions and the recorded signals, and read and add clinical notes. It is independent from the
 * patient application and the server, and it communicates with the server through the network.
 */
public class DoctorApp {

    private static final String DEFAULT_IP="localhost";
    private static final int DEFAULT_PORT=8081;
    private static final int MAX_LOGIN_ATTEMPTS=3;

    /**
     * Main method of the doctor application. It shows a connection menu that lets
     * the doctor connect or reconnect manually to the hospital server.
     * Before each connection attempt, the doctor can specify the server
     * address and communication port.
     *
     * If the connection fails or is interrupted, the application returns
     * to the connection menu instead of closing. The application terminates
     * when the doctor chooses to exit or finishes a session.
     *
     * Steps followed by the method:
     * 1. Creates a scanner to read console input.
     * 2. Displays the connection menu.
     * 3. Requests the server address and port if the doctor chooses to connect.
     * 4. Runs the doctor session using the selected connection parameters.
     * 5. Returns to the connection menu if the connection fails or is interrupted.
     * 6. Closes the scanner when the application terminates.
     *
     * @param args command line arguments (not used)
     */
    public static void main(String[] args) {

        Scanner scanner=new Scanner(System.in);

        try {
            boolean running=true;

            while (running) {
                String option=showConnectionMenu(scanner);

                if (option.equals("0")) {
                    running=false;
                } else if (option.equals("1")) {

                    String ip=readIp(scanner);
                    int port=readPort(scanner);

                    running=!runSession(ip,port,scanner);

                } else {
                    System.out.println("Invalid option. Try again.");
                }
            }

        } finally {
            scanner.close();
        }

        System.out.println("Application closed.");
    }

    /**
     * Requests the hospital server address from the doctor.
     * If no address is entered, the default address is used.
     *
     * @param scanner scanner used to read the console
     * @return the selected server address, or the default address
     *         if no value is entered
     */
    private static String readIp(Scanner scanner) {

        System.out.print("Server address ["+DEFAULT_IP+"]: ");

        String ip=scanner.nextLine().trim();

        return ip.isEmpty()?DEFAULT_IP:ip;
    }

    /**
     * Requests the doctor communication port from the doctor.
     * If no port is entered, the default port is used.
     * If the entered port is invalid, the request is repeated.
     *
     * Steps followed by the method:
     * 1. Asks for the server communication port.
     * 2. Returns the default port if no value is entered.
     * 3. Converts the entered value into an integer.
     * 4. Checks that the port is between 1 and 65535.
     * 5. Returns the port if it is valid or repeats the request otherwise.
     *
     * @param scanner scanner used to read the console
     * @return the selected valid communication port
     */
    private static int readPort(Scanner scanner) {

        while (true) {

            System.out.print("Server port ["+DEFAULT_PORT+"]: ");

            String portInput=scanner.nextLine().trim();

            if (portInput.isEmpty()) {
                return DEFAULT_PORT;
            }

            try {
                int port=Integer.parseInt(portInput);

                if (port>=1&&port<=65535) {
                    return port;
                }

            } catch (NumberFormatException ex) {
                // Invalid input.
            }

            System.out.println("Invalid port. Enter a number between 1 and 65535.");
        }
    }

    /**
     * Shows the connection menu and reads the option chosen by the doctor.
     *
     * @param scanner scanner used to read the console
     * @return the text entered by the doctor
     */
    private static String showConnectionMenu(Scanner scanner) {

        System.out.println("\n===== CONNECTION MENU =====");
        System.out.println("1. Connect");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");

        return scanner.nextLine();
    }

    /**
     * Runs one session of the doctor: connects to the server, asks for the login and shows the
     * menu of patients. The connection is always closed at the end.
     *
     * @param ip      IP address of the server
     * @param port    port where the server attends the doctors
     * @param scanner scanner used to read the console
     * @return true if the doctor has used the application and has left it, false if the login
     *         has failed or the connection has been interrupted, so the connection menu is shown again
     */
    private static boolean runSession(String ip,int port,Scanner scanner) {

        DoctorClient client=new DoctorClient();
        boolean finished=false;

        try {
            client.connect(ip,port);
            System.out.println("Connected to the hospital server.");

            Doctor doctor=askLogin(client,scanner);

            if (doctor!=null) {
                showPatientMenu(client,scanner,doctor);
                finished=true;
            } else {
                System.out.println("Login unsuccessful. Returning to connection menu.");
            }

        } catch (DoctorClientException ex) {
            System.out.println("Connection interrupted: hospital server unavailable.");

        } finally {
            disconnect(client);
        }

        return finished;
    }

    /**
     * Closes the connection with the server. If it cannot be closed, it only shows a message.
     *
     * @param client client to disconnect
     */
    private static void disconnect(DoctorClient client) {

        try {
            client.disconnect();
        } catch (DoctorClientException ex) {
            System.out.println("Disconnect error: "+ex.getMessage());
        }
    }

    /**
     * Asks the doctor for the username and the password until the login is correct or the
     * maximum number of attempts is reached.
     *
     * Steps followed by the method:
     * 1. Asks for the username and the password.
     * 2. Creates the doctor from the username, which checks that it is valid.
     * 3. Sends them to the server through the client.
     * 4. If the server accepts them, returns the doctor.
     * 5. If not, shows a message and asks again, up to the maximum number of attempts.
     *
     * @param client  client connected to the server
     * @param scanner scanner used to read the console
     * @return the doctor who has logged in, or null if the attempts have run out
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static Doctor askLogin(DoctorClient client,Scanner scanner) throws DoctorClientException {

        for (int attempt=1;attempt<=MAX_LOGIN_ATTEMPTS;attempt++) {

            System.out.print("Doctor username: ");
            String username=scanner.nextLine();

            System.out.print("Doctor password: ");
            String password=scanner.nextLine();

            try {
                Doctor doctor=new Doctor(username);

                if (client.login(doctor.getUsername(),password)) {
                    System.out.println("Welcome, "+doctor+".");
                    return doctor;
                }

                System.out.println("Incorrect username or password.");

            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage());

            } catch (DoctorClientException ex) {
                if (ex.getCause()!=null) {
                    throw ex;
                }
                System.out.println(ex.getMessage());
            }
        }

        System.out.println("Too many incorrect attempts.");
        return null;
    }

    /**
     * Shows the list of patients and lets the doctor select one. When a patient is selected, it
     * shows the menu of that patient. It repeats until the doctor chooses to exit.
     *
     * Steps followed by the method:
     * 1. Gets the list of patients from the server.
     * 2. Shows them numbered, with the option 0 to exit.
     * 3. Reads the option of the doctor.
     * 4. If the option is a patient, shows the menu of that patient and then the list again.
     *
     * @param client  client connected to the server
     * @param scanner scanner used to read the console
     * @param doctor  doctor who has logged in
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static void showPatientMenu(DoctorClient client,Scanner scanner,Doctor doctor) throws DoctorClientException {
        while (true) {

            List<Patient> patients=client.listPatients();

            System.out.println();
            System.out.println("=== Patients of Dr. "+doctor+" ===");

            for (int i=0;i<patients.size();i++) {
                System.out.println((i+1)+". "+patients.get(i));
            }

            System.out.println("0. Exit");

            int option=readNumber(scanner,"Select a patient: ");

            if (option==0) {
                return;
            }

            if (option<1||option>patients.size()) {
                System.out.println("Invalid option.");
            } else {
                showDoctorMenu(client,scanner,patients.get(option-1).getUsername());
            }
        }
    }


    /**
     * Displays the available operations for the selected patient, including
     * viewing symptoms, monitoring sessions, recorded signals and clinical
     * notes, as well as adding new notes.
     *
     * Application errors are displayed without leaving the menu, while
     * DoctorClientException instances with an underlying cause are propagated
     * to the main method, allowing connection interruptions to be handled
     * and the doctor to reconnect manually.
     *
     * @param client  client connected to the server
     * @param scanner scanner used to read the console
     * @param patient username of the selected patient
     * @throws DoctorClientException if an operation fails with an underlying cause
     */
    private static void showDoctorMenu(DoctorClient client,Scanner scanner,String patient) throws DoctorClientException {

        while (true) {

            System.out.println();
            System.out.println("=== Patient: "+patient+" ===");
            System.out.println("1. View symptoms");
            System.out.println("2. View monitoring sessions");
            System.out.println("3. View the signal of a session");
            System.out.println("4. View notes");
            System.out.println("5. Add a note");
            System.out.println("0. Back");

            int option=readNumber(scanner,"Option: ");

            try {
                switch (option) {
                    case 0:
                        return;
                    case 1:
                        showSymptoms(client,patient);
                        break;
                    case 2:
                        showAcquisitions(client,patient);
                        break;
                    case 3:
                        showSignal(client,scanner,patient);
                        break;
                    case 4:
                        showNotes(client,patient);
                        break;
                    case 5:
                        addNote(client,scanner,patient);
                        break;
                    default:
                        System.out.println("Invalid option.");
                }

            } catch (DoctorClientException ex) {
                if (ex.getCause() != null) {
                    throw ex;
                }

                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    /**
     * Reads a whole number from the console. If the doctor does not enter a number, it returns
     * -1, which is not a valid option in the menus.
     *
     * @param scanner scanner used to read the console
     * @param message text shown to ask for the number
     * @return the number entered, or -1 if it is not a number
     */
    private static int readNumber(Scanner scanner,String message) {

        System.out.print(message);

        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * Shows the symptoms that the patient has reported, one report per line, with its date and time.
     *
     * @param client  client connected to the server
     * @param patient username of the patient
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static void showSymptoms(DoctorClient client,String patient) throws DoctorClientException {

        List<String[]> reports=client.getSymptoms(patient);

        if (reports.isEmpty()) {
            System.out.println("This patient has not reported symptoms.");
            return;
        }

        StringBuilder header=new StringBuilder("Date");

        for (SymptomType type:SymptomType.values()) {
            header.append(" | ").append(type.getDisplayName());
        }

        System.out.println(header);

        for (String[] report:reports) {
            Symptoms symptoms=DoctorClient.toSymptoms(report);
            StringBuilder line=new StringBuilder(DoctorClient.formatDateTime(report[0]));

            for (SymptomType type:SymptomType.values()) {
                line.append(" | ").append(toYesNo(symptoms.hasSymptom(type)));
            }

            System.out.println(line);
        }
    }

    /**
     * Converts a symptom into "yes" or "no", to show it.
     *
     * @param present true if the symptom is present
     * @return "yes" or "no"
     */
    private static String toYesNo(boolean present) {
        return present?"yes":"no";
    }

    /**
     * Shows the previous monitoring sessions of the patient, one per line, with the identifier,
     * the start and end date and time and the status.
     *
     * @param client  client connected to the server
     * @param patient username of the patient
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static void showAcquisitions(DoctorClient client,String patient) throws DoctorClientException {

        List<String[]> acquisitions=client.getAcquisitions(patient);

        if (acquisitions.isEmpty()) {
            System.out.println("This patient has no monitoring sessions.");
            return;
        }

        System.out.println("ID | Start | End | Status");

        for (String[] acquisition:acquisitions) {
            String end=acquisition[2].isEmpty()?"-":DoctorClient.formatDateTime(acquisition[2]);

            System.out.println(acquisition[0]+" | "+DoctorClient.formatDateTime(acquisition[1])
                    +" | "+end+" | "+acquisition[3]);
        }
    }

    /**
     * Shows the recorded signal of one monitoring session. It asks for the identifier of the
     * session, shows the information of the header of the file and a summary of the ECG and the
     * EMG: number of samples, minimum, maximum and mean.
     *
     * Steps followed by the method:
     * 1. Asks for the identifier of the session.
     * 2. Gets the lines of the recording file from the server.
     * 3. Shows the lines that are not samples, like the patient, the start and the end.
     * 4. Shows the summary of the ECG and of the EMG.
     *
     * @param client  client connected to the server
     * @param scanner scanner used to read the console
     * @param patient username of the patient
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static void showSignal(DoctorClient client,Scanner scanner,String patient) throws DoctorClientException {

        int acquisitionId=readNumber(scanner,"Session ID: ");

        if (acquisitionId<0) {
            System.out.println("Invalid session ID.");
            return;
        }

        List<String> lines=client.getSignal(patient,acquisitionId);

        for (String line:lines) {
            if (!line.startsWith("ECG|")&&!line.startsWith("EMG|")) {
                System.out.println(line);
            }
        }

        showSummary("ECG",DoctorClient.extractSamples(lines,"ECG"));
        showSummary("EMG",DoctorClient.extractSamples(lines,"EMG"));
    }

    /**
     * Shows a summary of a signal: the number of samples, the minimum, the maximum and the mean.
     * If the signal has no samples, it only says so.
     *
     * @param name    name of the signal, ECG or EMG
     * @param samples values of the signal
     */
    private static void showSummary(String name,List<Double> samples) {

        if (samples.isEmpty()) {
            System.out.println(name+": no samples");
            return;
        }

        double minimum=samples.get(0);
        double maximum=samples.get(0);
        double sum=0;

        for (double value:samples) {
            minimum=Math.min(minimum,value);
            maximum=Math.max(maximum,value);
            sum+=value;
        }

        System.out.printf("%s: %d samples, min %.1f, max %.1f, mean %.1f%n",
                name,samples.size(),minimum,maximum,sum/samples.size());
    }

    /**
     * Shows the notes written about the patient, one per line, with the date and time and the
     * doctor who wrote each one.
     *
     * @param client  client connected to the server
     * @param patient username of the patient
     * @throws DoctorClientException if there is an error communicating with the server
     */
    private static void showNotes(DoctorClient client,String patient) throws DoctorClientException {

        List<String[]> notes=client.getNotes(patient);

        if (notes.isEmpty()) {
            System.out.println("There are no notes about this patient.");
            return;
        }

        for (String[] note:notes) {
            System.out.println(DoctorClient.formatDateTime(note[0])+" | "+note[1]+" | "+note[2]);
        }
    }

    /**
     * Asks the doctor for the text of a note and adds it to the patient. The original data of the
     * patient are not modified, because the note is stored apart.
     *
     * @param client  client connected to the server
     * @param scanner scanner used to read the console
     * @param patient username of the patient
     * @throws DoctorClientException if the note is not valid or there is an error communicating with the server
     */
    private static void addNote(DoctorClient client,Scanner scanner,String patient) throws DoctorClientException {

        System.out.print("Note (max "+DoctorClient.MAX_NOTE_LENGTH+" characters): ");
        String text=scanner.nextLine();

        client.addNote(patient,text);

        System.out.println("Note added.");
    }
}

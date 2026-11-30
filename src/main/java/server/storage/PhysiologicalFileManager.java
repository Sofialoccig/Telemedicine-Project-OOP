package server.storage;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Manages the creation, storage and retrieval of
 * physiological signal recordings.
 *
 * Supports a configurable storage directory to allow
 * isolated and reproducible integration testing.
 */
public class PhysiologicalFileManager {

    /**
     * Creates a recording file for a physiological acquisition.
     * Uses the configured storage directory or the current
     * working directory by default.
     *
     * Each file contains the patient username, session identifier,
     * acquisition start time and physiological signal data.
     *
     * @param patientUsername username of the patient
     * @param sessionId identifier of the monitoring session
     * @return path of the recording file
     * @throws IOException if the file cannot be created or written
     */
    public static String startSignalRecording(
            String patientUsername, int sessionId) throws IOException {

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));

        String fileName = patientUsername + "_session"
                + sessionId + "_" + timestamp + ".txt";

        Path directory = Path.of(System.getProperty(
                "telemedicine.signals.directory", "."));

        Files.createDirectories(directory);

        Path filePath = directory.resolve(fileName);

        try (FileWriter fileWriter = new FileWriter(
                filePath.toFile(), StandardCharsets.UTF_8)) {

            fileWriter.write("Patient: " + patientUsername
                    + System.lineSeparator());

            fileWriter.write("Session ID: " + sessionId
                    + System.lineSeparator());

            fileWriter.write("Start Time: " + LocalDateTime.now()
                    + System.lineSeparator());

            fileWriter.write("Sensor Data (ECG/EMG): "
                    + System.lineSeparator());
        }

        return filePath.toString();
    }

    /**
     * Ends a physiological recording by appending its end time
     * and final acquisition status.
     *
     * If the file already contains an end time, it is not modified.
     * This prevents duplicate termination information when the
     * method is called again during error handling.
     *
     * @param fileName path of the recording file
     * @param status final acquisition status, such as COMPLETED
     *               or INTERRUPTED
     * @throws IOException if the file cannot be read or written
     */
    public static void endSignalRecording(
            String fileName, String status) throws IOException {

        String content = Files.readString(
                Path.of(fileName), StandardCharsets.UTF_8);

        // Prevent duplicate acquisition termination information.
        if (content.lines().anyMatch(
                line -> line.startsWith("End Time:"))) {
            return;
        }

        // Append the end time and final acquisition status.
        try (FileWriter fileWriter = new FileWriter(
                fileName, StandardCharsets.UTF_8, true)) {

            fileWriter.write("End Time: " + LocalDateTime.now()
                    + System.lineSeparator());

            fileWriter.write("Status: " + status
                    + System.lineSeparator());
        }
    }

    /**
     * Appends a block of physiological signal samples to an
     * existing recording without deleting previous data.
     *
     * Each block is stored on a new line using the format
     * signalType|samples.
     *
     * @param fileName path of the recording file
     * @param signalType type of physiological signal (ECG or EMG)
     * @param samples comma-separated physiological signal samples
     * @throws IOException if the file cannot be written
     */
    public static void appendSignalData(
            String fileName,
            String signalType,
            String samples) throws IOException {

        try (FileWriter fileWriter = new FileWriter(
                fileName, StandardCharsets.UTF_8, true)) {

            fileWriter.write(signalType + "|" + samples
                    + System.lineSeparator());
        }
    }

    /**
     * Reads all lines of a physiological recording file.
     *
     * Allows the hospital server to retrieve recorded signals
     * for the doctor application without modifying the file.
     *
     * @param fileName path of the recording file
     * @return list containing all lines of the recording
     * @throws IOException if the file does not exist or cannot be read
     */
    public static List<String> readSignalFile(
            String fileName) throws IOException {

        return Files.readAllLines(
                Path.of(fileName), StandardCharsets.UTF_8);
    }
}

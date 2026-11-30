# Expected Functionality and Implementation Status

## 1. Purpose

This document describes the implementation of the OSA Telemedicine System according to the mandatory project requirements (R1–R11) and the optional extensions.

## 2. Mandatory Requirements

### R1 – Select and Justify a Chronic Condition

The selected condition is Obstructive Sleep Apnea (OSA).

The system combines patient-reported symptoms with ECG and EMG measurements acquired using BITalino.

**Evidence:** `project-goals.md` and `signal-justification.md`.

**Status:** Documented. Final confirmation of the acquisition configuration is pending.

### R2 – Patient-Reported Symptoms

Authenticated patients can report four symptoms:

- Daytime sleepiness.
- Morning headache.
- Nighttime awakenings.
- Non-restorative sleep.

The server validates the submitted information and stores it in SQLite with the corresponding patient identifier, session ID and timestamp.

**Main classes:** `Symptoms`, `PatientApp`, `PatientGUI`, `PatientClient`, `PatientHandler`, `DatabaseManager`.

**Status:** Implemented and tested.

### R3 – BITalino Acquisition

The Patient Application acquires ECG and EMG using BITalino.

- ECG: A2, index 1.
- EMG: A1, index 0.
- Sampling frequency: 100 Hz.
- Block size: 500 samples per signal.
- Units: raw ADC counts.

The samples are transmitted separately to the Hospital Server and stored in TXT files.

**Main classes:** `BitalinoManager`, `PatientApp`, `PatientGUI`, `PatientClient`, `PatientHandler`, `PhysiologicalFileManager`.

**Status:** Implemented and software-tested. Successful physical acquisition requires confirmed acceptance evidence.

### R4 – Monitoring Sessions

A monitoring session is automatically created after successful patient authentication.

Each session has a unique identifier, patient identifier, start timestamp and end timestamp.

A session may contain multiple symptom submissions and physiological acquisitions.

Each physiological acquisition has its own identifier, timestamps and status:

- `ACTIVE`
- `COMPLETED`
- `INTERRUPTED`

**Main classes:** `PatientHandler`, `DatabaseManager`, `PhysiologicalFileManager`.

**Status:** Implemented. Session creation and acquisition timestamps verified. Session termination requires additional verification.

### R5 – Network Communication

The system uses independent Java client and server applications communicating through TCP/IP sockets.

The default server ports are:

- Patient connections: 8080.
- Doctor connections: 8081.

Communication uses a documented text-based application protocol.

**Main classes:** `PatientClient`, `PatientHandler`, `HospitalServer`, `DoctorClient`, `DoctorHandler`.

**Status:** Implemented. Local TCP communication verified.

### R6 – Patient-Specific Storage

The system uses a hybrid persistence model:

- SQLite stores structured patient information, sessions, symptoms, acquisition metadata, doctor accounts and annotations.
- TXT files store physiological samples and recording information.

Patient usernames and session identifiers associate information with the corresponding patient.

**Main classes:** `DatabaseManager`, `PhysiologicalFileManager`.

**Status:** Implemented. Symptom storage and interrupted acquisition persistence verified. Multiple-patient data separation requires final acceptance verification.

### R7 – Concurrent Server

The Hospital Server supports multiple simultaneous patient connections.

Each patient connection is managed independently through a separate handler thread.

Automated tests verify 10 concurrent connections and 5 gradual connections.

**Main classes:** `HospitalServer`, `PatientHandler`, `MultiplePatientsTest`.

**Status:** Implemented and automated tests passed.

### R8 – Controlled Administrator Shutdown

The administrator can request a controlled server shutdown.

Authentication uses the `TELEMEDICINE_ADMIN_PASSWORD` environment variable.

Before shutdown, the server checks the number of active clients and requests confirmation when clients are connected.

The administrator can confirm or cancel the operation.

**Main classes:** `HospitalServer`, `ServerGUI`.

**Status:** Implemented. Manual shutdown confirmation and cancellation tests passed.

### R9 – Basic Robustness

The system handles invalid inputs and communication failures, including:

- Requests without authentication.
- Malformed protocol messages.
- Invalid symptom values.
- Invalid physiological samples.
- Server unavailability.
- Unexpected patient disconnection.
- BITalino communication errors.

An interrupted physiological acquisition can be finalized with the `INTERRUPTED` status.

**Status:** Automated tests passed. Hardware disconnection during active streaming and automatic recovery require additional verification.

### R10 – Message Formats and Behavior

The application uses newline-delimited text messages with the pipe character as the field separator.

The patient protocol supports:

- `REGISTER`
- `LOGIN`
- `SYMPTOMS`
- `SIGNAL_START`
- `SIGNAL_DATA`
- `SIGNAL_END`
- `SIGNAL_END_ERROR`
- `DISCONNECT`

Message formats, responses, identification rules and error handling are described in `protocol.md`.

**Status:** Implemented. Final consistency review between documentation and source code is pending.

### R11 – Reproducible Submission

The final submission includes:

- Complete Java source code.
- Build configuration and dependencies.
- Application execution instructions.
- User manual.
- Administrator manual.
- Technical documentation and relevant diagrams.
- Acceptance test evidence.

**Status:** Final documentation and reproducibility review in progress.

## 3. Optional Functionalities

| Functionality | Implementation status |
|---|---|
| Graphical user interfaces | Patient, server and doctor graphical interfaces available. |
| Doctor Application | Patient selection, historical data review and clinical annotations implemented. |
| Database persistence | SQLite implemented for structured data storage and retrieval. |
| User authentication and dynamic registration | Implemented. Secure password storage requires further review. |
| Real-time physician monitoring | Implemented; refresh mechanism and live demonstration require final verification. |

The Doctor Application operates independently and communicates with the Hospital Server over the network.

Clinical annotations are stored separately from the original patient measurements.

## 4. Automated Testing

Latest complete automated test execution:

- Date: 26 November 2026.
- Environment: IntelliJ IDEA, macOS.
- Result: 34/34 tests passed.

Detailed acceptance scenarios, expected results, observed results and limitations are documented in `test-evidence.md`.

Passing the automated test suite does not replace physical BITalino validation or the remaining manual acceptance tests.

## 5. Remaining Validation

Before final submission:

- Confirm successful physical ECG and EMG acquisition.
- Verify BITalino disconnection during active streaming.
- Verify normal monitoring session termination.
- Confirm multiple-patient data separation.
- Demonstrate the Doctor Application and real-time monitoring.
- Review password storage and communication encoding.
- Complete technical documentation and reproducible execution instructions.
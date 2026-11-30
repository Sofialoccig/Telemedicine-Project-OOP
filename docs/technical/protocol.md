# Communication Protocol - OSA Telemedicine System

## 1. Overview

This document describes the application-level communication protocol used between the Patient Application, the Doctor Application and the Hospital Server.

The system uses TCP/IP sockets with two default ports:

- Patient Application: 8080.
- Doctor Application: 8081.

The protocol is text-based, allowing independent applications to communicate while running on the same or different computers.

## 2. Message Structure

Messages are transmitted through TCP sockets using UTF-8 encoding and are terminated by a newline character.

The following delimiters are used:

- `|` separates message fields.
- `,` separates physiological samples and individual record values.
- `;` separates records in Doctor Application responses.

General message structure:

`COMMAND|field1|field2|...`

The server processes incoming messages according to their command and validates their structure before performing the requested operation.

Both client applications use a socket read timeout of 10 seconds.

## 3. Patient and Session Identification

Each patient is identified by a unique username.

After successful login, the server creates a monitoring session with a unique session ID.

Each PatientHandler maintains:

- Authenticated patient username.
- Current session ID.
- Current acquisition ID.
- Acquisition state.
- Signal error state.

Session and acquisition identifiers are managed internally by the server.

A monitoring session can contain multiple symptom submissions and physiological acquisitions.

Each physiological acquisition has its own identifier, start time, end time and status.

Ending a physiological acquisition does not automatically end the monitoring session.

The monitoring session ends when the patient disconnects and the server performs connection cleanup.

## 4. Patient Application Protocol

### 4.1. REGISTER

Purpose: Register a new patient.

Message format:

`REGISTER|<username>|<password>`

Example:

`REGISTER|patient01|examplePassword`

Server responses:

- `REGISTER_OK`
- `REGISTER_ERROR`

The server validates the registration request and stores the patient information in SQLite.

Registration fails if the username already exists, the input is invalid or the database operation fails.

### 4.2. LOGIN

Purpose: Authenticate a registered patient and create a monitoring session.

Message format:

`LOGIN|<username>|<password>`

Server responses:

- `LOGIN_OK`
- `LOGIN_ERROR`

After successful authentication, the server creates a new monitoring session associated with the patient.

Only one active login session is maintained by each PatientHandler.

### 4.3. SYMPTOMS

Purpose: Submit patient-reported symptoms associated with OSA.

Message format:

`SYMPTOMS|<username>|daytimeSleepiness=<value>|morningHeadache=<value>|nighttimeAwakenings=<value>|nonRestorativeSleep=<value>`

Each symptom value must be `true` or `false`.

Example:

`SYMPTOMS|patient01|daytimeSleepiness=true|morningHeadache=false|nighttimeAwakenings=true|nonRestorativeSleep=false`

Server responses:

- `SYMPTOMS_OK`
- `SYMPTOMS_ERROR`

The server validates:

- Patient authentication.
- Number of message fields.
- Username correspondence.
- Symptom field names.
- Boolean values.

Valid symptoms are stored in SQLite together with the patient username, session ID and server-generated timestamp.

Invalid submissions are rejected without storing the symptoms.

### 4.4. SIGNAL_START

Purpose: Request the start of a physiological acquisition.

Message format:

`SIGNAL_START|<username>|ECG,EMG`

Example:

`SIGNAL_START|patient01|ECG,EMG`

Server responses:

- `SIGNAL_START_OK`
- `SIGNAL_START_ERROR`

The server verifies that:

- The patient is authenticated.
- A monitoring session is active.
- The username matches the authenticated patient.
- The requested signal types are ECG and EMG.
- No acquisition is already active for the connection.

If the request is valid, the server:

1. Creates a physiological recording TXT file.
2. Creates an acquisition record in SQLite.
3. Associates the acquisition with the current session.
4. Records the acquisition start time.
5. Sets the acquisition status to ACTIVE.

The server returns SIGNAL_START_OK when the server-side acquisition initialization is successful.

This response does not confirm that the physical BITalino connection has been established successfully.

### 4.5. SIGNAL_DATA

Purpose: Transmit physiological samples during an active acquisition.

ECG message format:

`SIGNAL_DATA|<username>|ECG|<sample1>,<sample2>,...`

EMG message format:

`SIGNAL_DATA|<username>|EMG|<sample1>,<sample2>,...`

Examples with illustrative samples:

`SIGNAL_DATA|patient01|ECG|512.0,515.0,518.0`

`SIGNAL_DATA|patient01|EMG|340.0,352.0,361.0`

ECG and EMG are transmitted in separate messages.

Acquisition configuration:

| Parameter | Configuration |
|---|---|
| ECG channel | A2 (index 1) |
| EMG channel | A1 (index 0) |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Approximate block duration | 5 seconds |
| Data representation | Raw ADC counts |
| Signal processing | No additional digital filtering or physical unit conversion |

The server validates:

- Active acquisition state.
- Authenticated patient username.
- Supported signal type.
- Non-empty sample blocks.
- Sample values that can be parsed as numbers.

Valid sample blocks are appended to the corresponding physiological recording file.

No acknowledgement is sent for each individual SIGNAL_DATA message.

If invalid signal data is received, the server records an internal signal error that affects the final acquisition status.

### 4.6. SIGNAL_END

Purpose: Finish an active physiological acquisition normally.

Message format:

`SIGNAL_END|<username>|ECG,EMG`

Server responses:

- `SIGNAL_END_OK`
- `SIGNAL_END_ERROR`

If the acquisition finishes successfully, the server:

1. Records the acquisition end time.
2. Finalizes the physiological recording file.
3. Updates the acquisition status to COMPLETED in SQLite.
4. Returns SIGNAL_END_OK.

If a signal error was detected, the server attempts to finalize the acquisition as INTERRUPTED.

SIGNAL_END_ERROR is also returned if the request is invalid or the recording finalization fails.

The patient can remain authenticated and continue using the application after successful acquisition finalization.

### 4.7. SIGNAL_END_ERROR

Purpose: Notify the server that an acquisition has been interrupted due to a BITalino or acquisition failure.

Message format:

`SIGNAL_END_ERROR|<username>|ECG,EMG`

Server response:

- `SIGNAL_END_ERROR`

The server attempts to finalize the acquisition, record its end time and update its status to INTERRUPTED.

Previously stored samples are retained.

In PatientGUI, acquisition errors are recorded internally. The patient must press Stop Acquisition to complete the finalization procedure and notify the server if the connection remains available.

### 4.8. DISCONNECT

Purpose: Close the client connection.

Authenticated patient:

`DISCONNECT|<username>`

Unauthenticated patient or doctor:

`DISCONNECT`

No acknowledgement is required.

The server releases the resources associated with the connection and updates the corresponding active client counter.

For patient connections, the corresponding monitoring session is finalized during connection cleanup.

If a connection is unexpectedly closed during an active acquisition, the server attempts to finalize the acquisition as INTERRUPTED.

## 5. Doctor Application Protocol

The Doctor Application communicates with the Hospital Server through port 8081 by default.

The same newline-delimited UTF-8 text protocol is used.

Doctor accounts are created by an authenticated administrator.

### 5.1. Doctor Authentication

Message:

`DOCTOR_LOGIN|<username>|<password>`

Responses:

- `DOCTOR_LOGIN_OK`
- `DOCTOR_LOGIN_ERROR`

The doctor must authenticate before accessing patient information.

### 5.2. List Patients

Message:

`LIST_PATIENTS`

Response:

`PATIENTS|<patient1>;<patient2>;...`

Error response:

`LIST_PATIENTS_ERROR`

The doctor can retrieve the list of registered patients.

### 5.3. Retrieve Patient Symptoms

Message:

`GET_SYMPTOMS|<patient>`

Response:

`SYMPTOMS_LIST|<date>,<s1>,<s2>,<s3>,<s4>;...`

The four symptom values correspond to:

1. Daytime sleepiness.
2. Morning headache.
3. Nighttime awakenings.
4. Non-restorative sleep.

Error response:

`GET_SYMPTOMS_ERROR`

The doctor can retrieve previously stored patient-reported symptoms and their timestamps.

### 5.4. Retrieve Physiological Acquisitions

Message:

`GET_ACQUISITIONS|<patient>`

Response:

`ACQUISITIONS_LIST|<id>,<start>,<end>,<status>;...`

Error response:

`GET_ACQUISITIONS_ERROR`

The doctor can review acquisition identifiers, timestamps and acquisition statuses.

The identifier returned by this operation corresponds to the physiological acquisition ID, not the patient login session ID.

### 5.5. Retrieve Physiological Signal File

Message:

`GET_SIGNAL|<patient>|<acquisitionId>`

Response:

`SIGNAL_FILE|<N>`

The response header is followed by N lines containing the recording file contents.

Error response:

`GET_SIGNAL_ERROR`

The original physiological recording is read without modifying its contents.

This operation supports the retrieval of previously stored physiological recordings.

### 5.6. Add Clinical Note

Message:

`ADD_NOTE|<patient>|<text>`

Responses:

- `ADD_NOTE_OK`
- `ADD_NOTE_ERROR`

Clinical notes are stored independently of the original patient measurements.

Each note is associated with the selected patient and authenticated doctor.

### 5.7. Retrieve Clinical Notes

Message:

`GET_NOTES|<patient>`

Response:

`NOTES_LIST|<date>,<doctor>,<text>;...`

Error response:

`GET_NOTES_ERROR`

Clinical notes contain the associated patient, doctor, content and timestamp.

### 5.8. Real-Time Physician Monitoring

Purpose: Retrieve the physiological recording of an active acquisition associated with a selected patient.

Message:

`GET_ACTIVE_SIGNAL|<patient>`

Successful response:

`ACTIVE_SIGNAL_FILE|<N>`

The response header is followed by N lines containing the current physiological recording file.

If no active acquisition is available:

`NO_ACTIVE_SIGNAL`

Error response:

`GET_ACTIVE_SIGNAL_ERROR`

The server retrieves the active acquisition file path from SQLite and reads the corresponding TXT file.

DoctorGUI requests the recording every 2 seconds using a polling mechanism and displays up to the latest 500 samples of each signal.

If no active acquisition is available, the graphical interface displays a waiting message.

The original physiological recording is not modified.

The server returns the current file contents rather than transmitting only newly acquired samples.

This mechanism provides periodically updated remote visualization rather than continuous sample-by-sample streaming.

## 6. Physiological Recording Format

Physiological samples are stored in individual TXT files.

File naming convention:

`<username>_session<sessionId>_<timestamp>.txt`

Example:

`patient01_session125_20261125_183451_740.txt`

Illustrative recording structure:

```text
Patient: patient01
Session ID: 125
Start Time: 2026-11-25T18:34:51
Sensor Data (ECG/EMG):
[ECG and EMG sample blocks]
End Time: 2026-11-25T18:35:01
Status: COMPLETED
```

Each finalized recording contains:

- Patient username.
- Monitoring session ID.
- Acquisition start time.
- Available ECG and EMG sample blocks.
- Acquisition end time.
- Final acquisition status.

An interrupted acquisition may contain partial samples or no samples if the device connection fails before data acquisition begins.

SQLite stores the acquisition metadata and the corresponding file path.

The PhysiologicalFileManager class manages the physiological recording files.

## 7. Acquisition Status

Three acquisition statuses are used:

| Status | Description |
|---|---|
| ACTIVE | Acquisition has been initialized and has not yet been finalized. |
| COMPLETED | Acquisition has been finalized successfully without a recorded signal error. |
| INTERRUPTED | Acquisition ended due to an error or unexpected interruption. |

These statuses allow the server and Doctor Application to distinguish between completed and interrupted recordings.

## 8. Communication Workflow

### 8.1. Normal Acquisition

1. Patient connects to the Hospital Server.
2. Patient sends LOGIN.
3. Server authenticates the patient, creates a monitoring session and returns LOGIN_OK.
4. Patient sends SIGNAL_START.
5. Server initializes the acquisition and returns SIGNAL_START_OK.
6. Patient Application initializes BITalino acquisition.
7. Patient sends ECG and EMG blocks using SIGNAL_DATA.
8. Patient stops the acquisition.
9. Patient sends SIGNAL_END.
10. Server finalizes the recording and returns SIGNAL_END_OK.
11. Patient can continue submitting information or disconnect.

### 8.2. Interrupted Acquisition

1. An acquisition is initialized.
2. A BITalino or communication error occurs.
3. PatientGUI records the acquisition error.
4. The patient presses Stop Acquisition to complete the stopping procedure.
5. If the server connection remains available, the Patient Application sends SIGNAL_END_ERROR.
6. If the client connection is lost, the server attempts to finalize the acquisition during connection cleanup.
7. The acquisition is marked as INTERRUPTED if finalization succeeds.
8. Previously stored samples are retained.

### 8.3. Manual Reconnection

When a server communication failure is detected and handled by PatientGUI:

1. The application notifies the patient.
2. The current connection is closed.
3. The application returns to the authentication screen.
4. The patient can log in again when the server becomes available.
5. A new monitoring session is created after successful authentication.

Reconnection is manual rather than automatic.

### 8.4. Physician Monitoring

1. The doctor connects to the Hospital Server.
2. The doctor authenticates using DOCTOR_LOGIN.
3. The Doctor Application requests the patient list.
4. The doctor selects a patient.
5. The application retrieves symptoms, acquisition metadata and clinical notes.
6. The doctor may add a new clinical note.
7. If live monitoring is activated, DoctorGUI requests the active recording every 2 seconds.
8. Available ECG and EMG samples are displayed.
9. The doctor stops monitoring and disconnects when finished.

## 9. Error Handling and Validation

The protocol includes validation and error handling for:

- Invalid credentials.
- Unauthenticated requests.
- Incorrect usernames.
- Malformed messages.
- Unsupported commands.
- Invalid symptom values.
- Invalid physiological sample blocks.
- BITalino communication failures.
- Unexpected client disconnections.
- Server unavailability.
- Database and file storage errors.

Unknown commands receive:

`ERROR_UNKNOWN_COMMAND`

Unauthenticated patient requests receive operation-specific errors, such as:

- `SYMPTOMS_ERROR`
- `SIGNAL_START_ERROR`

The Doctor Application protocol also supports:

`ERROR_NOT_AUTHENTICATED`

Patient credentials are validated to reject blank usernames, empty passwords, leading or trailing username whitespace at the server, pipe delimiters and control characters.

Clinical notes must not contain pipe characters or semicolons because these characters are used as protocol delimiters.

Each patient connection is managed independently, allowing the Hospital Server to handle multiple clients and isolate individual connection failures.

## 10. Protocol Design Decisions

A text-based protocol was selected because it:

- Is simple to implement and debug.
- Allows messages to be inspected directly.
- Supports independent Java client and server applications.
- Provides clear request and response structures.
- Supports repeated physiological data transmission.
- Allows straightforward validation of incoming messages.

TCP provides reliable and ordered data transmission while the connection remains operational.

SQLite is used for structured information and acquisition metadata, while TXT files are used to store physiological sample blocks.

The BITalino port can be configured through PatientGUI.

If the port field is empty, the application requests automatic device detection through BitalinoManager.

Successful automatic detection depends on device availability and operating system configuration.

## 11. Current Limitations

- Communication uses plain TCP without TLS encryption.
- Physiological samples are stored as raw ADC counts rather than calibrated physical units.
- Individual SIGNAL_DATA messages do not receive acknowledgements.
- Recording timestamps are generated by the server.
- Individual physiological samples do not contain independent timestamps.
- The sampling frequency and channel configuration are fixed in the current acquisition implementation.
- Physiological sample validation does not enforce the expected ADC range, block size or finite numerical values.
- TXT and SQLite finalization are separate operations and may become inconsistent if a storage operation fails.
- BITalino acquisition errors may require the patient to press Stop Acquisition manually.
- Server reconnection requires manual authentication.
- Real-time physician monitoring retrieves the current recording file every 2 seconds rather than transmitting only newly acquired samples.
- Concurrent DoctorGUI operations share a client connection without explicit request synchronization, which may cause communication conflicts.
- The delimiter-based protocol does not implement a general escaping mechanism for arbitrary text fields.
- The protocol is intended for an educational prototype and not for clinical deployment.

## 12. Verification Status

The communication protocol has been evaluated through automated tests, manual software testing and physical BITalino testing performed by the project team.

The following operations have been verified through functional software testing:

- Patient registration and authentication.
- Patient symptom submission and storage.
- Retrieval of stored patient symptoms.
- Retrieval of interrupted acquisition metadata.
- Persistence of previously stored patient information.
- Administrator-controlled doctor account creation.
- Doctor authentication.
- Patient listing and selection.
- Creation and retrieval of clinical notes.
- Physician monitoring interface behavior when no active acquisition is available.

A BITalino communication failure was also tested. After manually stopping the acquisition, the recording was finalized with INTERRUPTED status. The patient application was subsequently able to submit symptoms again.

Physical BITalino testing has been performed by another member of the project team. The specific hardware test scenarios, observed results and supporting evidence are to be consolidated in the acceptance test report.

The recently updated automatic port detection mechanism requires hardware-based regression testing. Successful live visualization of physiological samples in DoctorGUI must also be confirmed unless covered by the existing team test evidence.

Detailed test results, hardware evidence and any remaining verification activities are documented in test-evidence.md.
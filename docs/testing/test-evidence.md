# Test Evidence - OSA Telemedicine System

## 1. Purpose

This document summarizes the verification and acceptance
testing performed for the OSA Telemedicine System.

The testing process covers:

- Patient Application functionality.
- Doctor Application functionality.
- Communication protocol.
- Server-side validation.
- Concurrent client connections.
- Physiological signal acquisition.
- Monitoring session management.
- Persistent storage.
- Administrator operations.
- Error handling and recovery.

Testing includes automated JUnit tests, manual functional
tests and physical BITalino testing performed by the
project team.

## 2. Test Environment

The system was tested using:

- Java.
- IntelliJ IDEA.
- JUnit 5.
- TCP/IP sockets.
- SQLite.
- BITalino hardware.
- PatientApp and PatientGUI.
- DoctorApp and DoctorGUI.
- HospitalServer and ServerGUI.

Default communication ports:

- Patient connections: 8080.
- Doctor connections: 8081.

Automated network tests use local test servers and
available local ports where appropriate.

Synthetic patient accounts and test information
are used during software validation.

## 3. Automated Test Summary

The complete automated test suite was executed
on November 26, 2026.

Confirmed result:

**34/34 automated tests passed.**

The automated tests cover the following areas:

| Test area | Verification |
|---|---|
| Patient credentials | Input validation |
| Symptoms | Boolean values and protocol representation |
| Patient communication | Requests, responses and connection errors |
| BITalino management | Acquisition-related software functionality |
| Server validation | Authentication and malformed requests |
| Acquisition management | Start, data transmission and interruption |
| Concurrent connections | Simultaneous and gradual patient connections |
| Doctor communication | Authentication and clinical information retrieval |
| Clinical notes | Input validation and protocol communication |

Minor implementation changes were subsequently made
to improve UTF-8 consistency, BITalino port selection
and command handling.

The final automated test suite should be executed again
before submission to confirm the final repository state.

## 4. Minimum Required Acceptance Tests

The following acceptance tests correspond to the
minimum verification scenarios defined in the
final project requirements.

Status definitions:

- PASS: The expected behavior was observed.
- PARTIAL: Some aspects were verified, but additional
  evidence is required.
- PENDING: The specific scenario has not yet been
  confirmed.

| ID | Acceptance test | Verification method | Status |
|---|---|---|---|
| AT01 | Normal connection | Automated communication tests and manual PatientGUI connection | PASS |
| AT02 | BITalino acquisition | Software tests and physical testing performed by a team member | PARTIAL |
| AT03 | Data submission | Symptom submission, SQLite verification and acquisition software tests | PARTIAL |
| AT04 | Two simultaneous patients | Multiple-patient automated tests | PASS |
| AT05 | Client disconnection | Automated disconnection and acquisition interruption tests | PASS |
| AT06 | Invalid patient input | Credential, symptom and physiological data validation tests | PASS |
| AT07 | BITalino disconnection | Manual device communication failure test | PARTIAL |
| AT08 | Server unavailable | Patient and doctor communication tests | PASS |
| AT09 | Administrator shutdown | Manual confirmation and cancellation tests | PASS |
| AT10 | Application restart | Retrieval of previously stored patient information | PASS |
| AT11 | Multiple-patient data separation | Manual review of different patient histories | PASS |

Physical BITalino testing has been performed by
a member of the project team.

The corresponding hardware results must be consolidated
with this report to confirm the complete acquisition,
signal storage and device disconnection scenarios.

## 5. Detailed Acceptance Test Results

### AT01 - Normal Connection

Scenario:

A patient connects to the Hospital Server,
registers and authenticates.

Expected result:

- The server accepts the connection.
- Valid credentials are accepted.
- A monitoring session is created.
- The patient can access the available functionalities.

Observed result:

PatientGUI successfully connected to the Hospital
Server on port 8080.

The test patient DemoPatient2 was successfully
registered and authenticated.

Monitoring session 125 was created.

Result: PASS.

### AT02 - BITalino Acquisition

Scenario:

A patient connects BITalino and starts an ECG
and EMG acquisition.

Acquisition configuration:

| Parameter | Value |
|---|---|
| ECG channel | A2, index 1 |
| EMG channel | A1, index 0 |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Units | Raw ADC counts |

Expected result:

- BITalino connects successfully.
- ECG and EMG samples are acquired.
- The patient application receives sample blocks.
- Physiological samples can be transmitted to the server.
- The acquisition can be stopped normally.

Observed result:

Acquisition-related software functionality has been
tested.

Physical BITalino testing has also been performed
by another member of the project team.

The detailed hardware results and supporting evidence
must be included to confirm the complete scenario.

Result: PARTIAL - hardware evidence to be consolidated.

### AT03 - Data Submission and Storage

Scenario:

A patient submits symptoms and physiological
measurements to the Hospital Server.

Expected result:

- Symptoms are stored in SQLite.
- Each submission is associated with the correct patient.
- The monitoring session identifier is recorded.
- A timestamp is recorded.
- Physiological samples are stored in the corresponding
  TXT recording file.

Observed result:

A manual symptom submission was performed using
PatientGUI and the test patient DemoPatient2.

The following record was verified directly in SQLite:

| Field | Observed value |
|---|---|
| Patient | DemoPatient2 |
| Session ID | 125 |
| Daytime sleepiness | true |
| Morning headache | false |
| Nighttime awakenings | true |
| Non-restorative sleep | false |
| Timestamp | 2026-11-25T18:29:55.717964 |

The stored values matched the submitted symptoms.

The acquisition metadata and corresponding TXT file
were also verified during an interrupted acquisition.

Software tests cover physiological data transmission
and acquisition management.

Result:

- Symptom submission and storage: PASS.
- Acquisition metadata and file creation: PASS.
- Physical physiological sample storage: hardware
  evidence to be consolidated.

Overall result: PARTIAL.

### AT04 - Simultaneous Patient Connections

Scenario:

Multiple patients connect to the server simultaneously.

Expected result:

- At least two patients can connect independently.
- Each patient can authenticate.
- One connection does not prevent other connections.

Verification method:

Automated multiple-patient tests using an independent
local test server and the real PatientHandler
implementation.

Observed result:

- 10 simultaneous client connections were tested.
- 5 gradually established client connections were tested.
- Valid patient authentication requests were processed.

The test server automatically selects an available
local port.

The production Hospital Server does not need to be
started manually before executing these tests.

Result: PASS.

### AT05 - Unexpected Client Disconnection

Scenario:

A patient connection is closed during an active
physiological acquisition without sending the normal
acquisition termination or disconnection commands.

Expected result:

- The corresponding patient handler terminates safely.
- Connection resources are released.
- The active acquisition is handled as interrupted.
- The individual connection failure does not terminate
  the complete server.

Observed result:

The automated PatientHandler disconnection test
completed successfully.

The server-side connection cleanup procedure
handles interrupted acquisitions.

Result: PASS.

### AT06 - Invalid Patient Input

Scenario:

A patient submits invalid credentials, malformed
messages or invalid physiological information.

Expected result:

- Invalid requests are rejected.
- Invalid information is not accepted as valid data.
- The server continues operating.

Verification includes:

- Empty usernames.
- Empty passwords.
- Prohibited protocol delimiters.
- Symptoms submitted without authentication.
- Malformed symptom messages.
- Invalid Boolean symptom values.
- Acquisition requests without authentication.
- Invalid physiological sample values.

Observed result:

The automated validation tests passed.

Result: PASS.

### AT07 - BITalino Communication Failure

Scenario:

A physiological acquisition encounters a BITalino
communication error.

Expected result:

- The error is detected.
- The patient is informed.
- The acquisition can be terminated safely.
- The acquisition is recorded as INTERRUPTED.
- The patient can continue using the application.

Observed result:

A manual test was performed on November 25, 2026,
using PatientGUI and the test patient DemoPatient2.

The server initialized the acquisition successfully.

The application then reported:

`Acquisition error: The Computer lost communication`

The patient manually pressed Stop Acquisition.

The server returned:

`SIGNAL_END_ERROR`

The following acquisition metadata was verified
directly in SQLite:

| Field | Observed value |
|---|---|
| Acquisition ID | 24 |
| Session ID | 125 |
| Patient | DemoPatient2 |
| Start time | 2026-11-25T18:34:51.783489 |
| End time | 2026-11-25T18:36:46.609053 |
| Status | INTERRUPTED |

The corresponding TXT recording file was:

`DemoPatient2_session125_20261125_183451_740.txt`

The recording contained patient identification,
session identification, start time, end time
and INTERRUPTED status.

No physiological samples were present because the
device communication failed before successful
sample acquisition.

After stopping the failed acquisition, the patient
successfully submitted symptoms again.

Result:

- Device communication failure detection: PASS.
- Interrupted acquisition finalization: PASS.
- Continued patient functionality: PASS.
- Physical disconnection during successful signal
  acquisition: hardware evidence to be consolidated.

Overall result: PARTIAL.

### AT08 - Server Unavailable

Scenario:

A patient or doctor attempts to communicate with
an unavailable server or loses the server connection.

Expected result:

- The communication error is detected.
- The application handles the exception.
- The application does not terminate unexpectedly.

Observed result:

Automated Patient Client and Doctor Client tests
verified communication error handling.

The graphical patient application also provides
manual reconnection after a detected server
communication failure.

Result: PASS for the automated communication scenarios.

### AT09 - Administrator Shutdown

Scenario:

An administrator requests server shutdown while
a patient is connected.

Expected result:

- Administrator authentication is required.
- The server reports active patient connections.
- Confirmation is requested.
- Shutdown can be confirmed or cancelled.

Test A - Shutdown confirmation:

1. Start the Hospital Server.
2. Connect a patient.
3. Enter `shutdown`.
4. Enter the administrator password.
5. Confirm with `y`.

Observed result:

The server reported the connected patient and
performed the shutdown after confirmation.

Result: PASS.

Test B - Shutdown cancellation:

1. Start the Hospital Server.
2. Connect a patient.
3. Enter `shutdown`.
4. Enter the administrator password.
5. Cancel with `n`.

Observed result:

The shutdown was cancelled and the Hospital
Server continued running.

Result: PASS.

Overall result: PASS.

### AT10 - Application Restart and Persistence

Scenario:

Previously stored patient information is retrieved
after restarting the applications and Hospital Server.

Expected result:

- Patient information remains available.
- Previously submitted symptoms can be retrieved.
- Acquisition metadata remains available.
- Stored information is not lost during normal restart.

Observed result:

On November 26, 2026, the Hospital Server was
started again.

DoctorGUI successfully retrieved information
previously stored on November 25, 2026.

The retrieved information included:

- Previously submitted symptoms.
- Patient identification.
- Acquisition 24.
- Acquisition timestamps.
- INTERRUPTED acquisition status.

The corresponding interrupted acquisition TXT
file was also inspected.

Result: PASS for the tested persistence scenario.

### AT11 - Multiple-Patient Data Separation

Scenario:

Different patients submit information and the
doctor reviews their individual histories.

Expected result:

- Patient information is associated with the
  correct patient identifier.
- Different patient histories remain separated.
- Selecting another patient retrieves the
  corresponding information.

Observed result:

DoctorGUI was used to review the following
test patients:

- DemoPatient.
- DemoPatient2.

Different symptom histories were displayed for
the two patients.

The acquisition associated with DemoPatient2
was displayed when that patient was selected.

Result: PASS for the tested patient histories.

## 6. Server-Side Automated Validation

The PatientHandlerTest class was executed
successfully with eight automated tests.

The tested scenarios include:

- Valid symptom submission.
- Symptoms without authentication.
- Malformed symptom messages.
- Invalid symptom values.
- Acquisition requests without authentication.
- Acquisition initialization after login.
- Invalid physiological samples.
- Unexpected disconnection during acquisition.

Result: 8/8 tests passed.

## 7. Doctor Application Automated Tests

Four additional automated JUnit tests are
implemented in DoctorClientTest.

These tests use a local mock server to verify
Doctor Client communication and input validation.

| Test | Expected result | Result |
|---|---|---|
| loginSuccessAndFailure | Correct handling of successful and unsuccessful authentication responses | PASS |
| listPatientsAndReviewClinicalData | Retrieval and parsing of patient lists, symptoms, acquisitions and physiological samples | PASS |
| addAndGetClinicalNotesWithValidation | Clinical note communication and rejection of invalid note content | PASS |
| handlesServerUnavailableAndDisconnect | Controlled handling of connection errors | PASS |

Result: 4/4 tests passed.

These tests verify Doctor Client behavior against
controlled server responses.

They do not independently replace integration
testing with the actual Hospital Server.

## 8. Doctor Application Functional Tests

Manual integration testing was performed using
ServerGUI and DoctorGUI on November 26, 2026.

### 8.1. Doctor Account Creation

Scenario:

An administrator creates a new doctor account.

Expected result:

- Administrator authentication is required.
- The doctor account is created.
- The doctor can subsequently authenticate.

Observed result:

The Create Doctor operation was accessed through
ServerGUI.

The test account DemoDoctor was created.

DoctorGUI successfully authenticated using
the new account.

Result: PASS.

### 8.2. Patient Listing and Selection

Scenario:

An authenticated doctor retrieves the patient
list and selects a patient.

Expected result:

- Registered patients are available for selection.
- The doctor can retrieve the selected patient's
  information.

Observed result:

DoctorGUI displayed the available test patients.

DemoPatient and DemoPatient2 were selected
and their corresponding information was retrieved.

Result: PASS.

### 8.3. Clinical History Retrieval

Scenario:

The doctor reviews previously stored symptoms
and physiological acquisition metadata.

Expected result:

- Patient symptoms are displayed.
- Symptom timestamps are displayed.
- Acquisition identifiers and statuses are displayed.

Observed result:

DoctorGUI displayed the previous symptom submissions
and interrupted acquisition 24 for DemoPatient2.

Result: PASS.

### 8.4. Clinical Note Creation

Scenario:

The doctor adds a clinical annotation to
a selected patient.

Expected result:

- The note is associated with the selected patient.
- The doctor identifier and timestamp are recorded.
- The note is displayed in the patient history.
- Existing patient measurements remain unchanged.

Observed result:

A clinical note was added to DemoPatient2
using the DemoDoctor account.

Note content:

`Test note: Symptoms reviewed. Previous acquisition interrupted. Repeat physiological recording.`

The note appeared in the clinical history with
the doctor identifier and timestamp.

The existing symptoms and acquisition metadata
remained visible.

Result: PASS.

### 8.5. Real-Time Physician Monitoring

Scenario:

The doctor activates live monitoring for
a selected patient.

Expected result:

- The monitoring functionality can be activated.
- The application requests active physiological data.
- ECG and EMG graphs display available samples.
- If no active acquisition exists, the graphs
  remain in a waiting state.

Observed result:

Live monitoring was activated in DoctorGUI.

The Start Live Monitoring button became disabled
and the Stop Live Monitoring button became enabled.

The selected patient did not have an active
physiological acquisition.

The ECG and EMG graphs remained in a waiting state.

Result:

- Monitoring activation: PASS.
- Behavior without an active acquisition: PASS.
- Live visualization of physical ECG and EMG
  samples: requires confirmation.

Overall result: PARTIAL.

## 9. Protocol Verification

The communication protocol has been reviewed
against the client and server implementations.

Patient protocol operations:

- REGISTER
- LOGIN
- SYMPTOMS
- SIGNAL_START
- SIGNAL_DATA
- SIGNAL_END
- SIGNAL_END_ERROR
- DISCONNECT

Doctor protocol operations:

- DOCTOR_LOGIN
- LIST_PATIENTS
- GET_SYMPTOMS
- GET_ACQUISITIONS
- GET_SIGNAL
- GET_NOTES
- ADD_NOTE
- GET_ACTIVE_SIGNAL
- DISCONNECT

The protocol uses newline-delimited UTF-8
text messages transmitted through TCP sockets.

The message formats, responses and error handling
are documented in protocol.md.

## 10. Reproducing the Tests

### 10.1. Automated Tests

Using IntelliJ IDEA:

1. Open the project.
2. Verify that the Java SDK is configured.
3. Allow the project dependencies to load.
4. Locate src/test/java.
5. Right-click the test directory.
6. Select Run Tests.
7. Verify the test execution results.

The automated network tests use local test
servers where required.

### 10.2. Manual Functional Tests

1. Configure TELEMEDICINE_ADMIN_PASSWORD.
2. Run server.ServerGUI.
3. Click Start Server.
4. Run patient.PatientGUI.
5. Register or authenticate a test patient.
6. Submit symptoms.
7. Perform an acquisition when BITalino is available.
8. Create a doctor account through ServerGUI.
9. Run doctor.DoctorGUI.
10. Authenticate the doctor.
11. Select the test patient.
12. Review the patient history.
13. Add a clinical note.
14. Test live monitoring.
15. Disconnect the clients.
16. Perform a controlled server shutdown.

### 10.3. SQLite Verification

The following read-only commands can be used
from the project working directory.

Verify stored symptoms:

```bash
sqlite3 -readonly -line telemedicine.db \
"SELECT * FROM symptoms ORDER BY id DESC LIMIT 5;"
```

Verify monitoring sessions:

```bash
sqlite3 -readonly -line telemedicine.db \
"SELECT * FROM sessions ORDER BY session_id DESC LIMIT 5;"
```

Verify physiological acquisitions:

```bash
sqlite3 -readonly -line telemedicine.db \
"SELECT * FROM acquisitions ORDER BY acquisition_id DESC LIMIT 5;"
```

Verify clinical notes:

```bash
sqlite3 -readonly -line telemedicine.db \
"SELECT * FROM notes;"
```

These commands require the SQLite command-line
utility to be installed.

## 11. Known Limitations and Remaining Verification

The following items should be addressed or
documented before final submission:

- Consolidate the physical BITalino test evidence
  provided by the team member who performed
  hardware testing.
- Confirm successful ECG and EMG sample acquisition,
  transmission and storage.
- Confirm physical BITalino disconnection during
  an active recording.
- Verify automatic BITalino port detection after
  the latest implementation change.
- Confirm live physician visualization using
  physiological samples.
- Confirm historical physiological sample retrieval
  through the Doctor Application.
- Verify the final automated test results after
  all implementation changes.

Current implementation limitations include:

- Physiological samples are stored as raw ADC counts.
- Communication uses plain TCP without TLS.
- BITalino errors may require manual acquisition stopping.
- Reconnection requires manual authentication.
- Physician monitoring uses periodic polling.
- Concurrent doctor requests share a client connection
  without explicit request synchronization.
- TXT and SQLite finalization are separate operations.

These limitations are consistent with the academic
prototype scope of the project.

## 12. Final Verification Summary

| Verification area | Status |
|---|---|
| Confirmed automated test execution | 34/34 PASS |
| PatientHandler tests | 8/8 PASS |
| DoctorClient tests | 4/4 PASS |
| Patient registration and authentication | PASS |
| Symptom submission and storage | PASS |
| Concurrent patient connections | PASS |
| Invalid input handling | PASS |
| Client disconnection handling | PASS |
| Administrator shutdown | PASS |
| Database persistence | PASS |
| Patient data separation | PASS |
| Doctor account creation | PASS |
| Doctor authentication | PASS |
| Clinical history retrieval | PASS |
| Clinical note creation | PASS |
| BITalino communication failure handling | PASS |
| Physical BITalino acquisition | Team testing performed; evidence to be consolidated |
| Live physician monitoring without active acquisition | PASS |
| Live physician monitoring with physical samples | Requires confirmation |

The system has been evaluated through automated
testing and manual functional verification.

Physical BITalino testing has also been performed
by the project team.

The remaining verification activities concern
consolidation of hardware evidence and confirmation
of the final implementation state.

The system is an educational telemedicine prototype
and is not intended for clinical diagnosis,
treatment or production deployment.
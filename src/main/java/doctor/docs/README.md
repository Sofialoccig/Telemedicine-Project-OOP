# Doctor Application

**Home Telemonitoring System for Patients with Obstructive Sleep Apnea (OSA)**

Telemedicine Project
Universidad CEU San Pablo — Biomedical Engineering — Academic Year 2026–2027

### Team — Group 6

- Sofía Locci
- Laura Marín
- Guillermo Lozano
- Manuela Torres

---

## 1. Overview

The Doctor Application is the client used by authorized doctors to remotely review the information of patients with Obstructive Sleep Apnea (OSA): reported symptoms, physiological acquisition history, stored recordings and clinical notes. It also allows live monitoring of ECG and EMG through the Hospital Server.

It is one of the three independent applications of the system (Patient Application, Hospital Server and Doctor Application). Both a graphical and a console interface are available.

This project is an educational prototype and is not intended for clinical diagnosis or treatment.

## 2. Main Functionalities

- Doctor authentication.
- Patient selection.
- Review of patient-reported symptoms.
- Review of physiological acquisition history.
- Retrieval of stored physiological recordings.
- Clinical note creation and consultation.
- Real-time ECG and EMG monitoring through the server (GUI only).

Doctors cannot register themselves: accounts must be created by the administrator from the Hospital Server (`Create Doctor` in `ServerGUI` or `createdoctor` in the console server). A BITalino device is **not** needed.

## 3. Communication with the Server

The Doctor Application connects to the Hospital Server through **TCP port 8081** by default (`localhost` as default IP). If the administrator has configured a different doctor port, enter that one instead.

The applications use a custom text-based protocol over TCP:

- UTF-8 encoding, newline-delimited messages, pipe-separated fields.
- `;` separates records and `,` separates values in server responses.
- Socket read timeout of 10 seconds.
- Commands used by this application: `DOCTOR_LOGIN`, `LIST_PATIENTS`, `GET_SYMPTOMS`, `GET_ACQUISITIONS`, `GET_SIGNAL`, `ADD_NOTE`, `GET_NOTES`, `GET_ACTIVE_SIGNAL` and `DISCONNECT`.

Clinical notes are limited to 500 characters and cannot contain `|` or `;`, since they are protocol delimiters.

The complete specification is available in [Communication Protocol](../../../../../docs/protocol.md).

## 4. Data Reviewed by the Doctor

- **Symptoms:** daytime sleepiness, morning headache, nighttime awakenings and non-restorative sleep, each submission with its timestamp.
- **Acquisitions:** identifier, start time, end time and status. The acquisition ID is not the monitoring session ID, although the GUI may label it "Session".
- **Acquisition status:** `ACTIVE`, `COMPLETED` or `INTERRUPTED`.
- **Signals:** ECG (A2) and EMG (A1), 100 Hz, raw ADC counts, sent by the patient in blocks of about 5 seconds.
- **Clinical notes:** content, doctor and timestamp.

### Live monitoring

`DoctorGUI` requests the active recording of the selected patient every 2 seconds and displays up to the latest 500 samples per signal. If the patient has no active acquisition, the application waits. Stopping live monitoring does not interrupt the patient's acquisition. See the [Signal Justification](../../../../../docs/signal-justification.md).

## 5. Requirements

**Software**

- Java Development Kit (JDK) 21.
- Apache Maven 3.9.x recommended.
- IntelliJ IDEA or another Maven-compatible IDE.
- A running Hospital Server reachable from the doctor's computer.
- A doctor account created by the administrator.

**Maven dependencies** (defined in `pom.xml`, downloaded automatically)

| Dependency | Version |
|---|---|
| SQLite JDBC | 3.50.3.0 |
| JUnit Jupiter | 5.11.0 |
| jSerialComm | 2.11.2 |
| Apache Commons Lang | 3.19.0 |

## 6. How to Run

The Hospital Server must be running first (run `server.ServerGUI` or `server.HospitalServer`; see the [Administrator Manual](../../../../../docs/administrator-manual.md)).

| Interface | Main class | Port |
|---|---|---|
| Doctor GUI (recommended) | `doctor.DoctorGUI` | 8081 |
| Doctor Console | `doctor.DoctorApp` | 8081 |

**Doctor GUI**

1. Run `doctor.DoctorGUI`.
2. Enter the server IP address and port (use `localhost` if everything runs on the same computer).
3. Enter the doctor credentials and click **Connect & Login**.
4. Select a patient (use **Refresh List** if it does not appear) and click **Load History**.
5. Review symptoms, acquisition history and clinical notes; add a note with **Add Clinical Note**.
6. Click **Start Live Monitoring** when required.
7. Click **Stop Live Monitoring** before finishing the review.
8. Click **Disconnect**.

**Doctor Console** — run `doctor.DoctorApp`, connect, log in and select a patient. Menu: 1 view symptoms, 2 view monitoring sessions, 3 view the signal of a session, 4 view notes, 5 add a note, 0 back. It does not provide graphical live monitoring.

Full instructions and troubleshooting: [Doctor User Manual](doctor-user-manual.md).

## 7. Module Structure

```
doctor/
├── DoctorGUI.java               Graphical interface and live signal graphs
├── DoctorApp.java               Console interface
├── model/
│   ├── Doctor.java
│   ├── Patient.java
│   └── symptoms/                Symptoms.java, SymptomType.java
├── network/
│   ├── DoctorClient.java        TCP client and protocol messages
│   └── DoctorClientException.java
└── docs/                        Doctor user manual and images
```

## 8. Testing

Automated JUnit 5 tests related to this application:

- `doctor/model/DoctorTest.java` — doctor model.
- `doctor/network/DoctorClientTest.java` — doctor communication protocol and validation.

Run them from IntelliJ IDEA (right-click `src/test/java` → *Run Tests*) or, if Maven is available, with:

```
mvn test
```

Results of the automated and acceptance tests are documented in [Test Evidence](../../../../../docs/test-evidence.md). Run the full suite again before submission to confirm the final state of the repository.

## 9. Current Limitations

- Educational prototype.
- Real-time monitoring uses periodic polling (every 2 seconds); the server returns the whole current recording file instead of only new samples, and new samples may not be available in every request because the patient sends blocks of about 5 seconds.
- Concurrent `DoctorGUI` operations share one client connection without explicit request synchronization, which may cause communication conflicts.
- TCP communication is not encrypted using TLS.
- Password storage requires further security improvements.
- Signals are raw ADC counts, not calibrated physical units.
- The delimiter-based protocol has no general escaping mechanism (notes cannot contain `|` or `;`).
- The system does not automatically diagnose OSA.

## 10. Data Protection

Only synthetic or appropriately anonymized data should be used during testing and demonstrations. Doctor credentials, personal information and private physiological recordings must not be committed to the public repository.

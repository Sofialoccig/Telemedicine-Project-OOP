# Hospital Server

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

The Hospital Server is the central component of the system. It receives, validates, processes and stores the information sent by the Patient Application, and provides it to authorized doctors through the Doctor Application.

It is one of the three independent applications of the system (Patient Application, Hospital Server and Doctor Application). Both a graphical and a console interface are available.

This project is an educational prototype and is not intended for clinical diagnosis or treatment.

## 2. Main Functionalities

- TCP communication with patient and doctor applications.
- Independent threads for concurrent client connections.
- Patient authentication and request validation.
- Monitoring session management.
- Physiological acquisition management.
- Persistent storage using SQLite and TXT files.
- Administrator authentication.
- Active client monitoring.
- Controlled server shutdown.
- Doctor account creation.
- Handling of interrupted acquisitions and connections.

## 3. Architecture and Communication

| Client | Default port |
|---|---|
| Patient Application | 8080 |
| Doctor Application | 8081 |

Both ports can be changed before starting the server; they must be different, available and between 1 and 65535. Each connection is handled in its own thread (`PatientHandler` and `DoctorHandler`), so a client failure does not stop the server or affect other clients.

The server uses the custom text-based protocol of the project (UTF-8, newline-delimited messages, pipe-separated fields). Unknown commands receive `ERROR_UNKNOWN_COMMAND`. See [Communication Protocol](../../../../../docs/protocol.md).

## 4. Data Persistence

The server uses a hybrid persistence model.

**SQLite database** (`telemedicine.db`), initialized automatically at startup, with six tables:

| Table | Purpose |
|---|---|
| `patients` | Patient accounts |
| `doctors` | Doctor accounts |
| `sessions` | Patient monitoring sessions |
| `symptoms` | Patient-reported symptoms |
| `acquisitions` | Physiological acquisition metadata and file path |
| `notes` | Clinical notes |

**Physiological recording files** — ECG and EMG samples are stored in individual TXT files named `<username>_session<sessionId>_<timestamp>.txt`, managed by `PhysiologicalFileManager`.

Acquisition statuses: `ACTIVE`, `COMPLETED`, `INTERRUPTED`.

The database and the recording files must be kept together. Data is preserved across restarts if the same database file is used. See the [Database ER Diagram](../../../../../docs/diagrams/Database%20ER%20Diagram.png).

## 5. Requirements

- Java Development Kit (JDK) 21.
- Apache Maven 3.9.x recommended.
- IntelliJ IDEA or another Maven-compatible IDE.
- Two available, different TCP ports (default 8080 and 8081).
- Permission to create and modify the database and recording files.
- The `TELEMEDICINE_ADMIN_PASSWORD` environment variable.

| Dependency | Version |
|---|---|
| SQLite JDBC | 3.50.3.0 |
| JUnit Jupiter | 5.11.0 |
| jSerialComm | 2.11.2 |
| Apache Commons Lang | 3.19.0 |

All dependencies are defined in `pom.xml` and downloaded automatically by Maven. A BITalino device is not required.

## 6. How to Run

### Step 1 — Configure the administrator password

Set the environment variable `TELEMEDICINE_ADMIN_PASSWORD` before starting the server. In IntelliJ IDEA:

1. Open **Run > Edit Configurations**.
2. Select the `ServerGUI` or `HospitalServer` configuration.
3. In **Environment variables**, add `TELEMEDICINE_ADMIN_PASSWORD=<your private password>`.
4. Save the configuration.

It must be set separately for each run configuration. If it is missing or empty the server reports a configuration error and cannot start normally. **Do not commit the administrator password to GitHub.**

### Step 2 — Start the server

| Interface | Main class | Ports |
|---|---|---|
| Hospital Server GUI (recommended) | `server.ServerGUI` | 8080 / 8081 |
| Hospital Server Console | `server.HospitalServer` | 8080 / 8081 |

- **GUI:** run `server.ServerGUI`, enter the ports (or keep the defaults) and click **Start Server**. The interface shows server status, active connections, ports and the activity log.
- **Console:** run `server.HospitalServer`; press Enter without a number to use the default port.

### Step 3 — Create doctor accounts

Doctor accounts must be created by the administrator.

- **GUI:** click **Create Doctor**, enter the administrator password and the new doctor's username and password.
- **Console:** type `createdoctor` and follow the prompts.

Usernames and passwords cannot be empty or contain `|`.

### Step 4 — Shut down the server

- **GUI:** click **Shutdown Server**, enter the administrator password, review the active client information and confirm or cancel.
- **Console:** type `shutdown`, enter the password and answer `y` or `n` if clients are connected.

Wherever possible, wait for active acquisitions to finish; forcing a shutdown can interrupt recordings.

Use `localhost` for the clients when everything runs on the same computer; otherwise clients must use the IP address of the computer running the server.

Full instructions and troubleshooting: [Administrator User Manual](admin-user-manual.md).

## 7. Handling of Interruptions

If a patient disconnects unexpectedly during an acquisition, the server tries to finalize the recording, record its end time, mark it `INTERRUPTED`, finalize the monitoring session and release the connection resources. Samples already received are kept, and the server does not need to be restarted.

## 8. Module Structure

```
server/
├── ServerGUI.java               Graphical interface
├── HospitalServer.java          Console interface and server startup
├── database/
│   └── DatabaseManager.java     SQLite access
├── models/
│   ├── Doctor.java
│   ├── Patient.java
│   └── symptoms/                Symptoms.java, SymptomType.java
├── network/
│   ├── PatientHandler.java      Patient connection thread
│   └── DoctorHandler.java       Doctor connection thread
├── storage/
│   └── PhysiologicalFileManager.java   TXT recording files
└── docs/                        Administrator manual and images
```

## 9. Testing

Automated JUnit 5 tests related to the server:

- `server/network/PatientHandlerTest.java` — server-side validation: symptoms without login or malformed, signal start, invalid signal data and unexpected disconnection during an acquisition.
- `MultiplePatientsTest.java` — concurrent patient connections.
- `SymptomsTest.java` — symptom handling (`server.models.symptoms`).

Run them from IntelliJ IDEA (right-click `src/test/java` → *Run Tests*) or, if Maven is available, with:

```
mvn test
```

Results of the automated and acceptance tests are documented in [Test Evidence](../../../../../docs/test-evidence.md). Run the full suite again before submission to confirm the final state of the repository.

## 10. Current Limitations

- Educational prototype.
- TCP communication is not encrypted using TLS.
- Password storage requires further security improvements.
- Signals are stored as raw ADC counts; recording timestamps are generated by the server and individual samples have no timestamp.
- TXT and SQLite finalization are separate operations and may become inconsistent if a storage operation fails.
- `SIGNAL_DATA` messages are not acknowledged, and sample validation does not enforce ADC range or block size.
- Real-time physician monitoring returns the whole current recording file on each request.
- Some acquisition errors require manual intervention.
- The system does not automatically diagnose OSA.

## 11. Data Protection

Only synthetic or appropriately anonymized data should be used during testing and demonstrations. Volunteer physiological recordings require appropriate consent. The administrator password, the database (`telemedicine.db`), personal information and private physiological recordings must not be committed to the public repository.

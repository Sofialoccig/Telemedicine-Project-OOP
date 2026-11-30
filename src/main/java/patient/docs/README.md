# Patient Application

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

The Patient Application is the client used by patients with Obstructive Sleep Apnea (OSA). It lets the patient report OSA-related symptoms and acquire ECG and EMG signals with BITalino, and sends all this information to the Hospital Server, where it is validated, processed and stored for subsequent review by authorized doctors.

It is one of the three independent applications of the system (Patient Application, Hospital Server and Doctor Application). Both a graphical and a console interface are available.

This project is an educational prototype and is not intended for clinical diagnosis or treatment.

## 2. Main Functionalities

- Dynamic patient registration and authentication.
- Automatic monitoring session creation after login.
- Reporting of OSA-related symptoms:
  - Daytime sleepiness.
  - Morning headache.
  - Nighttime awakenings.
  - Non-restorative sleep.
- ECG and EMG acquisition using BITalino.
- Physiological signal transmission to the Hospital Server.
- Graphical visualization of acquired signals (GUI only).
- Acquisition start and stop management.
- Communication error detection and manual reconnection.

Symptom reporting does not require a BITalino device.

## 3. Communication with the Server

The Patient Application connects to the Hospital Server through **TCP port 8080** by default (`localhost` as default IP). If the administrator has configured a different patient port, enter that one instead.

The applications use a custom text-based protocol over TCP:

- UTF-8 encoding, newline-delimited messages, pipe-separated fields.
- Socket read timeout of 10 seconds.
- Commands used by this application: `REGISTER`, `LOGIN`, `SYMPTOMS`, `SIGNAL_START`, `SIGNAL_DATA`, `SIGNAL_END`, `SIGNAL_END_ERROR` and `DISCONNECT`.

Patient credentials cannot be empty and cannot contain the `|` character or control characters.

The complete specification is available in [Communication Protocol](../../../../../docs/protocol.md).

## 4. Physiological Signal Acquisition

| Parameter | Configuration |
|---|---|
| ECG | Analog channel A2 |
| EMG | Analog channel A1 |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Block duration | Approximately 5 seconds |
| Signal representation | Raw ADC counts |
| Device communication | Bluetooth |

The `BitalinoManager` class manages device discovery, connection, acquisition, channel extraction and disconnection. The BITalino port can be entered in `PatientGUI`; if the port field is empty, the application requests automatic device detection (which depends on device availability and operating system configuration).

ECG and EMG are sent to the server in separate `SIGNAL_DATA` messages. For further information, see the [Signal Justification](../../../../../docs/signal-justification.md).

## 5. Requirements

**Software**

- Java Development Kit (JDK) 21.
- Apache Maven 3.9.x recommended.
- IntelliJ IDEA or another Maven-compatible IDE.
- A running Hospital Server reachable from the patient's computer.

**Maven dependencies** (defined in `pom.xml`, downloaded automatically)

| Dependency | Version |
|---|---|
| SQLite JDBC | 3.50.3.0 |
| JUnit Jupiter | 5.11.0 |
| jSerialComm | 2.11.2 |
| Apache Commons Lang | 3.19.0 |

**Hardware** (only for physical acquisition)

- BITalino device with sufficient battery.
- ECG sensor connected to A2.
- EMG sensor connected to A1.
- Bluetooth communication and an available communication port for the device (e.g. `COM3` on Windows).

## 6. How to Run

The Hospital Server must be running first (run `server.ServerGUI` or `server.HospitalServer`; see the [Administrator Manual](../../../../../docs/administrator-manual.md)).

| Interface | Main class | Port |
|---|---|---|
| Patient GUI (recommended) | `patient.PatientGUI` | 8080 |
| Patient Console | `patient.PatientApp` | 8080 |

**Patient GUI**

1. Run `patient.PatientGUI`.
2. Enter the server IP address and port (use `localhost` if everything runs on the same computer).
3. Click **Register** to create a new patient or **Login** if you already have an account.
4. Select the corresponding OSA symptoms and click **Send Symptoms**.
5. When physiological acquisition is required, turn on BITalino and enter its port in the **Port** field (leave it empty for automatic detection).
6. Click **Start Acquisition** and check that ECG and EMG are displayed.
7. Click **Stop Acquisition**.
8. Click **Disconnect** when finished.

**Patient Console** — run `patient.PatientApp` and follow the menus: connection menu (Connect), authentication menu (Register / Login) and patient menu (Send symptoms, Send signals, Disconnect). It does not show graphical real-time signals.

If the server connection is lost, the application notifies the patient, returns to the authentication screen and the patient must log in again (manual reconnection). An interrupted acquisition is not resumed automatically.

Full instructions and troubleshooting: [Patient User Manual](patient-user-manual.md).

## 7. Module Structure

```
patient/
├── PatientGUI.java              Graphical interface
├── PatientApp.java              Console interface
├── bitalino/
│   ├── BitalinoManager.java     BITalino discovery, connection and acquisition
│   └── BitalinoConnectionMain.java
├── model/
│   ├── Patient.java
│   └── symptoms/                Symptoms.java, SymptomType.java
├── network/
│   ├── PatientClient.java       TCP client and protocol messages
│   └── PatientClientException.java
└── docs/                        Patient user manual and images
```

The BITalino API classes used by this module are in `ceu/biolab/`.

## 8. Testing

Automated JUnit 5 tests related to this application:

- `patient/model/PatientTest.java` — patient credential validation.
- `patient/network/PatientClientProtocolTest.java` — patient communication protocol.
- `patient/PatientAppTest.java` — console application: credential validation and symptom collection.
- `patient/bitalino/BitalinoManagerTest.java` — BITalino device discovery (`findDevices`).

Run them from IntelliJ IDEA (right-click `src/test/java` → *Run Tests*) or, if Maven is available, with:

```
mvn test
```

Results of the automated and acceptance tests are documented in [Test Evidence](../../../../../docs/test-evidence.md). Run the full suite again before submission to confirm the final state of the repository.

Physical BITalino testing has also been performed by members of the project team.

## 9. Current Limitations

- Educational prototype.
- Physiological signals are sent and stored as raw ADC counts.
- Sampling frequency (100 Hz) and channels are fixed in the current implementation.
- TCP communication is not encrypted using TLS.
- `SIGNAL_START_OK` only confirms server-side initialization, not the physical BITalino connection.
- After a BITalino error the patient must press **Stop Acquisition** to complete finalization.
- Reconnection to the server is manual.
- Physical acquisition depends on BITalino availability and Bluetooth communication.
- The system does not automatically diagnose OSA.

## 10. Data Protection

Only synthetic or appropriately anonymized data should be used during testing and demonstrations. Volunteer physiological recordings require appropriate consent. Personal information and private physiological recordings must not be committed to the public repository.

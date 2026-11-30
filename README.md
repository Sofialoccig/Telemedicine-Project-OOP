# Home Telemonitoring System for Patients with Obstructive Sleep Apnea (OSA)

## Telemedicine Project

Universidad CEU San Pablo
Biomedical Engineering
Academic Year 2026–2027

### Team — Group 6

- Sofía Locci
- Laura Marín
- Guillermo Lozano
- Manuela Torres

## 1. Project Overview

This project is a Java-based telemedicine system designed
for the remote monitoring of patients with Obstructive
Sleep Apnea (OSA).

The system combines patient-reported symptoms with
physiological signals acquired using BITalino.

The information is transmitted to a Hospital Server,
where it is validated, processed and stored for
subsequent review by authorized doctors.

The system consists of three independent applications:

- Patient Application.
- Hospital Server.
- Doctor Application.

Both console-based and graphical interfaces are available.

This project is an educational prototype and is not
intended for clinical diagnosis or treatment.

## 2. Main Functionalities

### Patient Application

- Dynamic patient registration and authentication.
- Automatic monitoring session creation after login.
- Reporting of OSA-related symptoms:
  - Daytime sleepiness.
  - Morning headache.
  - Nighttime awakenings.
  - Non-restorative sleep.
- ECG and EMG acquisition using BITalino.
- Physiological signal transmission to the Hospital Server.
- Graphical visualization of acquired signals.
- Acquisition start and stop management.
- Communication error detection and manual reconnection.

### Hospital Server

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

### Doctor Application

- Doctor authentication.
- Patient selection.
- Review of patient-reported symptoms.
- Review of physiological acquisition history.
- Retrieval of stored physiological recordings.
- Clinical note creation and consultation.
- Real-time ECG and EMG monitoring through the server.

## 3. System Architecture

The system follows a client-server architecture based
on TCP/IP communication.

The Patient Application communicates with the Hospital
Server through port 8080.

The Doctor Application communicates with the Hospital
Server through port 8081.

The Hospital Server manages communication, validation,
monitoring sessions and persistent storage.

![System Architecture](docs/diagrams/System%20Architecture%20Diagram.png)

## 4. Technologies

| Technology | Purpose |
|---|---|
| Java | Application development |
| Java Swing | Graphical user interfaces |
| TCP/IP sockets | Network communication |
| Multithreading | Concurrent client management |
| SQLite | Structured data persistence |
| TXT files | Physiological signal storage |
| BITalino | Physiological signal acquisition |
| Maven | Dependency and build management |
| JUnit 5 | Automated testing |
| Git and GitHub | Version control |

## 5. Physiological Signal Acquisition

The system acquires two physiological signals using
BITalino:

| Parameter | Configuration |
|---|---|
| ECG | Analog channel A2 |
| EMG | Analog channel A1 |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Block duration | Approximately 5 seconds |
| Signal representation | Raw ADC counts |
| Device communication | Bluetooth |

The BitalinoManager class manages device discovery,
connection, acquisition, channel extraction and
disconnection.

ECG and EMG samples are transmitted to the Hospital
Server during acquisition.

For further information, see the
[Signal Justification](docs/technical/signal-justification.md).

## 6. Communication Protocol

The applications communicate using a custom
text-based application protocol over TCP.

The protocol uses:

- UTF-8 character encoding.
- Newline-delimited messages.
- Pipe-separated message fields.
- Request and response commands.
- Patient authentication and identification.
- Acquisition start, data and end commands.
- Error detection and handling.

The complete protocol specification is available in
[Communication Protocol](docs/technical/protocol.md).

## 7. Data Persistence

The system uses a hybrid persistence model.

### SQLite Database

The database stores structured information in six tables:

- patients
- sessions
- symptoms
- acquisitions
- doctors
- notes

### Physiological Recording Files

ECG and EMG samples are stored in individual TXT files.

Each physiological acquisition is associated with a
patient monitoring session.

Acquisition statuses include:

- ACTIVE
- COMPLETED
- INTERRUPTED

![Database ER Diagram](docs/diagrams/Database%20ER%20Diagram.png)

## 8. Installation and Requirements

### Software Requirements

- Java Development Kit (JDK) 21.
- Apache Maven 3.9.x recommended.
- IntelliJ IDEA or another Maven-compatible IDE.
- Available TCP ports 8080 and 8081.

### Maven Dependencies

| Dependency | Version |
|---|---|
| SQLite JDBC | 3.50.3.0 |
| JUnit Jupiter | 5.11.0 |
| jSerialComm | 2.11.2 |
| Apache Commons Lang | 3.19.0 |

All dependencies are defined in pom.xml and are
downloaded automatically by Maven.

### Hardware Requirements

- BITalino device.
- ECG sensor connected to A2.
- EMG sensor connected to A1.
- Bluetooth communication.

BITalino is only required for physical physiological
signal acquisition.

### Opening the Project

1. Clone or download the GitHub repository.
2. Open the project in IntelliJ IDEA.
3. Import pom.xml as a Maven project.
4. Configure JDK 21 as the Project SDK.
5. Allow Maven to download all dependencies.
6. Configure the administrator password.
7. Follow the Quick Start instructions.

### Opening the Project

1. Clone or download the GitHub repository.
2. Open the project in IntelliJ IDEA.
3. Import it as a Maven project using pom.xml.
4. Allow Maven to download the required dependencies.
5. Configure the appropriate Java SDK.

## 9. Quick Start

### Step 1 — Configure the Administrator Password

Before starting the Hospital Server, configure the
following environment variable:

TELEMEDICINE_ADMIN_PASSWORD

In IntelliJ IDEA:

1. Open Run > Edit Configurations.
2. Select the ServerGUI or HospitalServer configuration.
3. Locate Environment variables.
4. Add TELEMEDICINE_ADMIN_PASSWORD with a private password.
5. Save the configuration.

Do not commit the administrator password to GitHub.

### Step 2 — Start the Hospital Server

Run the following main class:

server.ServerGUI

Click Start Server.

The server initializes the SQLite database and opens
the following communication ports:

- Patient connections: 8080.
- Doctor connections: 8081.

Alternatively, run the console-based HospitalServer.

### Step 3 — Start the Patient Application

Run:

patient.PatientGUI

1. Enter the server IP address and port 8080.
2. Register a new patient or log in.
3. Select the corresponding OSA symptoms.
4. Click Send Symptoms.
5. Connect BITalino when physiological acquisition
   is required.
6. Start and stop the acquisition.
7. Disconnect when finished.

Alternatively, run patient.PatientApp.

### Step 4 — Create a Doctor Account

From ServerGUI:

1. Click Create Doctor.
2. Enter the administrator password.
3. Enter the new doctor username and password.

Doctor accounts must be created by the administrator.

### Step 5 — Start the Doctor Application

Run:

doctor.DoctorGUI

1. Enter the server IP address and port 8081.
2. Enter the doctor credentials.
3. Click Connect & Login.
4. Select a patient.
5. Review symptoms, acquisition history and clinical notes.
6. Start Live Monitoring when required.
7. Stop Live Monitoring before finishing the review.
8. Disconnect.

Alternatively, run doctor.DoctorApp.

### Step 6 — Shut Down the Hospital Server

1. Click Shutdown Server in ServerGUI.
2. Enter the administrator password.
3. Review the active client information.
4. Confirm or cancel shutdown when requested.

For additional instructions, consult the user and
administrator manuals.

## 10. Application Entry Points

| Application | Main Class | Port |
|---|---|---|
| Hospital Server GUI | server.ServerGUI | 8080 / 8081 |
| Hospital Server Console | server.HospitalServer | 8080 / 8081 |
| Patient GUI | patient.PatientGUI | 8080 |
| Patient Console | patient.PatientApp | 8080 |
| Doctor GUI | doctor.DoctorGUI | 8081 |
| Doctor Console | doctor.DoctorApp | 8081 |

Use localhost when all applications are running on
the same computer.

When using different computers, enter the IP address
of the computer running the Hospital Server.

## 11. Automated and Acceptance Testing

The project includes automated JUnit tests covering:

- Patient credential validation.
- Symptom handling.
- Patient communication protocol.
- Doctor communication protocol.
- BITalino management.
- Server-side validation.
- Physiological acquisition management.
- Concurrent patient connections.
- Unexpected disconnections.
- Communication error handling.

Latest confirmed complete automated test execution:

- Date: 26 November 2026.
- Result: 34/34 tests passed.

### Running Tests

Using IntelliJ IDEA:

1. Locate src/test/java.
2. Right-click the test directory.
3. Select Run Tests.
4. Review the test results.

If Maven is installed and available from the terminal,
the tests can also be executed using:

    mvn test

Physical BITalino testing has also been performed by
members of the project team.

Detailed test scenarios, expected results, observed
results and limitations are available in
[Test Evidence](docs/testing/test-evidence.md).

## 12. Documentation

| Document | Description |
|---|---|
| [Project Goals](docs/technical/project-goals.md) | Project objectives and clinical context |
| [Expected Functionality](docs/technical/expected-functionality.md) | System requirements and functionality |
| [Signal Justification](docs/technical/signal-justification.md) | ECG and EMG selection and configuration |
| [Communication Protocol](docs/technical/protocol.md) | Network messages and communication rules |
| [User Manual](docs/manuals/user-manual.md) | Patient and doctor application instructions |
| [Administrator Manual](docs/manuals/administrator-manual.md) | Server configuration and administration |
| [Test Evidence](docs/testing/test-evidence.md) | Automated and acceptance testing |

### Technical Diagrams

- [System Architecture Diagram](docs/diagrams/System%20Architecture%20Diagram.png)
- [UML Class Diagram](docs/diagrams/UML%20Class%20Diagram.png)
- [Database ER Diagram](docs/diagrams/Database%20ER%20Diagram.png)
- [Physiological Acquisition Sequence Diagram](docs/diagrams/Physiological%20Acquisition%20Sequence%20Diagram.png)

## 13. Project Structure

    Telemedicine-Project/
    ├── README.md
    ├── pom.xml
    ├── .gitignore
    ├── docs/
    │   ├── diagrams/
    │   ├── project-goals.md
    │   ├── expected-functionality.md
    │   ├── signal-justification.md
    │   ├── protocol.md
    │   ├── user-manual.md
    │   ├── administrator-manual.md
    │   └── test-evidence.md
    └── src/
        ├── main/java/
        │   ├── ceu/biolab/
        │   ├── patient/
        │   ├── server/
        │   └── doctor/
        └── test/java/

## 14. Current Limitations

- The system is an educational prototype.
- Physiological signals are stored as raw ADC counts.
- The sampling frequency limits the physiological
  frequency content that can be represented.
- Real-time physician monitoring uses periodic polling.
- TCP communication is not encrypted using TLS.
- Password storage requires further security improvements.
- Physical acquisition depends on BITalino availability
  and Bluetooth communication.
- Some acquisition errors require manual intervention.
- The system does not automatically diagnose OSA.

## 15. Data Protection

Only synthetic or appropriately anonymized data should
be used during testing and demonstrations.

Volunteer physiological recordings require appropriate
consent.

Administrator credentials, personal information and
private physiological recordings must not be committed
to the public repository.

## 16. Project Status

Final submission: 1 December 2026.

The project includes patient, hospital server and doctor
applications, physiological acquisition, persistent
storage, concurrent communication, graphical interfaces
and automated testing.

Final verification and documentation review are being
completed before submission.
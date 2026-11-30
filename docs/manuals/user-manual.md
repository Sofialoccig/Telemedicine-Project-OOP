# User Manual - OSA Telemedicine System

## 1. Purpose

This manual explains how patients and doctors can use
the OSA Telemedicine System.

The system is an educational telemonitoring prototype
and is not intended for clinical diagnosis or treatment.

## 2. Requirements

Before using the applications, ensure that:

- Java and the required project dependencies are installed.
- The Hospital Server is running and accessible.
- The correct server IP address and port are available.
- BITalino is available for physiological acquisition.
- ECG and EMG sensors are correctly connected.
- Bluetooth communication is available.

BITalino is not required for symptom reporting or
reviewing previously stored patient information.

## 3. Application Configuration

| Application | Main class | Default port |
|---|---|---|
| Patient Console | patient.PatientApp | 8080 |
| Patient GUI | patient.PatientGUI | 8080 |
| Doctor Console | doctor.DoctorApp | 8081 |
| Doctor GUI | doctor.DoctorGUI | 8081 |

Use localhost when the client and server are running
on the same computer.

When using different computers, enter the IP address
of the computer running the Hospital Server.

The graphical applications allow users to configure
the server IP address and port without modifying
the source code.

## 4. Patient Application

### 4.1. Registration

New patients must register before logging in.

In PatientGUI:

1. Run patient.PatientGUI.
2. Enter the server IP address and port.
3. Enter a username and password.
4. Click Register.
5. Verify that registration and authentication are successful.

After successful registration, PatientGUI automatically
attempts to log in using the registered credentials.

If the username already exists, choose a different one.

In PatientApp, select the registration option and
follow the console instructions.

### 4.2. Login

1. Enter the registered username and password.
2. Click Login.
3. Verify that authentication was successful.
4. Access the patient menu.

A monitoring session is automatically created by
the Hospital Server after successful login.

### 4.3. Reporting Symptoms

The patient can report the following OSA symptoms:

- Daytime sleepiness.
- Morning headache.
- Nighttime awakenings.
- Non-restorative sleep.

In PatientGUI:

1. Select the checkboxes corresponding to the symptoms.
2. Click Send Symptoms.
3. Verify the confirmation message.

Checked symptoms represent true values.
Unchecked symptoms represent false values.

In PatientApp, select the symptom reporting option
and follow the console instructions.

The symptoms are stored with the patient identifier,
monitoring session ID and server-generated timestamp.

Multiple symptom submissions can be made during
the same monitoring session.

## 5. Physiological Acquisition

### 5.1. BITalino Configuration

| Parameter | Configuration |
|---|---|
| ECG | A2, index 1 |
| EMG | A1, index 0 |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Block duration | Approximately 5 seconds |
| Units | Raw ADC counts |

Before starting an acquisition:

1. Connect the ECG and EMG sensors to BITalino.
2. Turn on the BITalino device.
3. Establish the required Bluetooth connection.
4. Identify the corresponding serial port if necessary.

Example serial ports:

- Windows: COM4.
- macOS: /dev/cu.BITalino-01-09.

The actual serial port depends on the computer
and device configuration.

### 5.2. BITalino Port Selection

PatientGUI provides a configurable Port field.

Two connection methods are available:

- Manual selection: enter the corresponding serial port.
- Automatic detection: leave the Port field empty.

When the field is empty, BitalinoManager attempts
to discover available BITalino devices and select
the first detected device.

Automatic detection depends on device availability,
Bluetooth configuration and operating system support.

If automatic detection fails, enter the correct
serial port manually.

### 5.3. Starting an Acquisition

In PatientGUI:

1. Log in using a registered patient account.
2. Enter the BITalino serial port or leave the field
   empty to request automatic detection.
3. Click Start Acquisition.
4. Check the Activity Log.
5. Verify that physiological samples are received.
6. Observe the ECG and EMG waveforms.

The server first initializes the acquisition and
creates the corresponding recording file.

A successful server response does not necessarily
mean that the physical BITalino connection has
been established.

The application transmits physiological samples
to the Hospital Server during acquisition.

The server stores the samples in a TXT recording file
associated with the current monitoring session.

In PatientApp, select the physiological acquisition
option and follow the console instructions.

### 5.4. Stopping an Acquisition

In PatientGUI:

1. Click Stop Acquisition.
2. Wait for the acquisition thread to finish.
3. Check the server response in the Activity Log.
4. Verify that the acquisition controls are available again.

In PatientApp, follow the corresponding console
instructions to stop the acquisition.

A successfully finalized acquisition without a recorded
signal error is stored with the COMPLETED status.

Stopping an acquisition does not end the monitoring
session.

The patient can report additional symptoms or start
another acquisition without logging in again.

### 5.5. Acquisition Errors

If a BITalino communication error occurs:

1. Check the error message in the Activity Log.
2. Click Stop Acquisition if the acquisition remains active.
3. Wait for the stopping procedure to finish.
4. Verify the BITalino connection and serial port.
5. Reconnect the device if necessary.
6. Start a new acquisition.

When an acquisition error is detected, the application
records the error internally.

After pressing Stop Acquisition, the application
notifies the server of the interrupted acquisition
if the server connection remains available.

An interrupted acquisition is stored with the
INTERRUPTED status when finalization succeeds.

Previously received samples are preserved when the
recording is successfully finalized.

## 6. Patient Disconnection and Reconnection

### 6.1. Normal Disconnection

When the patient finishes using the application:

1. Stop any active physiological acquisition.
2. Click Disconnect.
3. Verify that the authentication screen is displayed.
4. Close the application if required.

Disconnecting ends the current monitoring session
when server-side connection cleanup is completed.

Other connected patients can continue using the system.

### 6.2. Connection Loss

If a server communication failure is detected,
PatientGUI displays a connection loss notification.

To reconnect:

1. Acknowledge the warning message.
2. Return to the authentication screen.
3. Verify that the Hospital Server is running.
4. Check the server IP address and port.
5. Enter the patient credentials.
6. Click Login.

A new monitoring session is created after successful
authentication.

Reconnection is manual rather than automatic.

If a communication failure occurs during physiological
acquisition, the patient may need to press Stop
Acquisition to complete the error handling procedure.

## 7. Doctor Application

The Doctor Application allows authorized doctors
to review stored patient information remotely.

Doctor accounts must be created by the administrator.

Two interfaces are available:

- DoctorApp: console application.
- DoctorGUI: graphical application.

### 7.1. Doctor Login

In DoctorGUI:

1. Run doctor.DoctorGUI.
2. Enter the server IP address.
3. Enter the doctor port, 8081 by default.
4. Enter the doctor username and password.
5. Click Connect & Login.
6. Verify that the doctor dashboard is displayed.

In DoctorApp, follow the console authentication
instructions.

### 7.2. Patient Selection

In DoctorGUI:

1. Open the Patient dropdown menu.
2. Select the patient to review.
3. Click Load History.

Click Refresh List if the patient list needs to
be updated.

The selected patient's symptoms, acquisition metadata
and clinical notes are displayed in the history panel.

In DoctorApp, select a patient using the console
instructions.

### 7.3. Reviewing Symptoms

The application displays previously submitted symptoms
and their corresponding timestamps.

The available symptoms are:

- Daytime sleepiness.
- Morning headache.
- Nighttime awakenings.
- Non-restorative sleep.

The doctor can review the patient's previous submissions
without modifying the original information.

### 7.4. Reviewing Physiological Acquisitions

The doctor can review the available physiological
acquisition records associated with the selected patient.

The acquisition history includes:

- Acquisition identifier.
- Start time.
- End time.
- Acquisition status.

Acquisition statuses include:

| Status | Description |
|---|---|
| ACTIVE | Acquisition has not yet been finalized. |
| COMPLETED | Acquisition was finalized successfully without a recorded signal error. |
| INTERRUPTED | Acquisition ended due to an error or unexpected interruption. |

A monitoring session is created after patient login
and may contain multiple physiological acquisitions.

The acquisition identifier is different from the
monitoring session identifier.

In the current DoctorGUI, acquisition records may
be displayed using the label Session.

### 7.5. Reviewing Stored Physiological Signals

In DoctorApp, select the physiological signal review
option and enter the requested recording identifier.

The console application provides information about
the recording and available physiological samples,
including:

- Number of samples.
- Minimum value.
- Maximum value.
- Mean value.

ECG and EMG are stored as raw ADC counts.

DoctorGUI displays historical acquisition metadata
and provides graphical visualization of active
physiological recordings.

### 7.6. Clinical Notes

Doctors can add and retrieve clinical annotations
associated with the selected patient.

In DoctorGUI:

1. Select a patient.
2. Click Load History.
3. Enter the annotation in the New Note field.
4. Click Add Clinical Note.
5. Verify that the note appears in the clinical history.

In DoctorApp, select the clinical note option and
follow the console instructions.

Notes must not be empty or exceed 500 characters.

The characters `|` and `;` are not permitted.

Each clinical note is associated with:

- Selected patient.
- Authenticated doctor.
- Note content.
- Date and time.

Clinical notes are stored separately without modifying
the original patient measurements.

### 7.7. Real-Time Physician Monitoring

This functionality is available in DoctorGUI.

1. Run doctor.DoctorGUI.
2. Connect and authenticate using a doctor account.
3. Select a patient from the patient list.
4. Click Start Live Monitoring.
5. Wait for the patient to start a physiological acquisition.
6. Observe the ECG and EMG graphs when samples become available.
7. Click Stop Live Monitoring to finish the visualization.

The application requests the active physiological
recording from the Hospital Server every 2 seconds.

The graphs display up to the latest 500 samples
of each signal.

If no active acquisition is available, the graphs
remain in a waiting state.

The monitoring process uses periodic polling rather
than continuous sample-by-sample streaming.

The physiological samples are acquired in blocks
of approximately 5 seconds. Therefore, new samples
may not be available during every polling request.

The doctor does not connect directly to BITalino.
All physiological information is retrieved through
the Hospital Server.

Stopping physician monitoring does not stop the
patient's physiological acquisition.

### 7.8. Doctor Disconnection

In DoctorGUI:

1. Stop live monitoring if it is active.
2. Click Disconnect.
3. Verify that the authentication screen is displayed.
4. Close the application if required.

In DoctorApp, use the corresponding disconnection
or exit option.

## 8. Troubleshooting

| Problem | Recommended action |
|---|---|
| Server unavailable | Verify server status, IP address, port and network connection. |
| Registration rejected | Check the credentials and whether the username already exists. |
| Login rejected | Verify the username and password. |
| Symptoms rejected | Verify that the patient is authenticated. |
| BITalino unavailable | Check Bluetooth, device power and serial port. |
| Automatic detection fails | Enter the correct BITalino serial port manually. |
| Acquisition interrupted | Stop the acquisition, check the error and reconnect BITalino. |
| Connection lost | Reconnect to the server and log in again. |
| Doctor login rejected | Verify the credentials with the administrator. |
| Patient not listed | Click Refresh List. |
| Patient history unavailable | Verify patient selection and click Load History. |
| Clinical note rejected | Check its length and prohibited characters. |
| Live graphs remain empty | Verify that the selected patient has an active acquisition and is transmitting samples. |
| Physician monitoring error | Stop monitoring, verify the connection and restart monitoring. |

## 9. Recommended Patient Workflow

1. Start the Patient Application.
2. Register if using the system for the first time.
3. Log in.
4. Report symptoms.
5. Prepare BITalino.
6. Configure the serial port.
7. Start acquisition.
8. Observe physiological signals.
9. Stop acquisition.
10. Disconnect.

## 10. Recommended Doctor Workflow

1. Start the Doctor Application.
2. Connect and authenticate.
3. Select a patient.
4. Review symptoms.
5. Review physiological acquisition history.
6. Review or add clinical notes.
7. Start live monitoring if required.
8. Stop live monitoring.
9. Disconnect.

## 11. Important Notes

- Use synthetic or appropriately anonymized patient data.
- Obtain consent before recording volunteer signals.
- Verify sensor connections before starting acquisition.
- Avoid closing the application during an active recording.
- Physiological signals are stored as raw ADC counts.
- Physiological recordings are not diagnostic results.
- Communication is not encrypted using TLS.
- Do not use real identifiable clinical information.
- Do not use this prototype for clinical decision-making.

## 12. Related Documentation

- administrator-manual.md: server administration.
- project-goals.md: project objectives and scope.
- signal-justification.md: physiological measurements.
- expected-functionality.md: expected system behavior.
- protocol.md: communication protocol.
- test-evidence.md: acceptance test results.
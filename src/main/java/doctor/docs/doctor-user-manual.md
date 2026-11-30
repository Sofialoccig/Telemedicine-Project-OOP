# Doctor User Manual – OSA Telemedicine System

## 1. Purpose

The Doctor Application allows authorized doctors to remotely review patient information, reported symptoms, physiological recordings and clinical notes through the Hospital Server.

The application also provides live monitoring of ECG and EMG signals during patient acquisitions.

The system is an educational telemonitoring prototype for Obstructive Sleep Apnea (OSA) and is not intended for clinical diagnosis or treatment.

## 2. System Requirements

Before using the Doctor Application, ensure that:

- Java 21 and the required project dependencies are installed.
- The Hospital Server is running and accessible.
- The server IP address and communication port are known.
- A valid doctor account has been created by the system administrator.
- A network connection to the Hospital Server is available.

The doctor does not require a BITalino device, as all physiological information is retrieved through the Hospital Server.

## 3. Starting the Application

Two interfaces are available:

| Interface | Main class |
|---|---|
| Graphical User Interface | `doctor.DoctorGUI` |
| Console Application | `doctor.DoctorApp` |

The graphical interface is recommended for general use, particularly for live physiological signal visualization.

## 4. Graphical User Interface

### 4.1. Server Configuration and Login

1. Run the `DoctorGUI` class.
2. Enter the Hospital Server IP address.
3. Enter the doctor communication port.
4. Enter your username and password.
5. Click **Connect & Login**.
6. Verify that the Doctor Dashboard is displayed.

The default connection parameters are:

| Parameter | Default value |
|---|---|
| Server IP | localhost |
| Doctor Port | 8081 |

Use `localhost` when the Doctor Application and the Hospital Server are running on the same computer. Otherwise, enter the IP address of the computer running the server.
If the administrator has configured a different doctor communication port, enter the port provided by the administrator instead of the default port (8081).

Doctor accounts must be created by the system administrator. Doctors cannot register themselves through the application.

![img.png](images/img.png)

### 4.2. Patient Selection

After successful authentication, the Doctor Dashboard is displayed.

To access patient information:

1. Open the **Patient** dropdown menu.
2. Select the patient to review.
3. Click **Load History**.

The application retrieves the patient's available symptoms, physiological acquisition records and clinical notes.

If a patient is not displayed in the dropdown menu, click **Refresh List** to update the list of registered patients.

![img_1.png](images/img_1.png)

### 4.3. Reviewing Patient Symptoms

The doctor can review symptoms previously reported by the selected patient.

The available OSA-related symptoms are:

- Daytime sleepiness.
- Morning headache.
- Nighttime awakenings.
- Non-restorative sleep.

Each symptom submission is associated with a timestamp.

The doctor can review previous submissions without modifying the original information provided by the patient.

![img_2.png](images/img_2.png)

### 4.4. Reviewing Physiological Acquisition History

The patient history includes information about previously initiated physiological acquisitions.

Each acquisition record contains:

- Acquisition identifier.
- Start time.
- End time.
- Acquisition status.

The following acquisition statuses are available:

| Status | Description |
|---|---|
| ACTIVE | The acquisition has not yet been finalized. |
| COMPLETED | The acquisition was finalized successfully without a recorded signal error. |
| INTERRUPTED | The acquisition ended due to an error or unexpected interruption. |

A patient monitoring session may contain multiple physiological acquisitions.

The acquisition identifier is different from the monitoring session identifier, although acquisition records may be displayed using the label Session in the graphical interface.

![img_3.png](images/img_3.png)

### 4.5. Clinical Notes

The Doctor Application allows authorized doctors to review existing clinical notes and add new observations associated with a patient.

To add a clinical note:

1. Select the corresponding patient.
2. Enter the observation in the **New Note** field.
3. Click **Add Clinical Note**.
4. Verify that the note appears in the patient history.

Clinical notes are stored by the Hospital Server and can be retrieved during subsequent consultations.

Notes must comply with the application's length and character restrictions.

![img_4.png](images/img_4.png)

### 4.6. Live Physiological Monitoring

The graphical interface allows the doctor to remotely visualize ECG and EMG signals while a patient is performing a physiological acquisition.

To start live monitoring:

1. Select the patient from the dropdown menu.
2. Click **Start Live Monitoring**.
3. Wait for the patient to start a physiological acquisition if one is not already active.
4. Observe the ECG and EMG graphs as samples become available.

The monitoring parameters are:

| Parameter | Value |
|---|---|
| Physiological signals | ECG and EMG |
| Patient sampling frequency | 100 Hz |
| Monitoring request interval | 2 seconds |
| Maximum displayed samples | 500 per signal |
| Signal units | Raw ADC counts |

The application periodically requests physiological samples from the Hospital Server.

Since the patient transmits samples in blocks of approximately five seconds, new samples may not be available during every monitoring request.

If the selected patient has no active acquisition, the application remains in a waiting state.

![img_5.png](images/img_5.png)

### 4.7. Stopping Live Monitoring

To stop monitoring the selected patient:

1. Click **Stop Live Monitoring**.
2. Verify that live monitoring is no longer active.

Stopping live monitoring only stops the visualization in the Doctor Application. It does not interrupt the physiological acquisition being performed by the patient.

### 4.8. Disconnection

When the doctor finishes using the application:

1. Stop live monitoring if it is active.
2. Click **Disconnect**.
3. Verify that the authentication screen is displayed.
4. Close the application if required.

Disconnecting the Doctor Application does not shut down the Hospital Server or interrupt other connected users.

## 5. Console Application

The Doctor Application can also be used through a text-based interface.

To access the console application:

1. Run the `DoctorApp` class.
2. Select the connection option.
3. Follow the server configuration instructions.
4. Enter the doctor username and password.
5. Select a patient from the displayed list.

The following options are available in the patient menu:

| Option | Functionality |
|---|---|
| 1 | View symptoms |
| 2 | View monitoring sessions |
| 3 | View the signal of a session |
| 4 | View notes |
| 5 | Add a note |
| 0 | Back |

The console application also allows the doctor to retrieve previously stored physiological recordings by entering the requested recording identifier.

Unlike the graphical interface, the console application does not provide graphical live monitoring.

Follow the displayed instructions to return to the previous menu or exit the application.

![img_6.png](images/img_6.png)

![img_7.png](images/img_7.png)

![img_8.png](images/img_8.png)

## 6. Troubleshooting

| Problem | Recommended action |
|---|---|
| Server unavailable | Verify the server status, IP address, port and network connection. |
| Login rejected | Verify your credentials with the system administrator. |
| Patient not listed | Click Refresh List. |
| Patient history unavailable | Verify patient selection and click Load History. |
| No physiological recordings available | Verify that the patient has performed an acquisition. |
| Clinical note rejected | Check the note length and prohibited characters. |
| Live graphs remain empty | Verify that the selected patient has an active acquisition and is transmitting samples. |
| Live monitoring error | Stop monitoring, verify the connection and restart monitoring. |
| Connection interrupted | Verify server availability and reconnect using valid credentials. |

## 7. Recommended Doctor Workflow

1. Start the Doctor Application.
2. Connect to the Hospital Server and authenticate.
3. Select a patient.
4. Review reported symptoms.
5. Review physiological acquisition history.
6. Review or add clinical notes.
7. Start live monitoring if required.
8. Stop live monitoring.
9. Disconnect from the Hospital Server.


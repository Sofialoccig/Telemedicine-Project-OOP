# Patient User Manual – OSA Telemedicine System

## 1. Purpose

The Patient Application allows patients to remotely report symptoms associated with Obstructive Sleep Apnea (OSA) and perform physiological signal acquisitions using a BITalino device.

The application establishes a connection with the Hospital Server, where patient information, reported symptoms and physiological recordings are stored and made available to authorized doctors.

The system is an educational telemonitoring prototype and is not intended for clinical diagnosis or treatment.

## 2. System Requirements

Before using the Patient Application, ensure that:

- Java 21 and the required project dependencies are installed.
- The Hospital Server is running and accessible.
- The server IP address and communication port are known.
- A network connection to the Hospital Server is available.

For physiological signal acquisition, the following additional requirements apply:

- BITalino device.
- ECG sensor and electrodes.
- EMG sensor and electrodes.
- Bluetooth connectivity.
- An available communication port associated with the BITalino device.
- Sufficient BITalino battery charge.

A BITalino device is not required for patient registration, authentication or symptom reporting.

## 3. Starting the Application

Two interfaces are available:

| Interface | Main class |
|---|---|
| Graphical User Interface | `patient.PatientGUI` |
| Console Application | `patient.PatientApp` |

The graphical interface is recommended for general use, particularly for real-time physiological signal visualization.

## 4. Graphical User Interface

### 4.1. Server Configuration

Run the `PatientGUI` class to open the Patient Application.

The initial screen allows the patient to configure the connection to the Hospital Server and enter authentication credentials.

The default connection parameters are:

| Parameter | Default value |
|---|---|
| Server IP | localhost |
| Patient Port | 8080 |

Use `localhost` when the Patient Application and the Hospital Server are running on the same computer. Otherwise, enter the IP address of the computer running the server.
If the administrator has configured a different patient communication port, enter the port provided by the administrator instead of the default port (8080).

The Hospital Server must be running before attempting to register or log in.

![img.png](images/img.png)

### 4.2. Patient Registration

New patients must create an account before accessing the application.

To register:

1. Enter the Hospital Server IP address and port.
2. Enter a username.
3. Enter a password.
4. Select the registration option.
5. Wait for confirmation from the Hospital Server.

The username must not already be registered in the system.

The following credential restrictions apply:

- The username cannot be empty.
- The password cannot be empty.
- Credentials cannot contain the `|` character.
- Credentials cannot contain control characters.
- The username must comply with the application's validation rules.

After successful registration and authentication, the patient is redirected to the main menu.

### 4.3. Patient Authentication

Previously registered patients can access the application using their existing credentials.

To log in:

1. Enter the server connection parameters.
2. Enter your registered username and password.
3. Select the login option.
4. Verify that the patient main menu is displayed.

If authentication fails, verify that the credentials are correct and that the Hospital Server is available.

![img_1.png](images/img_1.png)

### 4.4. Symptom Reporting

The Patient Application allows patients to report symptoms associated with OSA.

To submit symptoms:

1. Access the symptom reporting section.
2. Select the symptoms that apply to your current condition.
3. Submit the selected symptoms.
4. Verify that the submission has been accepted.

The reported information is transmitted to the Hospital Server and stored with the corresponding patient information and timestamp.

Authorized doctors can subsequently review these submissions through the Doctor Application.

Symptom reporting does not require an active physiological acquisition or a connected BITalino device.

![img_2.png](images/img_2.png)

### 4.5. BITalino Configuration

Before starting a physiological acquisition:

1. Ensure that the BITalino device has sufficient battery charge.
2. Connect the ECG and EMG sensors to the appropriate analog inputs.
3. Place the electrodes according to the sensor manufacturer's instructions.
4. Turn on the BITalino device.
5. Pair the device with the computer using Bluetooth.
6. Identify the communication port assigned to the device.
7. Enter the corresponding communication port in the Patient Application.

On Windows, communication ports may be identified using names such as `COM3`, `COM4` or `COM5`.

The actual port depends on the computer and Bluetooth configuration.

Ensure that no other application is using the same communication port.

![img_3.png](images/img_3.png)

### 4.6. Starting a Physiological Acquisition

Once the BITalino device has been configured:

1. Access the physiological acquisition section.
2. Verify the communication port.
3. Select the option to start the acquisition.
4. Wait for the BITalino connection to be established.
5. Verify that physiological samples are being displayed.

The application acquires two physiological signals:

| Signal | Description |
|---|---|
| ECG | Electrocardiogram – electrical activity of the heart. |
| EMG | Electromyogram – electrical activity of skeletal muscles. |

The acquisition parameters are:

| Parameter | Value |
|---|---|
| Physiological signals | ECG and EMG |
| Sampling frequency | 100 Hz |
| Transmission method | Blocks of physiological samples |
| Signal units | Raw ADC counts |

During the acquisition, physiological samples are transmitted to the Hospital Server, where they are stored for subsequent review by authorized doctors.

### 4.7. Real-Time Signal Visualization

The graphical interface displays the acquired ECG and EMG signals during the physiological acquisition.

The patient can use the graphs to verify that physiological samples are being received from the BITalino device.

The displayed signals represent raw digital sensor measurements rather than calibrated clinical measurements.

During an acquisition:

- Remain within Bluetooth communication range.
- Avoid unnecessary movement that may introduce signal artifacts.
- Ensure that the electrodes remain correctly attached.
- Keep the BITalino device switched on.
- Maintain the network connection to the Hospital Server.

Authorized doctors may remotely monitor the physiological signals through the Doctor Application while the acquisition is active.

![img_4.png](images/img_4.png)

### 4.8. Stopping a Physiological Acquisition

To finish an acquisition:

1. Select the option to stop the acquisition.
2. Wait for the acquisition to terminate.
3. Verify that the application indicates that the acquisition has finished.
4. Disconnect or switch off the BITalino device if no further acquisitions are required.

The Hospital Server is notified that the acquisition has ended.

The recorded physiological data remains stored on the server and can subsequently be accessed by authorized doctors.

Whenever possible, use the acquisition stop option instead of closing the application or switching off the BITalino device directly.

### 4.9. Connection Loss and Reconnection

The application detects communication failures with the Hospital Server and informs the patient when the connection is interrupted.

If a connection failure occurs during a physiological acquisition, the acquisition may be interrupted.

To reconnect:

1. Verify that the Hospital Server is running.
2. Check the network connection.
3. Verify the server IP address and port.
4. Return to the authentication screen if required.
5. Log in again using your existing credentials.
6. Start a new physiological acquisition if necessary.

Reconnection does not automatically resume an interrupted acquisition.

![img_5.png](images/img_5.png)

### 4.10. Disconnection

When the patient finishes using the application:

1. Stop any active physiological acquisition.
2. Select the disconnection option.
3. Verify that the application returns to the authentication screen.
4. Close the application if required.

Disconnecting the Patient Application does not shut down the Hospital Server or affect other connected users.

## 5. Console Application

The Patient Application can also be used through a text-based interface.

To access the console application:

1. Run the `PatientApp` class.
2. Follow the connection menu instructions.
3. Configure the server IP address and port.
4. Register a new patient account or authenticate using an existing account.

The console application provides the following main functionalities:

| Functionality | Description |
|---|---|
| Connect | Establish a connection with the Hospital Server. |
| Register | Create a new patient account. |
| Login | Authenticate an existing patient. |
| Report symptoms | Submit OSA-related symptoms. |
| Physiological acquisition | Acquire and transmit ECG and EMG samples using BITalino. |
| Disconnect | Close the current server connection. |

Follow the instructions displayed in the console to select the desired functionality, configure the BITalino device and terminate physiological acquisitions.

Unlike the graphical interface, the console application does not provide graphical real-time signal visualization.

![img_7.png](images/img_7.png)

## 6. Troubleshooting

| Problem | Recommended action |
|---|---|
| Server unavailable | Verify the server status, IP address, port and network connection. |
| Registration rejected | Verify that the username is available and that the credentials are valid. |
| Login rejected | Verify your username and password. |
| Symptom submission failed | Verify that you are authenticated and connected to the server. |
| BITalino device not detected | Verify the Bluetooth connection and device battery. |
| Invalid communication port | Verify the port assigned to the BITalino device. |
| Communication port unavailable | Close other applications that may be using the device. |
| No physiological samples displayed | Verify the sensor connections, electrodes and BITalino configuration. |
| Noisy physiological signals | Check electrode placement and minimize unnecessary movement. |
| Acquisition interrupted | Verify the BITalino and server connections before starting a new acquisition. |
| Server connection lost | Verify server availability and reconnect manually. |

## 7. Recommended Patient Workflow

1. Start the Patient Application.
2. Connect to the Hospital Server and authenticate.
3. Report relevant symptoms.
4. Configure and connect the BITalino device.
5. Start the physiological acquisition.
6. Verify that ECG and EMG samples are being displayed.
7. Stop the physiological acquisition.
8. Disconnect from the Hospital Server.
9. Switch off the BITalino device.


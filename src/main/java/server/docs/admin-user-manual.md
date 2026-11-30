# Administrator User Manual – OSA Telemedicine System

## 1. Purpose

The Administrator Application allows authorized administrators to configure, start, monitor and safely stop the Hospital Server of the OSA Telemedicine System.

The Hospital Server is responsible for:

- Managing patient and doctor connections.
- Authenticating users.
- Managing patient monitoring sessions.
- Storing reported symptoms and physiological recordings.
- Supporting concurrent client connections.
- Providing doctors with access to patient information.
- Managing clinical notes.
- Supporting remote physiological monitoring.

The administrator is also responsible for creating doctor accounts and managing server operations.

## 2. System Requirements

Before starting the Hospital Server, ensure that:

- Java 21 and the required project dependencies are installed.
- SQLite database initialization is possible.
- The server has permission to create and modify database and physiological recording files.
- Two different TCP communication ports are available for patient and doctor connections.
- The administrator password environment variable is configured.
- A network connection is available if clients connect from other computers.

The Hospital Server does not require a BITalino device.

### 2.1. Administrator Password Configuration

The administrator password is obtained from the following environment variable:

`TELEMEDICINE_ADMIN_PASSWORD`

This variable must be configured before starting the Hospital Server.

To configure it using IntelliJ IDEA:

1. Open IntelliJ IDEA.
2. Select **Run > Edit Configurations**.
3. Select the `ServerGUI` or `HospitalServer` run configuration.
4. Locate the **Environment variables** field.
5. Add the following variable:

   `TELEMEDICINE_ADMIN_PASSWORD=<administrator_password>`

6. Replace the placeholder with the desired administrator password.
7. Save the configuration.

The environment variable must be configured separately for each relevant run configuration.

If the variable is missing or empty, the server reports a configuration error and cannot start normally.

The administrator password must not be included directly in the source code or committed to the Git repository.

![img.png](images/img.png)

## 3. Starting the Application

Two administrator interfaces are available:

| Interface | Main class |
|---|---|
| Graphical User Interface | `server.ServerGUI` |
| Console Application | `server.HospitalServer` |

The graphical interface is recommended for general administration and server activity monitoring.

The default communication ports are:

| Connection type | Default port |
|---|---|
| Patient connections | 8080 |
| Doctor connections | 8081 |

Both ports can be configured by the administrator before starting the Hospital Server. The selected ports must be different, available and within the range of 1 to 65535.

Only one server instance should use the same communication ports at a time.

## 4. Graphical User Interface

### 4.1. Starting the Hospital Server

1. Run the `ServerGUI` class.
2. Verify that the administrator environment variable has been configured.
3. Enter the desired patient and doctor communication ports or leave the default values (8080 and 8081).
4. Click **Start Server**.
5. Verify that database initialization is successful.
6. Check the activity log to confirm that both communication ports are listening for incoming connections.

The port configuration fields are disabled while the server is running.

Once the server is running, patients and doctors can connect using their respective applications and the configured communication ports.

The graphical interface displays the server status, the number of active connections, the communication port configuration and the server activity log.

![img_1.png](images/img_1.png)

![img_2.png](images/img_2.png)

### 4.2. Monitoring Client Connections

The Hospital Server supports multiple simultaneous patient and doctor connections.

The **Active Connections** indicator displays the total number of currently connected clients, including both patients and doctors.

Each client connection is processed independently.

An individual client disconnection should not terminate the Hospital Server or interrupt other connected users.

The administrator can monitor incoming connections and disconnections through the server activity log.

### 4.3. Creating Doctor Accounts

Doctors cannot register independently through the Doctor Application. Their accounts must be created by an authorized administrator.

To create a doctor account:

1. Ensure that the Hospital Server is running.
2. Click **Create Doctor**.
3. Enter the administrator password.
4. Enter the new doctor's username.
5. Enter the new doctor's password.
6. Confirm the account creation.
7. Verify that the account was created successfully.

The username must not already be registered as a doctor account.

Doctor usernames and passwords must not be empty or contain the `|` character.

Once the account has been created, the doctor can authenticate using either `DoctorGUI` or `DoctorApp`.

Doctor credentials should only be provided to the intended authorized user.

![img_3.png](images/img_3.png)

![img_4.png](images/img_4.png)

### 4.4. Monitoring Server Activity

The graphical interface provides an activity log that allows the administrator to monitor server operations.

Relevant events include:

- Server startup.
- Database initialization.
- Patient and doctor connections.
- User authentication.
- Monitoring session creation.
- Symptom submissions.
- Physiological acquisition initialization.
- Physiological acquisition completion or interruption.
- Clinical information requests.
- Clinical note operations.
- Client disconnections.
- Communication errors.
- Administrator operations.

The activity log is useful for monitoring system behavior, troubleshooting communication problems and identifying unexpected interruptions.

![img_5.png](images/img_5.png)

### 4.5. Database and Physiological Storage

The Hospital Server automatically initializes the required SQLite database tables.

The database file is:

`telemedicine.db`

The database contains the following tables:

| Table | Purpose |
|---|---|
| `patients` | Patient accounts |
| `doctors` | Doctor accounts |
| `sessions` | Patient monitoring sessions |
| `symptoms` | Patient-reported symptoms |
| `acquisitions` | Physiological acquisition metadata |
| `notes` | Clinical notes |

Existing database tables and stored information are preserved when the server is restarted, provided that the same database file is used.

ECG and EMG samples are stored in individual TXT recording files.

The recording file naming convention is:

`<username>_session<sessionId>_<timestamp>.txt`

The database stores the corresponding acquisition metadata and recording file paths.

Physiological acquisitions may have the following statuses:

| Status | Description |
|---|---|
| ACTIVE | The acquisition has been initialized and has not yet been finalized. |
| COMPLETED | The acquisition was finalized successfully without a recorded signal error. |
| INTERRUPTED | The acquisition ended due to an error or unexpected interruption. |

The database and physiological recording files must be retained together to preserve access to stored patient information.

The administrator should avoid manually modifying database records or physiological files during normal server operation.

### 4.6. Managing Unexpected Client Disconnections

If a patient unexpectedly loses the connection to the Hospital Server during an active physiological acquisition, the server attempts to:

1. Finalize the physiological recording.
2. Record the acquisition end time.
3. Mark the acquisition as INTERRUPTED.
4. Finalize the monitoring session.
5. Release the connection resources.

Previously received physiological samples are retained when recording finalization succeeds.

The administrator can review the activity log to identify the interruption.

An interrupted client connection should not require restarting the Hospital Server.

### 4.7. Controlled Server Shutdown

The Hospital Server provides an administrator-controlled shutdown procedure.

To stop the server:

1. Click **Shutdown Server**.
2. Enter the administrator password.
3. Review the active client information.
4. If active clients are reported, confirm or cancel the shutdown.
5. Verify that the server application has terminated.

If the administrator password is incorrect, the shutdown request is rejected and the server continues running.

If active clients are connected, the administrator must explicitly confirm the shutdown.

Whenever possible, patients should finish their physiological acquisitions and all clients should disconnect normally before the server is stopped.

Forcing a shutdown while physiological acquisitions are active may interrupt recordings.

![img_6.png](images/img_6.png)

![img_8.png](images/img_8.png)

## 5. Console Application

The Hospital Server can also be operated through a text-based interface.

To start the console application:

1. Run the `HospitalServer` class.
2. Enter the desired patient communication port.
3. Enter the desired doctor communication port.
4. Verify that database initialization is successful.
5. Verify that both communication ports are listening.
6. Monitor server activity through the console.

Press Enter without entering a port number to use the corresponding default value (8080 for patients and 8081 for doctors).

The console provides the following administrator commands:

| Command | Functionality |
|---|---|
| `createdoctor` | Create a new doctor account. |
| `shutdown` | Request controlled server shutdown. |

### 5.1. Creating a Doctor Account

To create a doctor account, enter:

`createdoctor`

The application requests:

1. Administrator password.
2. Doctor username.
3. Doctor password.

After entering the requested information, verify the account creation result displayed in the console.

If the administrator password is incorrect, the operation is rejected.

### 5.2. Shutting Down the Server

To request server shutdown, enter:

`shutdown`

Enter the administrator password when requested.

If active clients are connected, the application requests additional confirmation:

- Enter `y` to confirm the shutdown.
- Enter `n` to cancel the shutdown.

If shutdown is cancelled, the Hospital Server remains operational.

If shutdown is confirmed, the listening server sockets are closed and the server application terminates.

![img_9.png](images/img_9.png)

## 6. Troubleshooting

| Problem | Recommended action |
|---|---|
| Server does not start | Verify Java, project dependencies, environment variables and database permissions. |
| Administrator password is not configured | Add TELEMEDICINE_ADMIN_PASSWORD to the selected run configuration. |
| Administrator password is rejected | Verify that the entered password matches the configured environment variable. |
| Invalid port number | Enter an integer between 1 and 65535. |
| Identical communication ports | Select different ports for patient and doctor connections. |
| Port already in use | Select another port or stop the application using it. |
| Patient cannot connect | Verify server status, IP address, network connection and the configured patient port. |
| Doctor cannot connect | Verify server status, IP address, network connection and the configured doctor port. |
| Doctor authentication fails | Verify that the doctor account exists and that the credentials are correct. |
| Doctor account creation fails | Verify administrator authentication, credential validity and username availability. |
| Database initialization fails | Verify database file permissions and availability. |
| Physiological acquisition interrupted | Review the activity log, acquisition status and recording file. |
| Physiological recording unavailable | Verify that the TXT file exists and corresponds to the stored database path. |
| Live doctor monitoring displays no samples | Verify that the selected patient has an active acquisition and is transmitting samples. |

After modifying the administrator environment variable, restart the server using the updated configuration.

## 7. Recommended Administrator Workflow

1. Configure the administrator environment variable.
2. Select the patient and doctor communication ports and verify their availability.
3. Start the Hospital Server.
4. Verify database initialization.
5. Verify that both communication ports are listening.
6. Create doctor accounts if required.
7. Monitor client connections and server activity.
8. Wait for active physiological acquisitions to finish whenever possible.
9. Request controlled server shutdown.
10. Authenticate as administrator.
11. Review the active client information.
12. Confirm or cancel the shutdown.

## 8. Operational Considerations

- Configure the `TELEMEDICINE_ADMIN_PASSWORD` environment variable before starting the Hospital Server.
- Ensure that the selected patient and doctor communication ports are different and available.
- Run only one server instance at a time when using the same communication ports.
- Provide patients and doctors with the corresponding server IP address and configured communication port.
- Restart the server to modify its communication ports.
- Restart the application after modifying the administrator environment variable.
- Preserve the SQLite database and its associated physiological recording files together.
- Maintain the same working directory between server executions to ensure access to previously stored data.
- Stop the server before performing manual backups or modifying stored files.
- Finish active physiological acquisitions before shutting down the server whenever possible.
- Use the administrator shutdown functionality instead of forcibly terminating the application.


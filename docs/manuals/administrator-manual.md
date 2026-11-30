# Administrator Manual - OSA Telemedicine System

## 1. Purpose

This manual explains how to configure, start, monitor
and safely stop the Hospital Server of the OSA
Telemedicine System.

The Hospital Server is responsible for:

- Managing patient and doctor connections.
- Authenticating users.
- Managing monitoring sessions.
- Validating received information.
- Storing symptoms and physiological recordings.
- Supporting concurrent client connections.
- Providing access to stored patient information.
- Managing clinical notes.
- Supporting remote physician monitoring.
- Providing controlled administrator shutdown.

## 2. Requirements

Before starting the Hospital Server, verify that:

- Java is installed and correctly configured.
- The required project dependencies are available.
- SQLite database initialization is possible.
- The server has permission to create and modify
  database and physiological recording files.
- Ports 8080 and 8081 are available.
- The administrator password environment variable
  is configured.

## 3. Administrator Password Configuration

The administrator password is not hardcoded in
the Java source code.

The Hospital Server obtains it from the following
environment variable:

`TELEMEDICINE_ADMIN_PASSWORD`

This variable must be configured before starting
the server.

### 3.1. IntelliJ IDEA Configuration

1. Open IntelliJ IDEA.
2. Select Run > Edit Configurations.
3. Select the ServerGUI or HospitalServer configuration.
4. Locate Environment variables.
5. Add the following variable:

`TELEMEDICINE_ADMIN_PASSWORD=<administrator_password>`

6. Save the configuration.
7. Run the selected server application.

The placeholder must be replaced with the actual
administrator password.

The environment variable must be configured separately
for each relevant Run Configuration.

If the variable is missing or empty, the server
reports a configuration error and cannot start normally.

The administrator password must not be committed
to the Git repository or included directly in
the Java source code.

## 4. Starting the Hospital Server

Two administrator interfaces are available:

| Interface | Main class |
|---|---|
| Graphical interface | server.ServerGUI |
| Console interface | server.HospitalServer |

The default communication ports are:

| Connection type | Default port |
|---|---|
| Patient connections | 8080 |
| Doctor connections | 8081 |

### 4.1. Graphical Server Interface

1. Run server.ServerGUI.
2. Verify that the administrator environment variable
   has been configured.
3. Click Start Server.
4. Verify that database initialization is successful.
5. Verify that the server is listening for patient
   and doctor connections.

The graphical interface provides server status,
connection information and an activity log.

### 4.2. Console Server Interface

1. Run server.HospitalServer.
2. Verify database initialization.
3. Verify that the server sockets are listening
   for incoming connections.
4. Monitor the server activity through the console.

The console also provides administrator commands
for controlled shutdown and doctor account creation.

Only one server instance should use the same
communication ports at a time.

## 5. Database and Physiological Storage

### 5.1. SQLite Database

The Hospital Server initializes the required
database tables using DatabaseManager.

The database file is:

`telemedicine.db`

The database contains structured information
related to:

| Table | Purpose |
|---|---|
| patients | Patient accounts |
| doctors | Doctor accounts |
| sessions | Patient monitoring sessions |
| symptoms | Patient-reported symptoms |
| acquisitions | Physiological acquisition metadata |
| notes | Clinical annotations |

If database initialization fails, check the
error messages and file access permissions.

Existing patient information should remain available
after restarting the application.

### 5.2. Physiological Recording Files

ECG and EMG samples are stored in individual
TXT recording files.

The recording file naming convention is:

`<username>_session<sessionId>_<timestamp>.txt`

Each acquisition is associated with the corresponding
monitoring session.

SQLite stores the acquisition metadata and the
corresponding recording file path.

The available acquisition statuses are:

| Status | Description |
|---|---|
| ACTIVE | Acquisition has been initialized. |
| COMPLETED | Acquisition was finalized successfully without a recorded signal error. |
| INTERRUPTED | Acquisition ended due to an error or unexpected interruption. |

The database and physiological recording files
must be retained together to preserve access
to stored patient information.

## 6. Managing Client Connections

The Hospital Server supports multiple independent
client connections.

Patient connections are handled by PatientHandler.

Doctor connections are handled by DoctorHandler.

Each connection is processed independently using
a separate thread.

The server maintains information about currently
connected clients.

An individual client disconnection should not
terminate the Hospital Server or disconnect
other clients.

If a patient unexpectedly loses the network connection
during an active physiological acquisition, the
server attempts to:

1. Finalize the physiological recording.
2. Record the acquisition end time.
3. Mark the acquisition as INTERRUPTED.
4. Finalize the monitoring session.
5. Release the connection resources.

Previously stored samples are retained when
recording finalization succeeds.

## 7. Doctor Account Management

Doctors cannot register independently through
the Doctor Application.

Doctor accounts must be created by an authenticated
administrator.

### 7.1. Creating a Doctor Using ServerGUI

1. Run server.ServerGUI.
2. Start the Hospital Server.
3. Click Create Doctor.
4. Enter the administrator password.
5. Enter the new doctor's username.
6. Enter the new doctor's password.
7. Confirm the account creation.
8. Verify that the account was created successfully.

The doctor can subsequently authenticate using
DoctorGUI or DoctorApp.

### 7.2. Creating a Doctor Using the Console

In the HospitalServer console:

1. Enter the following command:

`createdoctor`

2. Enter the administrator password.
3. Enter the new doctor's username.
4. Enter the new doctor's password.
5. Verify the account creation result.

### 7.3. Doctor Credentials

Doctor usernames and passwords must not be empty
or contain the pipe character (`|`).

Doctor passwords are stored as SHA-256 hashes
in SQLite.

Doctor credentials should only be provided to
the intended authorized user.

## 8. Monitoring Server Activity

The administrator can monitor server activity
through the graphical interface or console.

Relevant events include:

- Server startup.
- Database initialization.
- Patient connections.
- Doctor connections.
- User authentication.
- Monitoring session creation.
- Symptom submission.
- Physiological acquisition initialization.
- Physiological acquisition completion or interruption.
- Clinical information requests.
- Clinical note operations.
- Client disconnections.
- Communication and protocol errors.
- Administrator operations.

The activity log is useful for troubleshooting,
acceptance testing and project demonstrations.

The administrator can use the server logs,
SQLite database and physiological recording files
to inspect system behavior.

## 9. Controlled Server Shutdown

The Hospital Server provides an administrator-controlled
shutdown procedure.

Administrator authentication is required before
the normal shutdown operation can proceed.

### 9.1. Shutdown Using ServerGUI

1. Click Shutdown Server.
2. Enter the administrator password.
3. Review the connected client information.
4. If active clients are reported, confirm or cancel
   the shutdown.
5. Verify that the server has stopped.

### 9.2. Shutdown Using the Console

Enter the following command:

`shutdown`

The server requests the administrator password.

If the password is incorrect, the shutdown request
is rejected and the server continues running.

### 9.3. Shutdown Without Active Clients

If authentication is successful and no active
clients are reported, the server proceeds with
the shutdown procedure.

The listening server sockets are closed.

### 9.4. Shutdown With Active Clients

If active clients are reported, the administrator
must confirm the shutdown.

In the console interface:

- Enter `n` to cancel the shutdown.
- Enter `y` to confirm the shutdown.

If shutdown is cancelled, the server remains
operational.

If shutdown is confirmed, the server proceeds
with its shutdown procedure.

Whenever possible, patients should finish their
physiological acquisitions and clients should
disconnect normally before the server is stopped.

### 9.5. Invalid Administrator Password

If an incorrect administrator password is entered:

- The requested administrator operation is denied.
- The Hospital Server continues running.

Administrator authentication protects the normal
shutdown and doctor account creation procedures.

## 10. Server-Side Validation and Robustness

The Hospital Server validates client requests
before processing them.

Examples of invalid situations include:

- Invalid credentials.
- Unauthenticated patient or doctor requests.
- Malformed protocol messages.
- Incorrect patient identifiers.
- Invalid symptom values.
- Acquisition requests without authentication.
- Unsupported physiological signal types.
- Invalid physiological sample blocks.
- Unsupported or unknown protocol commands.

Invalid client input should be handled without
terminating the Hospital Server.

The multithreaded architecture allows individual
connection failures to be isolated.

Automated tests have been performed using multiple
simultaneous and gradually established patient
connections.

Detailed test results are available in
test-evidence.md.

## 11. Troubleshooting

| Problem | Recommended action |
|---|---|
| Server does not start | Verify Java, dependencies, environment variables and database access. |
| Administrator password is not configured | Add TELEMEDICINE_ADMIN_PASSWORD to the selected Run Configuration. |
| Administrator password is rejected | Verify that the entered password matches the configured environment variable. |
| Port already in use | Stop the previous server instance and verify port availability. |
| Patient cannot connect | Verify server status, IP address, network connection and port 8080. |
| Doctor cannot connect | Verify server status, IP address, network connection and port 8081. |
| Doctor authentication fails | Verify that the doctor account exists and the credentials are correct. |
| Doctor account creation fails | Check administrator authentication, credentials and username availability. |
| Database initialization fails | Verify file permissions and database availability. |
| Physiological acquisition is interrupted | Review the server activity log, acquisition status and recording file. |
| Physiological recording unavailable | Verify that the TXT file exists and its path corresponds to the database record. |
| Live physician monitoring displays no samples | Verify that the selected patient has an active acquisition and is transmitting samples. |

After modifying the administrator environment
variable, restart the server using the updated
configuration.

## 12. Recommended Administrator Workflow

1. Configure the administrator environment variable.
2. Verify that ports 8080 and 8081 are available.
3. Start the Hospital Server.
4. Verify database initialization.
5. Verify that patient and doctor connections
   are available.
6. Create doctor accounts if required.
7. Monitor client connections and server activity.
8. Monitor physiological acquisitions.
9. Request controlled shutdown when required.
10. Authenticate as administrator.
11. Review the active client information.
12. Confirm or cancel the shutdown.

## 13. Security and Operational Considerations

- Do not hardcode administrator credentials.
- Do not commit credentials to Git.
- Do not share administrator credentials with patients
  or unauthorized users.
- Configure TELEMEDICINE_ADMIN_PASSWORD separately
  on each computer running the Hospital Server.
- Use synthetic or appropriately anonymized patient data.
- Obtain consent before recording volunteer signals.
- Restrict access to database and physiological
  recording files.
- Preserve the database and associated TXT files together.
- Stop the server before performing manual backups
  or modifying stored files.
- Avoid manually modifying acquisition records
  during normal server operation.

The current communication protocol uses plain TCP
without TLS encryption.

SHA-256 password hashing alone does not provide
the password storage protection required for
a production clinical system.

The system is an academic telemedicine prototype
designed to demonstrate client-server communication,
physiological acquisition, session management,
persistent storage, concurrency and error handling.

It is not intended for production clinical use,
medical diagnosis or treatment.

## Related Documentation

- user-manual.md: patient and doctor instructions.
- protocol.md: communication protocol.
- signal-justification.md: physiological measurements.
- expected-functionality.md: expected system behavior.
- test-evidence.md: acceptance test results.
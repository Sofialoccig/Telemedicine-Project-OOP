# Project Goals – OSA Telemedicine System

## 1. Project Overview

The objective of this project is to develop a Java-based telemedicine system for the home monitoring of patients with Obstructive Sleep Apnea (OSA).

The system combines patient-reported symptoms with physiological signals acquired using BITalino. Information is transmitted through TCP connections to a Hospital Server, where it is validated, organized and stored for subsequent review by a doctor.

## 2. Patient-Reported Information

The system allows patients to report four symptoms associated with OSA:

- Daytime sleepiness.
- Morning headache.
- Nighttime awakenings.
- Non-restorative sleep.

Each symptom is represented as a Boolean value and stored with the corresponding patient identifier, monitoring session and timestamp.

## 3. Physiological Measurements

The system acquires two physiological signals using BITalino:

- Electrocardiography (ECG): cardiac electrical activity.
- Electromyography (EMG): muscular electrical activity.

These measurements complement the patient-reported symptoms.

The acquisition configuration, signal selection and technical limitations are described in [signal-justification.md](signal-justification.md).

## 4. System Components

### Patient Application

- Patient registration and authentication.
- Symptom reporting.
- ECG and EMG acquisition and visualization.
- Physiological data transmission.
- Acquisition error handling and disconnection.

### Hospital Server

- Multiple simultaneous client connections.
- Patient authentication and monitoring session management.
- Communication protocol validation.
- Persistent storage using SQLite and TXT files.
- Physiological acquisition management.
- Controlled administrator shutdown.
- Independent handling of patient and doctor connections.

### Doctor Application

- Doctor authentication.
- Patient selection.
- Review of previously reported symptoms.
- Review of physiological recordings.
- Addition and retrieval of clinical notes without modifying original patient measurements.

### BITalino Device

- Simultaneous acquisition of ECG and EMG samples.
- Communication with the Patient Application.

## 5. Specific Objectives

- Establish reliable communication between independent client and server applications.
- Maintain a clear association between patients, monitoring sessions and physiological acquisitions.
- Support multiple simultaneous patient connections.
- Preserve previously stored information when communication errors occur.
- Allow doctors to review patient information remotely.
- Provide reproducible execution instructions and acceptance tests.

## 6. Project Scope and Limitations

The system is an educational telemedicine prototype designed to demonstrate physiological data acquisition, network communication, persistent storage, concurrency and error handling.

It is not intended to diagnose OSA automatically, recommend treatment or support clinical decision-making.

Only synthetic or appropriately anonymized data should be used. Volunteer recordings must respect consent and data protection requirements.

The implementation status and acceptance test results are documented in [expected-functionality.md](expected-functionality.md) and [test-evidence.md](../testing/test-evidence.md).
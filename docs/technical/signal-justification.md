# Physiological Signals – Selection and Justification

## 1. Signal Selection

The OSA Telemedicine System acquires two physiological signals using BITalino: Electrocardiography (ECG) and Electromyography (EMG).

These signals complement patient-reported symptoms and provide physiological information during home monitoring.

### ECG – Electrocardiography

ECG measures the electrical activity of the heart. In the context of sleep monitoring, it provides information about cardiac activity and may support the observation of changes in heart rate associated with respiratory disturbances.

### EMG – Electromyography

EMG measures electrical activity associated with muscle activation. Depending on electrode placement, it can provide complementary information about muscular activity during sleep.

Neither signal alone is sufficient to diagnose OSA. Their inclusion demonstrates the acquisition, transmission and storage of complementary physiological measurements.

## 2. BITalino Selection

BITalino was selected because it supports simultaneous acquisition of multiple physiological signals, Bluetooth communication and integration with Java applications through its API.

It allows physiological measurements to be acquired and transmitted without requiring the patient to be physically present at the hospital.

## 3. Acquisition Configuration

| Parameter | Configuration |
|---|---|
| Device | BITalino |
| ECG channel | A2 – index 1 |
| EMG channel | A1 – index 0 |
| Sampling frequency | 100 Hz |
| Block size | 500 samples per signal |
| Duration per block | Approximately 5 seconds |
| Java representation | `double[]` for each signal |
| Measurement units | Raw ADC counts |
| Signal processing | No additional digital processing |
| Communication | Bluetooth serial connection |

The `BitalinoManager` class reads blocks of frames and separates the ECG and EMG samples into two independent arrays.

## 4. Acquisition and Transmission

1. The patient logs in, creating a monitoring session.
2. The patient requests a physiological acquisition using `SIGNAL_START`.
3. After server authorization, the application attempts to connect to BITalino.
4. ECG and EMG samples are acquired in blocks and transmitted separately using `SIGNAL_DATA`.
5. The patient stops the acquisition using the graphical interface or the console.
6. The application sends `SIGNAL_END` for normal completion or `SIGNAL_END_ERROR` when an acquisition error occurs.

A monitoring session may contain multiple physiological acquisitions.

## 5. Data Storage

Raw physiological samples are stored in individual TXT files.

SQLite stores the corresponding acquisition metadata:

- Acquisition identifier.
- Monitoring session identifier.
- Start and end timestamps.
- Recording file path.
- Acquisition status: `ACTIVE`, `COMPLETED` or `INTERRUPTED`.

This hybrid storage model separates physiological sample data from structured patient and acquisition information.

## 6. Technical Limitations

The current sampling frequency is 100 Hz, corresponding to a Nyquist frequency of 50 Hz. This limits the frequency content that can be represented, particularly for EMG signals.

Samples are stored as raw ADC counts rather than converted physical units such as millivolts.

No additional digital filtering, feature extraction or automatic clinical classification is implemented.

The system is an educational telemonitoring prototype and is not intended for clinical diagnosis.

Successful physical acquisition and hardware disconnection during active streaming must be verified and documented in the acceptance test report.